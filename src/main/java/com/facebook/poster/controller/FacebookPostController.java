package com.facebook.poster.controller;

import com.facebook.poster.dto.request.MultiPhotoRequest;
import com.facebook.poster.dto.request.PhotoRequest;
import com.facebook.poster.dto.request.ReelRequest;
import com.facebook.poster.dto.request.TextLinkRequest;
import com.facebook.poster.dto.request.VideoRequest;
import com.facebook.poster.dto.response.PostResponse;
import com.facebook.poster.service.PhotoPostService;
import com.facebook.poster.service.ReelPostService;
import com.facebook.poster.service.TextPostService;
import com.facebook.poster.service.VideoPostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller exposing all Facebook Page posting endpoints.
 *
 * <p>Base path: {@code /api/facebook/posts}</p>
 *
 * <p>All endpoints support an optional {@code scheduledPublishTime} parameter
 * (ISO 8601 UTC, e.g. {@code "2026-04-01T10:00:00Z"}) that defers publishing
 * to a future time via the Meta Graph API scheduled post feature.</p>
 */
@RestController
@RequestMapping("/api/facebook/posts")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Facebook Page Posts",
     description = "Publish text, photos, videos, and reels to a Facebook Page via Meta Graph API v21.0")
public class FacebookPostController {

    private final TextPostService  textPostService;
    private final PhotoPostService photoPostService;
    private final VideoPostService videoPostService;
    private final ReelPostService  reelPostService;

    // =========================================================================
    // 1. Text / Link post
    // =========================================================================

