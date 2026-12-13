package dev.quantumentangled.blog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import dev.quantumentangled.blog.entities.BlogPost;
import dev.quantumentangled.blog.entities.Identity;
import dev.quantumentangled.blog.entities.User;
import dev.quantumentangled.blog.repositories.BlogPostRepository;
import dev.quantumentangled.blog.repositories.UserRepository;

/**
 * Every page gets its Tailwind styles from the stylesheet built into the
 * repository, not from a script that builds them in the browser, and links the
 * site icons. The stylesheet and the icons are readable without signing in.
 */
@SpringBootTest(properties = {
        "spring.thymeleaf.prefix=classpath:/templates/",
        "spring.web.resources.static-locations=classpath:/static/"
})
@AutoConfigureMockMvc
class PageAssetsTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BlogPostRepository posts;

    @Autowired
    private UserRepository users;

    private BlogPost savePost(String title) {
        BlogPost post = new BlogPost();
        post.setTitle(title);
        post.setSlugFromTitle(title);
        post.setContent("Text.");
        return posts.save(post);
    }

    /** A signed-in visitor, as the OAuth2 user services leave them: with a user_id attribute. */
    private RequestPostProcessor signedIn(String username, String role) {
        User user = new User();
        user.setUsername(username);
        user.setRole(role);
        Identity identity = new Identity();
        identity.setUser(user);
        identity.setProvider("github");
        identity.setProviderId("id-of-" + username);
        identity.setProviderEmail(username + "@example.com");
        user.setIdentity(identity);
        Long userId = users.save(user).getId();
        return oauth2Login()
                .attributes(attributes -> attributes.put("user_id", userId))
                .authorities(new SimpleGrantedAuthority(role));
    }

    private static void assertUsesTheBuiltStylesheet(String page, String html) {
        assertThat(html).as(page).contains("<link rel=\"stylesheet\" href=\"/css/tailwind.css\"");
        assertThat(html).as(page).contains("<link rel=\"icon\" href=\"/favicon.ico\"");
        assertThat(html).as(page).contains("<link rel=\"apple-touch-icon\" href=\"/apple-touch-icon.png\"");
        assertThat(html).as(page).doesNotContain("cdn.tailwindcss.com");
    }

    @Test
    void publicPagesUseTheBuiltStylesheet() throws Exception {
        BlogPost post = savePost("Styled post");
        for (String page : List.of("/", "/portfolio", "/login", "/viewpost/" + post.getId() + "/" + post.getSlug())) {
            String html = mvc.perform(get(page)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertUsesTheBuiltStylesheet(page, html);
        }
    }

    @Test
    void signedInPagesUseTheBuiltStylesheet() throws Exception {
        BlogPost post = savePost("Post to edit");
        RequestPostProcessor author = signedIn("author", "ROLE_AUTHOR");
        for (String page : List.of("/contact", "/writepost", "/posts/" + post.getId() + "/edit")) {
            String html = mvc.perform(get(page).with(author))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertUsesTheBuiltStylesheet(page, html);
        }

        // A first sign-in, before a username is chosen: the user services have
        // not attached a user_id that passes the profile check.
        String profile = mvc.perform(get("/complete-profile").with(oauth2Login()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertUsesTheBuiltStylesheet("/complete-profile", profile);
    }

    @Test
    void stylesheetAndIconsAreServedWithoutSigningIn() throws Exception {
        String css = mvc.perform(get("/css/tailwind.css"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // One rule from the reset and one utility the navigation depends on.
        assertThat(css).contains("box-sizing: border-box").contains(".hidden {");

        mvc.perform(get("/favicon.ico")).andExpect(status().isOk());
        mvc.perform(get("/apple-touch-icon.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));
    }
}
