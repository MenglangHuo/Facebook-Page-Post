package com.facebook.poster.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Unified response returned by every Facebook post endpoint.
 *
 * @param postId    The Graph API post/object ID (e.g. "123456789_987654321")
 * @param success   Whether the operation succeeded
 * @param url       Direct URL to view the post on Facebook (null for scheduled posts)
 * @param message   Human-readable status or error message
 * @param scheduled Whether the post was scheduled for future publishing
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Result of a Facebook post operation")
public record PostResponse(

        @Schema(description = "Graph API post or object ID", example = "123456789_987654321")
        String postId,

        @Schema(description = "Whether the operation succeeded", example = "true")
        boolean success,

        @Schema(description = "Direct URL to the post on Facebook (null for scheduled posts)",
                example = "https://www.facebook.com/permalink/123456789")
        String url,

        @Schema(description = "Status or error message",
                example = "Post published successfully")
        String message,

        @Schema(description = "True when the post was scheduled for future publishing",
                example = "false")
        boolean scheduled

) {

    // -----------------------------------------------------------------------
    // Static factory helpers for clean construction at call sites
    // -----------------------------------------------------------------------

    /** Creates a successful, immediately-published response. */
    public static PostResponse published(String postId, String url) {
        return new PostResponse(postId, true, url, "Post published successfully", false);
    }

    /** Creates a successful scheduled-post response. */
    public static PostResponse scheduled(String postId) {
        return new PostResponse(postId, true, null, "Post scheduled successfully", true);
    }

    /** Creates a success response without a URL (e.g. video/reel uploads). */
    public static PostResponse success(String postId, String message) {
        return new PostResponse(postId, true, null, message, false);
    }

    /** Creates an error response. */
    public static PostResponse error(String message) {
        return new PostResponse(null, false, null, message, false);
    }
}
