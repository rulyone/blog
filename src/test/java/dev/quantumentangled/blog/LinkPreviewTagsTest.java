package dev.quantumentangled.blog;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import dev.quantumentangled.blog.entities.BlogPost;
import dev.quantumentangled.blog.repositories.BlogPostRepository;

/**
 * Renders the public pages and checks the link preview tags in their heads.
 * Templates and static files are read from the classpath here; the app's
 * defaults point at the folders the production container mounts.
 */
@SpringBootTest(properties = {
        "spring.thymeleaf.prefix=classpath:/templates/",
        "spring.web.resources.static-locations=classpath:/static/"
})
@AutoConfigureMockMvc
class LinkPreviewTagsTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BlogPostRepository posts;

    private BlogPost savePost(String title, String content) {
        BlogPost post = new BlogPost();
        post.setTitle(title);
        post.setSlugFromTitle(title);
        post.setContent(content);
        return posts.save(post);
    }

    @Test
    void postPageIsPreviewedWithItsOpeningAndItsImage() throws Exception {
        BlogPost post = savePost("A plugin that writes music",
                "The opening of the post.\n\n<img src=\"/img/portfolio/cocomposer.webp\" width=\"960\">\n\nMore text.");
        String url = "/viewpost/" + post.getId() + "/" + post.getSlug();

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("property=\"og:type\" content=\"article\"")))
                .andExpect(content().string(
                        containsString("property=\"og:title\" content=\"A plugin that writes music\"")))
                .andExpect(content().string(
                        containsString("property=\"og:description\" content=\"The opening of the post. More text.\"")))
                .andExpect(content().string(containsString("property=\"og:url\" content=\"http://localhost" + url + "\"")))
                .andExpect(content().string(containsString(
                        "property=\"og:image\" content=\"http://localhost/img/portfolio/cocomposer.og.jpg\"")));
    }

    @Test
    void postWithoutAnImageIsPreviewedWithTheSiteImage() throws Exception {
        BlogPost post = savePost("Words only", "Nothing to look at here.");

        mvc.perform(get("/viewpost/" + post.getId() + "/" + post.getSlug()))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("property=\"og:image\" content=\"http://localhost/img/og-default.jpg\"")));
    }

    @Test
    void redirectToTheRightSlugCarriesNoModelValues() throws Exception {
        BlogPost post = savePost("Moved post", "Text.");
        String canonical = "/viewpost/" + post.getId() + "/" + post.getSlug();

        mvc.perform(get("/viewpost/" + post.getId() + "/old-slug"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(canonical));
    }

    @Test
    void homeAndPortfolioArePreviewedAsTheSite() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("property=\"og:type\" content=\"website\"")))
                .andExpect(content().string(containsString("property=\"og:title\" content=\"Quantum Entangled\"")))
                .andExpect(content().string(
                        containsString("property=\"og:image\" content=\"http://localhost/img/og-default.jpg\"")));

        mvc.perform(get("/portfolio"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("property=\"og:title\" content=\"Portfolio - Quantum Entangled\"")))
                .andExpect(content().string(containsString("A selection of my software engineering projects: CoComposer,")))
                .andExpect(content().string(containsString("property=\"og:url\" content=\"http://localhost/portfolio\"")));
    }
}
