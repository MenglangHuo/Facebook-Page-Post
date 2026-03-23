package com.facebook.poster.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * Request for a single-photo Facebook post.
 *
 * <p>Supply EITHER a binary {@code image} multipart file OR a {@code photoUrl} pointing
 * to a publicly accessible image. If both are provided, the binary file takes priority.</p>
 *
 * @param message              Caption for the photo post
 * @param photoUrl             Publicly accessible URL of the image (alternative to file upload)
 * @param link                 Optional link to attach alongside the photo
 * @param scheduledPublishTime Optional ISO 8601 UTC datetime for scheduling
 */
@Schema(description = "Multipart request to post a single photo to Facebook")
public record PhotoRequest(

        @Schema(description = "Name of the partner to post to",
                example = "my-page",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @jakarta.validation.constraints.NotBlank(message = "partnerName is required")
        String partnerName,

        @Schema(description = "Caption / message for the photo",
                example = "Beautiful sunset today! 🌅")
        @Size(max = 63206, message = "message must be at most 63206 characters")
        String message,

        @Schema(description = "Publicly accessible image URL (used when no file is uploaded)",
                example = "https://example.com/photo.jpg")
        String photoUrl,

        @Schema(description = "Optional URL to attach as a link",
                example = "https://example.com")
        String link,

        @Schema(description = "ISO 8601 UTC datetime for scheduled publishing",
                example = "2026-04-01T10:00:00Z")
        String scheduledPublishTime

) {}
