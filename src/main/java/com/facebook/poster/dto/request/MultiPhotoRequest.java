package com.facebook.poster.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request for a multi-photo (album / carousel) Facebook post.
 *
 * <p>Supply EITHER binary multipart {@code images} files OR a list of {@code photoUrls}.
 * If both are provided, binary files take priority.</p>
 *
 * <p>Facebook supports up to 10 photos per album post.</p>
 *
 * @param message              Album caption / message
 * @param photoUrls            List of publicly accessible image URLs (alternative to file uploads)
 * @param scheduledPublishTime Optional ISO 8601 UTC datetime for scheduling
 */
@Schema(description = "Multipart request to post a photo album (carousel) to Facebook")
public record MultiPhotoRequest(

        @Schema(description = "Name of the partner to post to",
                example = "my-page",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @jakarta.validation.constraints.NotBlank(message = "partnerName is required")
        String partnerName,

        @Schema(description = "Album caption / message",
                example = "Photos from our team event! 🎉")
        @Size(max = 63206, message = "message must be at most 63206 characters")
        String message,

        @Schema(description = "List of publicly accessible image URLs (max 10)",
                example = "[\"https://example.com/photo1.jpg\", \"https://example.com/photo2.jpg\"]")
        @Size(max = 10, message = "Facebook supports a maximum of 10 photos per album post")
        List<String> photoUrls,

        @Schema(description = "ISO 8601 UTC datetime for scheduled publishing",
                example = "2026-04-01T10:00:00Z")
        String scheduledPublishTime

) {}
