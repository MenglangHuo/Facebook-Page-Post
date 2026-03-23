package com.facebook.poster.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * Request for publishing a Facebook Reel to a Page.
 *
 * <p>Supply EITHER a binary {@code video} multipart file (≤ 100 MB for single-chunk upload)
 * OR a {@code videoUrl} pointing to a publicly accessible MP4 for the remote URL flow.</p>
 *
 * <p>For files larger than 100 MB use the resumable upload / chunked upload API
 * (not yet implemented — see comment in {@code ReelService}).</p>
 *
 * @param caption              Reel caption
 * @param videoUrl             Publicly accessible MP4 URL (alternative to file upload)
 * @param scheduledPublishTime Optional ISO 8601 UTC datetime for scheduling
 */
@Schema(description = "Multipart request to publish a Reel to a Facebook Page")
public record ReelRequest(

        @Schema(description = "Name of the partner to post to",
                example = "my-page",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @jakarta.validation.constraints.NotBlank(message = "partnerName is required")
        String partnerName,

        @Schema(description = "Reel caption",
                example = "Behind the scenes at our office 🎬 #BTS #Tech")
        @Size(max = 2200, message = "caption must be at most 2200 characters")
        String caption,

        @Schema(description = "Publicly accessible MP4 URL (used when no file is uploaded)",
                example = "https://example.com/reel.mp4")
        String videoUrl,

        @Schema(description = "ISO 8601 UTC datetime for scheduled publishing",
                example = "2026-04-01T10:00:00Z")
        String scheduledPublishTime

) {}
