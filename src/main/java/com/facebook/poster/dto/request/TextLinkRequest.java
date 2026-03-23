package com.facebook.poster.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for text-only or text+link Facebook posts.
 *
 * @param message              The post message / caption (required)
 * @param link                 Optional URL to attach as a link preview
 * @param scheduledPublishTime Optional ISO 8601 UTC datetime for scheduling,
 *                             e.g. "2026-04-01T10:00:00Z"
 */
@Schema(description = "Request to create a text or text+link Facebook post")
public record TextLinkRequest(

        @Schema(description = "Name of the partner to post to",
                example = "my-page",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "partnerName is required")
        String partnerName,

        @Schema(description = "Post message / caption",
                example = "Check out this awesome article!",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "message is required")
        @Size(max = 63206, message = "message must be at most 63206 characters")
        String message,

        @Schema(description = "URL to attach as a link preview",
                example = "https://example.com/article")
        String link,

        @Schema(description = "ISO 8601 UTC datetime for scheduled publishing",
                example = "2026-04-01T10:00:00Z")
        String scheduledPublishTime

) {}
