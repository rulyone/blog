package dev.quantumentangled.blog;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.junit.jupiter.api.BeforeEach;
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

    /** Other test classes share this database, and the list depends on what is in it. */
    @BeforeEach
    void startWithNoPosts() {
        posts.deleteAll();
    }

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
        // Eleven posts on consecutive days: the home page lists the ten newest,
        // and the oldest arrives with the next page.
        for (int day = 1; day <= 11; day++) {
            savePost("Post of day " + day, LocalDateTime.of(2026, 3, day, 18, 33, 1));
        }
        LocalDateTime newest = LocalDateTime.of(2026, 3, 11, 18, 33, 1);
        LocalDateTime oldest = LocalDateTime.of(2026, 3, 1, 18, 33, 1);

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Post of day 11")))
                .andExpect(content().string(containsString(timeElement(newest, "11 Mar 2026"))));

        mvc.perform(get("/posts").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Post of day 1<")))
                .andExpect(content().string(containsString(timeElement(oldest, "01 Mar 2026"))));
    }
}
