package dev.quantumentangled.blog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import dev.quantumentangled.blog.entities.BlogPost;
import dev.quantumentangled.blog.repositories.BlogPostRepository;

/**
 * The home page is a list: each post shows its title, date and opening lines
 * with a link to the whole post. Ten posts come with the page and the rest
 * load as the visitor scrolls.
 */
@SpringBootTest(properties = {
        "spring.thymeleaf.prefix=classpath:/templates/",
        "spring.web.resources.static-locations=classpath:/static/"
})
@AutoConfigureMockMvc
class HomePageTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BlogPostRepository posts;

    /** Other test classes share this database, and the list depends on what is in it. */
    @BeforeEach
    void startWithNoPosts() {
        posts.deleteAll();
    }

    private BlogPost savePost(String title, String content, LocalDateTime createdAt) {
        BlogPost post = new BlogPost();
        post.setTitle(title);
        post.setSlugFromTitle(title);
        post.setContent(content);
        post.setCreatedAt(createdAt);
        return posts.save(post);
    }

    private static int count(String html, String piece) {
        return html.split(java.util.regex.Pattern.quote(piece), -1).length - 1;
    }

    @Test
    void listShowsTheOpeningLinesAndLinksToTheWholePost() throws Exception {
        String opening = "This opening paragraph is long enough to stand on its own as the summary of the post, "
                + "so nothing after it is needed on the home page.";
        BlogPost post = savePost("A post with a long body",
                opening + "\n\n## A later section\n\nOnly the post page shows this sentence.",
                LocalDateTime.of(2026, 3, 1, 12, 0));
        String url = "/viewpost/" + post.getId() + "/" + post.getSlug();

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("A post with a long body")))
                .andExpect(content().string(containsString(opening)))
                .andExpect(content().string(not(containsString("Only the post page shows this sentence."))))
                .andExpect(content().string(containsString("href=\"" + url + "\"")))
                .andExpect(content().string(containsString("aria-label=\"Read more: A post with a long body\"")));

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Only the post page shows this sentence.")));
    }

    @Test
    void tenPostsComeWithThePageAndTheRestOnScroll() throws Exception {
        for (int day = 1; day <= 11; day++) {
            savePost("Post of day " + day, "Text.", LocalDateTime.of(2026, 3, day, 12, 0));
        }

        String home = mvc.perform(get("/")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(count(home, "<article")).isEqualTo(10);
        assertThat(home).contains("hx-get=\"/posts?page=1\"").doesNotContain("reached the end");

        String next = mvc.perform(get("/posts").param("page", "1"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(count(next, "<article")).isEqualTo(1);
        assertThat(next).contains("Post of day 1<").contains("reached the end").doesNotContain("hx-get");

        mvc.perform(get("/posts").param("page", "2")).andExpect(status().isNoContent());
    }

    @Test
    void emptyBlogStillRendersTheHomePage() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("reached the end")));
    }
}
