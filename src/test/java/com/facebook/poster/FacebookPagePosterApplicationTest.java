package com.facebook.poster;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * Spring context load test.
 *
 * <p>Overrides the Facebook credentials with dummy values so the context
 * starts without real environment variables during CI.</p>
 */
@SpringBootTest
@TestPropertySource(properties = {
        "facebook.page.id=test_page_id",
        "facebook.page.access-token=test_access_token"
})
class FacebookPagePosterApplicationTest {

    @Test
    void contextLoads() {
        // Verifies that the application context starts without errors
    }
}
