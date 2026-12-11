package dev.quantumentangled.blog.services;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Works out the description and image a page shows when its link is shared
 * (the Open Graph tags in fragments/social.html).
 *
 * Link previews want a JPEG, PNG or GIF of about 1200x627. The site's own
 * images are mostly WebP at other sizes, so an image can have a preview twin
 * beside it: /img/portfolio/cocomposer.webp is previewed with
 * /img/portfolio/cocomposer.og.jpg when that file exists.
 */
@Service
public class SocialPreviewService {

    /** Used when a page has no image of its own that a link preview can show. */
    public static final String DEFAULT_IMAGE = "/img/og-default.jpg";

    private static final int MAX_DESCRIPTION = 200;
    /** Keep adding paragraphs until the description is at least this long. */
    private static final int ENOUGH_DESCRIPTION = 120;

    private static final Pattern PARAGRAPH =
            Pattern.compile("<p\\b[^>]*>(.*?)</p>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern FIRST_IMAGE =
            Pattern.compile("<img\\b[^>]*?\\bsrc\\s*=\\s*[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z0-9]+$");
    private static final Pattern PREVIEW_FORMAT = Pattern.compile("(?i).+\\.(jpe?g|png|gif)$");

    private final ResourceLoader resourceLoader;
    private final List<String> staticLocations;

    @Autowired
    public SocialPreviewService(ResourceLoader resourceLoader, WebProperties webProperties) {
        this(resourceLoader, List.of(webProperties.getResources().getStaticLocations()));
    }

    SocialPreviewService(ResourceLoader resourceLoader, List<String> staticLocations) {
        this.resourceLoader = resourceLoader;
        this.staticLocations = staticLocations;
    }

    /** The opening of a rendered post as plain text, at most 200 characters. */
    public String describe(String html) {
        StringBuilder opening = new StringBuilder();
        Matcher paragraphs = PARAGRAPH.matcher(html);
        while (opening.length() < ENOUGH_DESCRIPTION && paragraphs.find()) {
            String paragraph = plainText(paragraphs.group(1));
            if (!paragraph.isEmpty()) {
                opening.append(opening.length() > 0 ? " " : "").append(paragraph);
            }
        }
        String description = opening.length() > 0 ? opening.toString() : plainText(html);
        if (description.length() <= MAX_DESCRIPTION) {
            return description.replaceAll("[:;,]+$", "");
        }
        int lastSpace = description.lastIndexOf(' ', MAX_DESCRIPTION);
        String cut = description.substring(0, lastSpace > 0 ? lastSpace : MAX_DESCRIPTION);
        return cut.replaceAll("[\\s\\p{Punct}]+$", "") + "…";
    }

    /**
     * The image to preview a rendered post with: a site path or an absolute URL.
     * It is the first image's preview twin if there is one, else the first image
     * itself when previews can show its format, else the site's default image.
     */
    public String imageFor(String html) {
        Matcher image = FIRST_IMAGE.matcher(html);
        if (!image.find()) {
            return DEFAULT_IMAGE;
        }
        String src = HtmlUtils.htmlUnescape(image.group(1)).trim();
        String path = src.split("[?#]", 2)[0];
        if (path.startsWith("/") && !path.startsWith("//")) {
            String twin = EXTENSION.matcher(path).replaceFirst("") + ".og.jpg";
            if (isStaticFile(twin)) {
                return twin;
            }
        }
        return PREVIEW_FORMAT.matcher(path).matches() ? src : DEFAULT_IMAGE;
    }

    private boolean isStaticFile(String path) {
        if (path.contains("..")) {
            return false;
        }
        for (String location : staticLocations) {
            String base = location.endsWith("/") ? location : location + "/";
            Resource file = resourceLoader.getResource(base + path.substring(1));
            if (file.exists() && file.isReadable()) {
                return true;
            }
        }
        return false;
    }

    private static String plainText(String html) {
        String text = HtmlUtils.htmlUnescape(TAG.matcher(html).replaceAll(" "));
        return text.replaceAll("\\s+", " ").trim();
    }
}
