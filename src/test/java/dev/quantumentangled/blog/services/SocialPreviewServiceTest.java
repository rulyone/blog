package dev.quantumentangled.blog.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.DefaultResourceLoader;

class SocialPreviewServiceTest {

    @TempDir
    Path staticDir;

    private SocialPreviewService preview;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(staticDir.resolve("img/portfolio"));
        Files.write(staticDir.resolve("img/portfolio/cocomposer.og.jpg"), new byte[] { 1 });
        preview = new SocialPreviewService(new DefaultResourceLoader(), List.of(staticDir.toUri().toString()));
    }

    @Test
    void imageIsThePreviewTwinWhenOneExists() {
        String html = "<p>Intro</p><img src=\"/img/portfolio/cocomposer.webp\" width=\"960\">";
        assertEquals("/img/portfolio/cocomposer.og.jpg", preview.imageFor(html));
    }

    @Test
    void imageFallsBackToTheDefaultForWebpWithoutATwin() {
        assertEquals(SocialPreviewService.DEFAULT_IMAGE, preview.imageFor("<img src=\"/img/portfolio/other.webp\">"));
    }

    @Test
    void imageIsTheFirstImageWhenPreviewsCanShowItsFormat() {
        assertEquals("/uploads/a.png", preview.imageFor("<img class=\"resp-images\" src=\"/uploads/a.png\">"));
        assertEquals("https://example.com/b.JPG", preview.imageFor("<p><img src='https://example.com/b.JPG'></p>"));
    }

    @Test
    void imageIsTheDefaultWhenThePostHasNone() {
        assertEquals(SocialPreviewService.DEFAULT_IMAGE, preview.imageFor("<p>No pictures here.</p>"));
    }

    @Test
    void imageNeverLooksOutsideTheStaticFolder() {
        assertEquals(SocialPreviewService.DEFAULT_IMAGE, preview.imageFor("<img src=\"/../secret.webp\">"));
    }

    @Test
    void descriptionJoinsShortOpeningParagraphs() {
        String html = "<p>Opinionated post.</p>\n<p>We should stop using Agile &amp; Waterfall as-is.</p>";
        assertEquals("Opinionated post. We should stop using Agile & Waterfall as-is.", preview.describe(html));
    }

    @Test
    void descriptionSkipsEmptyParagraphsAndDropsATrailingColon() {
        String first = "I'm building a plugin that co-writes music with an LLM inside the DAW. "
                + "It's still in development, but here is a track made with it:";
        String html = "<p>" + first + "</p><p><audio src=\"/a.mp3\"></audio></p><h2>How it works</h2><p>More.</p>";
        assertEquals(first.substring(0, first.length() - 1), preview.describe(html));
    }

    @Test
    void descriptionIsCutAtAWordWithAnEllipsis() {
        String description = preview.describe("<p>" + "word ".repeat(100) + "</p>");
        assertTrue(description.length() <= 201, "length was " + description.length());
        assertTrue(description.endsWith("word…"), description);
    }
}
