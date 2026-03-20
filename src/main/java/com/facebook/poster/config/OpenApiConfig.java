package com.facebook.poster.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * SpringDoc OpenAPI 3 configuration.
 *
 * <p>Swagger UI is available at: <a href="http://localhost:8080/swagger-ui.html">/swagger-ui.html</a><br>
 * API docs JSON: <a href="http://localhost:8080/v3/api-docs">/v3/api-docs</a></p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI facebookPagePosterOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Facebook Page Poster API")
                        .description("""
                                REST API for publishing content to a Facebook Page via **Meta Graph API v21.0**.
                                
                                Supports:
                                - Text/Link posts
                                - YouTube embeds
                                - Single & multi-photo posts (carousels/albums)
                                - Video posts
                                - Reels
                                
                                All endpoints support **optional scheduling** via `scheduledPublishTime` (ISO 8601).
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Facebook Page Poster")
                                .email("dev@example.com"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .externalDocs(new ExternalDocumentation()
                        .description("Meta Graph API Reference")
                        .url("https://developers.facebook.com/docs/graph-api"))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development")
                ));
    }
}