    /**
     * POST /api/facebook/posts/text-link
     * Publishes a plain text or text+link post to the Facebook Page.
     */
    @PostMapping("/text-link")
    @Operation(
        summary = "Publish a text or text+link post",
        description = """
            Publishes a text-only or text+link post to the Facebook Page feed.
            
            - Supply `message` (required) and optionally `link` for a link preview.
            - Supply `scheduledPublishTime` (ISO 8601 UTC) to schedule the post for later.
            
            **Example:** `{"message":"Hello world!","link":"https://example.com"}`
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Post created or scheduled successfully",
                     content = @Content(schema = @Schema(implementation = PostResponse.class))),
        @ApiResponse(responseCode = "400", description = "Validation error or Facebook API rejection",
                     content = @Content(schema = @Schema(implementation = PostResponse.class))),
        @ApiResponse(responseCode = "502", description = "Facebook API server error",
                     content = @Content(schema = @Schema(implementation = PostResponse.class)))
    })
    public ResponseEntity<PostResponse> postTextLink(
            @Valid @RequestBody TextLinkRequest request) {

        log.info("POST /text-link | message='{}'... | link={} | scheduled={}",
                truncate(request.message(), 60), request.link(), request.scheduledPublishTime());

        PostResponse response = textPostService.publishTextPost(request);
        return ResponseEntity.ok(response);
    }

    // =========================================================================
    // 2. YouTube embed post
    // =========================================================================

    /**
     * POST /api/facebook/posts/youtube
     * Publishes a YouTube video embed post to the Facebook Page.
     */
    @PostMapping("/youtube")
    @Operation(
        summary = "Publish a YouTube video embed post",
        description = """
            Publishes a post with an embedded YouTube video player.
            
            - Provide the YouTube URL as `link` — Facebook automatically renders the player.
            - Add a `message` for the post caption.
            - Supply `scheduledPublishTime` (ISO 8601 UTC) to schedule the post for later.
            
            **Example:** `{"message":"Watch this!","link":"https://www.youtube.com/watch?v=dQw4w9WgXcQ"}`
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "YouTube embed post created or scheduled"),
        @ApiResponse(responseCode = "400", description = "Validation error or Facebook API rejection"),
        @ApiResponse(responseCode = "502", description = "Facebook API server error")
    })
    public ResponseEntity<PostResponse> postYouTube(
            @Valid @RequestBody TextLinkRequest request) {

        log.info("POST /youtube | url={} | scheduled={}",
                request.link(), request.scheduledPublishTime());

        PostResponse response = textPostService.publishYouTubePost(request);
        return ResponseEntity.ok(response);
    }

    // =========================================================================
    // 3. Single Photo post
    // =========================================================================

    /**
     * POST /api/facebook/posts/photo
     * Publishes a single photo post (multipart or by URL).
     */
    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Publish a single photo post",
        description = """
            Publishes a single photo to the Facebook Page.
            
            Provide EITHER:
            - `image` — binary file upload (JPEG, PNG, etc., max 50 MB), OR
            - `photoUrl` — publicly accessible image URL.
            
            Optional fields: `message` (caption), `link` (attached URL), `scheduledPublishTime`.
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Photo post created or scheduled"),
        @ApiResponse(responseCode = "400", description = "Validation error or Facebook API rejection"),
        @ApiResponse(responseCode = "413", description = "File too large (max 50 MB)"),
        @ApiResponse(responseCode = "502", description = "Facebook API server error")
    })
    public ResponseEntity<PostResponse> postPhoto(
            @Parameter(description = "Name of the partner to post to")
            @RequestParam("partnerName") String partnerName,

            @Parameter(description = "Binary image file (JPEG, PNG, GIF, etc.)")
            @RequestPart(value = "image", required = false) MultipartFile image,

            @Parameter(description = "Post caption")
            @RequestParam(required = false) String message,

            @Parameter(description = "Publicly accessible image URL (alternative to file upload)")
            @RequestParam(required = false) String photoUrl,

            @Parameter(description = "Optional URL to attach as a link preview")
            @RequestParam(required = false) String link,

            @Parameter(description = "ISO 8601 UTC datetime for scheduled publishing, e.g. 2026-04-01T10:00:00Z")
            @RequestParam(required = false) String scheduledPublishTime) {

        log.info("POST /photo | hasFile={} | photoUrl={} | scheduled={}",
                image != null && !image.isEmpty(), photoUrl, scheduledPublishTime);

        PhotoRequest request = new PhotoRequest(partnerName, message, photoUrl, link, scheduledPublishTime);
        PostResponse response = photoPostService.publishSinglePhoto(image, request);
        return ResponseEntity.ok(response);
    }

    // =========================================================================
    // 4. Multi-Photo (Album / Carousel) post
    // =========================================================================

    /**
     * POST /api/facebook/posts/multi-photo
     * Publishes a photo album / carousel post (up to 10 photos).
     */
    @PostMapping(value = "/multi-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Publish a multi-photo album/carousel post",
        description = """
            Publishes a photo album (carousel) to the Facebook Page with up to 10 photos.
            
            **Implementation follows the official Meta docs:**
            1. Each photo is first uploaded to `/{pageId}/photos` with `published=false` to get a `media_fbid`.
            2. A feed post is then created using `attached_media[0]={"media_fbid":"id1"}` etc.
            
            Provide EITHER:
            - `images` — list of binary file uploads (max 10, each max 50 MB), OR
            - `photoUrls` — comma-separated or repeated `photoUrls` query params.
            
            Optional: `message` (album caption), `scheduledPublishTime`.
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Album post created or scheduled"),
        @ApiResponse(responseCode = "400", description = "Validation error or Facebook API rejection"),
        @ApiResponse(responseCode = "413", description = "File too large (max 50 MB per photo)"),
        @ApiResponse(responseCode = "502", description = "Facebook API server error")
    })
    public ResponseEntity<PostResponse> postMultiPhoto(
            @Parameter(description = "Name of the partner to post to")
            @RequestParam("partnerName") String partnerName,

            @Parameter(description = "Binary image files (max 10)")
            @RequestPart(value = "images", required = false) List<MultipartFile> images,

            @Parameter(description = "Album caption")
            @RequestParam(required = false) String message,

            @Parameter(description = "List of publicly accessible image URLs (alternative to file uploads)")
            @RequestParam(required = false) List<String> photoUrls,

            @Parameter(description = "ISO 8601 UTC datetime for scheduled publishing")
            @RequestParam(required = false) String scheduledPublishTime) {

        int fileCount = images != null ? images.size() : 0;
        int urlCount  = photoUrls != null ? photoUrls.size() : 0;

        log.info("POST /multi-photo | fileCount={} | urlCount={} | scheduled={}",
                fileCount, urlCount, scheduledPublishTime);

        MultiPhotoRequest request = new MultiPhotoRequest(partnerName, message, photoUrls, scheduledPublishTime);
        PostResponse response = photoPostService.publishMultiPhoto(
                images, request);
        return ResponseEntity.ok(response);
    }

    // =========================================================================
    // 5. Video post
    // =========================================================================

    /**
     * POST /api/facebook/posts/video
     * Publishes a video post to the Facebook Page.
     */
    @PostMapping(value = "/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Publish a video post",
        description = """
            Publishes a video to the Facebook Page feed via `/{pageId}/videos`.
            
            Provide EITHER:
            - `video` — binary video file upload (MP4 recommended, max 500 MB), OR
            - `videoUrl` — publicly accessible MP4 URL (Facebook fetches it remotely).
            
            Optional: `title`, `description` (post message), `scheduledPublishTime`.
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Video posted or scheduled"),
        @ApiResponse(responseCode = "400", description = "Validation error or Facebook API rejection"),
        @ApiResponse(responseCode = "413", description = "File too large (max 500 MB)"),
        @ApiResponse(responseCode = "502", description = "Facebook API server error")
    })
    public ResponseEntity<PostResponse> postVideo(
            @Parameter(description = "Name of the partner to post to")
            @RequestParam("partnerName") String partnerName,

            @Parameter(description = "Binary video file (MP4, MOV, etc., max 500 MB)")
            @RequestPart(value = "video", required = false) MultipartFile video,

            @Parameter(description = "Video title")
            @RequestParam(required = false) String title,

            @Parameter(description = "Video description / post message")
            @RequestParam(required = false) String description,

            @Parameter(description = "Publicly accessible video URL (alternative to file upload)")
            @RequestParam(required = false) String videoUrl,

            @Parameter(description = "ISO 8601 UTC datetime for scheduled publishing")
            @RequestParam(required = false) String scheduledPublishTime) {

        log.info("POST /video | hasFile={} | videoUrl={} | scheduled={}",
                video != null && !video.isEmpty(), videoUrl, scheduledPublishTime);

        VideoRequest request = new VideoRequest(partnerName, title, description, videoUrl, scheduledPublishTime);
        PostResponse response = videoPostService.publishVideo(video, request);
        return ResponseEntity.ok(response);
    }

    // =========================================================================
    // 6. Reel post
    // =========================================================================

    /**
     * POST /api/facebook/posts/reel
     * Publishes a Facebook Reel to the Page.
     */
    @PostMapping(value = "/reel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Publish a Facebook Reel",
        description = """
            Publishes a Reel to the Facebook Page via `/{pageId}/video_reels`.
            
            **Remote URL flow** (when `videoUrl` is provided):
            Uses `source_type=FROM_FILE_URL` — Facebook fetches the video from your URL.
            
            **Local file flow** (when `video` file is uploaded, ≤ 100 MB):
            Uses start → upload → finish phased upload:
            1. Start phase: POST `upload_phase=start` → get `video_id` + `upload_url`
            2. Upload phase: POST binary to `upload_url`
            3. Finish phase: POST `upload_phase=finish` with `video_id` to publish/schedule
            
            > ⚠️ For files > 100 MB, implement chunked/resumable upload (see Meta docs).
            
            Optional: `caption`, `scheduledPublishTime`.
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Reel published or scheduled"),
        @ApiResponse(responseCode = "400", description = "Validation error or Facebook API rejection"),
        @ApiResponse(responseCode = "413", description = "File too large (max 500 MB configured)"),
        @ApiResponse(responseCode = "502", description = "Facebook API server error")
    })
    public ResponseEntity<PostResponse> postReel(
            @Parameter(description = "Name of the partner to post to")
            @RequestParam("partnerName") String partnerName,

            @Parameter(description = "Binary video file for the Reel (MP4, max ~100 MB for single-chunk upload)")
            @RequestPart(value = "video", required = false) MultipartFile video,

            @Parameter(description = "Reel caption")
            @RequestParam(required = false) String caption,

            @Parameter(description = "Publicly accessible MP4 URL (alternative to file upload)")
            @RequestParam(required = false) String videoUrl,

            @Parameter(description = "ISO 8601 UTC datetime for scheduled publishing")
            @RequestParam(required = false) String scheduledPublishTime) {

        log.info("POST /reel | hasFile={} | videoUrl={} | scheduled={}",
                video != null && !video.isEmpty(), videoUrl, scheduledPublishTime);

        ReelRequest request = new ReelRequest(partnerName, caption, videoUrl, scheduledPublishTime);
        PostResponse response = reelPostService.publishReel(video, request);
        return ResponseEntity.ok(response);
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /** Truncates a string for safe log output. */
    private String truncate(String s, int maxLen) {
        if (s == null) return "null";
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "...";
    }
}
