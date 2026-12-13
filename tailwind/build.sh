#!/bin/sh
# Rebuilds the site's Tailwind stylesheet. Run it after adding or changing
# class names in a template, and commit the result: production serves the
# file from the repository checkout, not from a build.
#
# The version is the one the pages used to load from cdn.tailwindcss.com.
# Needs Node.js (for npx).
#
# Two options are left off on purpose:
# - Minifying rewrites the shadow colours in a way browsers round
#   differently, which shifts every shadow by one shade.
# - Automatic vendor prefixes depend on a browser-usage database that npx
#   fetches fresh, so the same templates could build to different files on
#   different days and fail the check in CI. They only added prefixes for
#   browsers that are long gone (Presto Opera, Firefox before 51).
set -eu
cd "$(dirname "$0")/.."
exec npx --yes tailwindcss@3.4.17 \
    --config tailwind/tailwind.config.js \
    --input tailwind/input.css \
    --output src/main/resources/static/css/tailwind.css \
    --no-autoprefixer
