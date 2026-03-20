package com.facebook.poster;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Facebook Page Poster — Spring Boot application entry point.
 *
 * <p>Provides a REST API to publish content (text, photos, videos, reels)
 * to a Facebook Page via the Meta Graph API v21.0.</p>
 *
 * <p>Environment variables required:
 * <ul>
 *   <li>FACEBOOK_PAGE_ID — your Facebook Page numeric ID</li>
 *   <li>FACEBOOK_PAGE_ACCESS_TOKEN — a permanent Page Access Token</li>
 * </ul>
 * </p>
 *
 * <p>Swagger UI available at: <a href="http://localhost:8080/swagger-ui.html">/swagger-ui.html</a></p>
 */
@SpringBootApplication
@EnableConfigurationProperties
public class FacebookPagePosterApplication {

    public static void main(String[] args) {
        SpringApplication.run(FacebookPagePosterApplication.class, args);
    }
}
