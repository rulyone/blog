package dev.quantumentangled.blog.portfolio;

import java.util.List;

/**
 * One card on the /portfolio page. The list is static on purpose: it changes a
 * few times a year, so it lives in code rather than in the database.
 *
 * Images are 960x600 WebP files under static/img/portfolio, kept below ~50 KB.
 * Audio files live under static/audio and are only downloaded when played.
 *
 * @param audio an example to play from the card, or null for none
 */
public record PortfolioProject(
        String title,
        String period,
        String kind,
        String description,
        String imageUrl,
        String imageAlt,
        List<String> technologies,
        List<Link> links,
        Audio audio) {

    /** A card without an audio example. */
    public PortfolioProject(String title, String period, String kind, String description,
            String imageUrl, String imageAlt, List<String> technologies, List<Link> links) {
        this(title, period, kind, description, imageUrl, imageAlt, technologies, links, null);
    }

    /** An MP3 played from the card, with the caption shown above the player. */
    public record Audio(String label, String url) {
    }

    /**
     * @param stars GitHub star count shown beside the link, or null to show none.
     *              A manual snapshot (last checked 2026-12-11), not fetched live.
     */
    public record Link(String label, String url, Integer stars) {

        public Link(String label, String url) {
            this(label, url, null);
        }

        public boolean github() {
            return url.startsWith("https://github.com/");
        }
    }

    /** Newest first. */
    public static final List<PortfolioProject> ALL = List.of(
            new PortfolioProject(
                    "CoComposer",
                    "2026",
                    "In development",
                    "A VST3 plugin that co-writes music with LLMs inside the DAW. You build a song one "
                            + "layer at a time on a grid of layers by song sections, then drag the MIDI into "
                            + "your project. The composition engine runs in Python on the Claude Agent SDK.",
                    "/img/portfolio/cocomposer.webp",
                    "CoComposer plugin window: a grid of six layers, from piano arpeggio to theme, across "
                            + "the sections of a modern piano piece",
                    List.of("C++", "JUCE 8", "WebView UI", "Python", "AI", "Claude Agent SDK"),
                    List.of(),
                    new Audio("Example track made with CoComposer", "/audio/cocomposer/example.mp3")),
            new PortfolioProject(
                    "Simple ReAct Agent",
                    "2026",
                    "Teaching project",
                    "A ReAct agent built by hand to teach how LLMs and coding agents work: four short "
                            + "Python files running Llama 3.2 locally through Ollama. No SDK hides the loop, "
                            + "so every thought, tool call and observation is parsed from plain text in "
                            + "front of you.",
                    "/img/portfolio/simple-react-agent.webp",
                    "Hand-drawn pseudo-code of the agent: a REPL loop wrapping a ReAct loop that calls "
                            + "the LLM, runs the chosen action and feeds back the observation",
                    List.of("Python", "AI", "Ollama", "Llama 3.2"),
                    List.of(new Link("GitHub", "https://github.com/rulyone/Simple-ReAct-Agent", 119))),
            new PortfolioProject(
                    "TouchMeJoystick",
                    "2025",
                    "Open source",
                    "An input library for web games: on-screen touch joysticks and buttons, physical "
                            + "gamepads and up to four players behind one API. It renders on Canvas 2D or "
                            + "Three.js, and other renderers plug in through one base class.",
                    "/img/portfolio/touchme-joystick.webp",
                    "TouchMeJoystick demo: a Three.js scene with a virtual joystick held to the upper "
                            + "right and four on-screen buttons, with the live input values above",
                    List.of("JavaScript", "Three.js", "Canvas 2D", "Gamepad API"),
                    List.of(
                            new Link("GitHub", "https://github.com/rulyone/touchme-joystick"),
                            new Link("Live demo", "/touchme-joystick/joythreejs3Dper.html"))),
            new PortfolioProject(
                    "Unstable Journey",
                    "2023",
                    "Open source",
                    "A desktop paint app that turns rough sketches into finished images with Stable "
                            + "Diffusion. It sends the canvas and a prompt to an AUTOMATIC1111 web UI backend, "
                            + "with ControlNet and basic tablet support.",
                    "/img/portfolio/unstable-journey.webp",
                    "Unstable Journey window: a hand-drawn sketch of a sad dog on the left and the "
                            + "watercolor image generated from it on the right",
                    List.of("Python", "AI", "PySide6 (Qt)", "Stable Diffusion"),
                    List.of(new Link("GitHub", "https://github.com/rulyone/unstable_journey", 74))),
            new PortfolioProject(
                    "DeepFace Elasticsearch Ingestion",
                    "2023",
                    "Proof of concept",
                    "A proof of concept that detects the faces in a set of images with DeepFace, "
                            + "estimates age, gender, race and emotion for each one, and indexes the results "
                            + "in Elasticsearch with the Python client. The cluster is a single local node "
                            + "started with Docker Compose.",
                    "/img/portfolio/deepface-elasticsearch.webp",
                    "The pipeline in two steps: a face is extracted from an official portrait, then its "
                            + "analysis is stored as a JSON document in Elasticsearch",
                    List.of("Python", "AI", "DeepFace", "Elasticsearch", "Docker Compose"),
                    List.of(new Link("GitHub",
                            "https://github.com/rulyone/deepface_elasticsearch_ingestion"))),
            new PortfolioProject(
                    "Retail Pro · VendorPro",
                    "2011–2018",
                    "Commercial product",
                    "The retail-operations platform I architected as a founding engineer at Retail Pro: "
                            + "inventory and stock-issue management that generates field tasks for in-store "
                            + "workers, an Android app for on-site data capture, and a web back-office with "
                            + "analytics. The company grew to 70 enterprise clients across Chile, Mexico and "
                            + "Peru.",
                    "/img/portfolio/retail-pro.webp",
                    "A laptop showing the VendorPro executive summary dashboard during a client session",
                    List.of("Java", "Android", "Spring Boot", "JSF", "Angular", "AWS"),
                    List.of()),
            new PortfolioProject(
                    "DotaChile",
                    "2008–2013",
                    "Open source",
                    "The community site for Dota players in Chile, which served thousands of users: "
                            + "tournaments and leagues, a clan ladder ranked with an ELO system, and news "
                            + "written in a custom editor. The source is public and now runs in Docker.",
                    "/img/portfolio/dotachile.webp",
                    "DotaChile home page in 2011: tournament news next to the top 10 clans by ELO",
                    List.of("Java EE 6", "JSF 2 / PrimeFaces", "EJB", "JPA", "PostgreSQL"),
                    List.of(
                            new Link("GitHub", "https://github.com/rulyone/dotachile"),
                            new Link("2011 snapshot",
                                    "https://web.archive.org/web/20110902054632/http://www.dotachile.com/DotaCL"))));
}
