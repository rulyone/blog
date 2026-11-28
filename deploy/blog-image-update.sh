#!/usr/bin/env bash
# Pull newer builds of every service's image and recreate only the containers
# whose image changed. Runs weekly from blog-image-update.timer.
#
# The app image is published from main by .github/workflows/build.yml; the
# others are upstream releases. To deploy a merged change without waiting for
# the timer, run the service by hand (below).
#
# Install on the host:
#   install -m 755 deploy/blog-image-update.sh /usr/local/sbin/blog-image-update
#   install -m 644 deploy/blog-image-update.service deploy/blog-image-update.timer /etc/systemd/system/
#   systemctl daemon-reload && systemctl enable --now blog-image-update.timer
#
# Run once by hand:  systemctl start blog-image-update.service
# Read the result:   journalctl -u blog-image-update.service -n 50
set -uo pipefail

PROJECT_DIR="${PROJECT_DIR:-/root/blog}"
SITE_HOST="${SITE_HOST:-quantumentangled.dev}"
SERVICES=(caddy db umami-db umami app)

cd "$PROJECT_DIR" || exit 1
status=0
log() { echo "[blog-image-update] $*"; }
compose() { docker compose "$@" 2> >(grep -v 'is obsolete' >&2); }

# wait_for <tries> <command...>: retry every 4 seconds until the command succeeds.
wait_for() {
  local tries=$1
  shift
  for _ in $(seq 1 "$tries"); do
    "$@" >/dev/null 2>&1 && return 0
    sleep 4
  done
  return 1
}

site_ok() {
  curl -fsS -o /dev/null -m 8 --resolve "$SITE_HOST:443:127.0.0.1" "https://$SITE_HOST/"
}

umami_ok() {
  curl -fsS -o /dev/null -m 8 http://127.0.0.1:3000/api/heartbeat
}

# container_field <service> <format>: one field of the service's container.
# -a so a container that is crash-looping on a bad image is still found.
container_field() {
  local id
  id=$(compose ps -a -q "$1" | head -1)
  [ -n "$id" ] && docker inspect --format "$2" "$id" 2>/dev/null
}

container_image() { container_field "$1" '{{.Image}}'; }

# roll_back <service> <image ref> <previous image id>: point the tag back at
# the previous image and recreate the container from it.
roll_back() {
  log "ERROR: site not answering after the update; rolling $1 back"
  docker tag "$3" "$2" && compose up -d --no-build "$1" >/dev/null 2>&1
}

declare -A before
for s in "${SERVICES[@]}"; do before[$s]=$(container_image "$s"); done

caddy_ref=$(compose config --images | grep -E '(^|/)caddy:' | head -1)
old_caddy=$(docker image inspect --format '{{.Id}}' "$caddy_ref" 2>/dev/null || true)

log "pulling ${SERVICES[*]}"
if ! pull_out=$(compose pull --quiet "${SERVICES[@]}" 2>&1); then
  log "ERROR: pull failed: $(echo "$pull_out" | tail -3 | tr '\n' ' ')"
  status=1
fi

# A new Caddy must accept the current Caddyfile before it replaces the old one.
new_caddy=$(docker image inspect --format '{{.Id}}' "$caddy_ref" 2>/dev/null || true)
if [ -n "$old_caddy" ] && [ -n "$new_caddy" ] && [ "$old_caddy" != "$new_caddy" ]; then
  if docker run --rm -v "$PROJECT_DIR/caddy/Caddyfile:/etc/caddy/Caddyfile:ro" "$caddy_ref" \
       caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile >/dev/null 2>&1; then
    log "new caddy image accepts the Caddyfile"
  else
    log "ERROR: Caddyfile does not validate with the new caddy image; keeping the old one"
    docker tag "$old_caddy" "$caddy_ref"
    new_caddy=$old_caddy
    status=1
  fi
fi

compose up -d --no-build "${SERVICES[@]}" >/dev/null 2>&1 || { log "ERROR: compose up failed"; status=1; }

changed=()
for s in "${SERVICES[@]}"; do
  [ "${before[$s]}" != "$(container_image "$s")" ] && changed+=("$s")
done
if [ "${#changed[@]}" -eq 0 ]; then
  log "no image changes"
else
  log "new image for: ${changed[*]}"
fi

# The site has to answer through Caddy. Try the cheap recoveries in order: put
# back the previous caddy and app images, then restart the app. A new app
# container needs about a minute on this host before it answers.
if wait_for 45 site_ok; then
  log "site answers 200 through caddy"
else
  status=1
  if [ -n "$old_caddy" ] && [ "$old_caddy" != "$new_caddy" ]; then
    roll_back caddy "$caddy_ref" "$old_caddy"
  fi
  app_ref=$(container_field app '{{.Config.Image}}')
  if [ -n "${before[app]}" ] && [ -n "$app_ref" ] && [ "${before[app]}" != "$(container_image app)" ]; then
    roll_back app "$app_ref" "${before[app]}"
  fi
  if wait_for 30 site_ok; then
    log "site recovered"
  else
    log "ERROR: site still not answering; restarting the app once"
    compose restart app >/dev/null 2>&1
    if wait_for 30 site_ok; then
      log "site recovered after app restart"
    else
      log "ERROR: site is DOWN, manual attention needed"
    fi
  fi
fi

if wait_for 20 umami_ok; then
  log "umami heartbeat ok"
else
  log "ERROR: umami is not answering its heartbeat"
  status=1
fi

# Old images are only removed after a clean run, so a rollback target survives.
if [ "$status" -eq 0 ]; then
  docker image prune -f >/dev/null 2>&1 || true
  log "done"
else
  log "finished with errors"
fi
exit "$status"
