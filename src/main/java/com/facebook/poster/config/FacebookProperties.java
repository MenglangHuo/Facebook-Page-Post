package com.facebook.poster.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed binding for the {@code facebook.*} namespace in application.yml.
 *
 * <p>Binds:
 * <pre>
 * facebook:
 *   page:
 *     id: ...
 *     access-token: ...
 *   graph-api:
 *     base-url: ...
 *     version: ...
 * </pre>
 * </p>
 */
@Component
@ConfigurationProperties(prefix = "facebook")
@Validated
@Getter
@Setter
public class FacebookProperties {

    @Valid
    private Page page = new Page();

    @Valid
    private GraphApi graphApi = new GraphApi();

    // -------------------------------------------------------------------------
    // Nested: Page credentials
    // -------------------------------------------------------------------------

    @Getter
    @Setter
    public static class Page {

        /** Numeric Facebook Page ID (env: FACEBOOK_PAGE_ID). */
        @NotBlank(message = "facebook.page.id must not be blank")
        private String id;

        /** Permanent Page Access Token (env: FACEBOOK_PAGE_ACCESS_TOKEN). */
        @NotBlank(message = "facebook.page.access-token must not be blank")
        private String accessToken;
    }

    // -------------------------------------------------------------------------
    // Nested: Graph API settings
    // -------------------------------------------------------------------------

    @Getter
    @Setter
    public static class GraphApi {

        /** Base URL for Meta Graph API (e.g. https://graph.facebook.com). */
        @NotBlank
        private String baseUrl = "https://graph.facebook.com";

        /**
         * Graph API version — hardcoded to v21.0 everywhere.
         * Change here if Meta releases a newer stable version.
         */
        @NotBlank
        private String version = "v22.0";
    }

    // -------------------------------------------------------------------------
    // Convenience helpers
    // -------------------------------------------------------------------------

    /**
     * Returns the versioned Graph API root, e.g. {@code https://graph.facebook.com/v21.0}.
     */
    public String getVersionedBaseUrl() {
        return graphApi.getBaseUrl() + "/" + graphApi.getVersion();
    }

    /**
     * Returns the page-scoped Graph API root, e.g.
     * {@code https://graph.facebook.com/v21.0/{pageId}}.
     */
    public String getPageBaseUrl() {
        return getVersionedBaseUrl() + "/" + page.getId();
    }
}
