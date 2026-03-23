package com.facebook.poster.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * Request for a video Facebook post.
 *
 * <p>Supply EITHER a binary {@code video} multipart file OR a {@code videoUrl} pointing
 * to a publicly accessible MP4. If both are provided, the binary file takes priority.</p>
 *
 * @param title                Video title
 * @param description          Video description / message
 * @param videoUrl             Publicly accessible video URL (alternative to file upload)
 * @param scheduledPublishTime Optional ISO 8601 UTC datetime for scheduling
 */
@Schema(description = "Multipart request to post a video to a Facebook Page")
public record VideoRequest(

        @Schema(description = "Name of the partner to post to",
                example = "my-page",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @jakarta.validation.constraints.NotBlank(message = "partnerName is required")
        String partnerName,

        @Schema(description = "Video title",
                example = "Product Demo — Spring 2026")
        @Size(max = 255, message = "title must be at most 255 characters")
        String title,

        @Schema(description = "Video description / message",
                example = "Watch our latest product demo showcasing new features.")
        @Size(max = 63206, message = "description must be at most 63206 characters")
        String description,

        @Schema(description = "Publicly accessible video URL (used when no file is uploaded)",
                example = "https://example.com/video.mp4")
        String videoUrl,

        @Schema(description = "ISO 8601 UTC datetime for scheduled publishing",
                example = "2026-04-01T10:00:00Z")
        String scheduledPublishTime

) {}
