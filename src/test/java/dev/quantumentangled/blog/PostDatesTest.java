package dev.quantumentangled.blog;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import dev.quantumentangled.blog.entities.BlogPost;
import dev.quantumentangled.blog.repositories.BlogPostRepository;

/**
 * Checks the publication date on the three places a post is listed: the home
 * page, the "load more" fragment and the post page. Each must carry a readable
 * date in the page itself, and a machine-readable time with its offset from
 * UTC, which the browser needs to show the visitor's own local time.
 */
@SpringBootTest(properties = {
        "spring.thymeleaf.prefix=classpath:/templates/",
        "spring.web.resources.static-locations=classpath:/static/"
})
@AutoConfigureMockMvc
class PostDatesTest {

    private static final DateTimeFormatter WITH_OFFSET = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BlogPostRepository posts;

    private BlogPost savePost(String title, LocalDateTime createdAt) {
        BlogPost post = new BlogPost();
        post.setTitle(title);
        post.setSlugFromTitle(title);
        post.setContent("Text.");
        post.setCreatedAt(createdAt);
        return posts.save(post);
    }

    /** The element the templates must produce for a post saved at this time. */
    private static String timeElement(LocalDateTime createdAt, String readable) {
        String instant = createdAt.atZone(ZoneId.systemDefault()).format(WITH_OFFSET);
        return "<time class=\"local-date\" datetime=\"" + instant + "\">" + readable + "</time>";
    }

    @Test
    void postPageShowsItsDateNextToItsLabel() throws Exception {
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 19, 1, 4, 44, 38_803_000);
        BlogPost post = savePost("Dated post", createdAt);

        mvc.perform(get("/viewpost/" + post.getId() + "/" + post.getSlug()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "<span>Published on " + timeElement(createdAt, "19 May 2026") + "</span>")));
    }

    @Test
    void homePageAndLoadMoreFragmentShowEachPostsDate() throws Exception {
        // Dated after every other post in the test database, so these two are
        // the first page and the second page of the list.
        LocalDateTime newest = LocalDateTime.of(2099, 12, 11, 18, 33, 1);
        LocalDateTime older = LocalDateTime.of(2099, 1, 2, 3, 4, 5);
        savePost("Newest post", newest);
        savePost("Older post", older);

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Newest post")))
                .andExpect(content().string(containsString(timeElement(newest, "11 Dec 2099"))));

        mvc.perform(get("/posts").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Older post")))
                .andExpect(content().string(containsString(timeElement(older, "02 Jan 2099"))));
    }
}
