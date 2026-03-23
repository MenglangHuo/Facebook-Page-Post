package com.facebook.poster.service;

import com.facebook.poster.client.FacebookGraphClient;
import com.facebook.poster.dto.request.ReelRequest;
import com.facebook.poster.dto.response.PostResponse;
import com.facebook.poster.entity.Partner;
import com.facebook.poster.exception.FacebookApiException;
import com.facebook.poster.util.ScheduleUtil;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Service for publishing Facebook Reels to a Page via the Meta Graph API v21.0.
 *
 * <h2>Remote URL Flow (videoUrl provided)</h2>
 * <ol>
 *   <li>POST to {@code /{pageId}/video_reels} with {@code upload_phase=start},
 *       {@code video_state=UNPUBLISHED}, {@code source_type=FROM_FILE_URL},
 *       {@code file_url=<url>}.</li>
 *   <li>Then POST to {@code /{pageId}/video_reels} with {@code upload_phase=finish}
 *       to publish or schedule.</li>
 * </ol>
 *
 * <h2>Local File Upload Flow (file ≤ 100 MB)</h2>
 * <ol>
 *   <li><b>Start phase</b>: POST {@code upload_phase=start} to
 *       {@code /{pageId}/video_reels} → get {@code video_id} + {@code upload_url}.</li>
 *   <li><b>Upload phase</b>: POST the binary file to the returned {@code upload_url}
 *       as {@code multipart/form-data} with {@code Authorization: OAuth <access_token>}
 *       and the file in the {@code source} field.</li>
 *   <li><b>Finish phase</b>: POST {@code upload_phase=finish} with the {@code video_id}
 *       to publish or schedule.</li>
 * </ol>
 *
 * <p><b>Note:</b> For files larger than 100 MB the upload should be chunked using
 * the Resumable Upload API. See:
 * <a href="https://developers.facebook.com/docs/video-api/guides/reels-publishing">
 * Meta Reels Publishing Guide</a> for chunk-based upload implementation details.
 * This implementation handles single-chunk uploads for files ≤ 100 MB.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReelPostService {

    /** 100 MB — single-chunk upload limit for Reels. Files above this need chunked upload. */
    private static final long SINGLE_CHUNK_LIMIT_BYTES = 100L * 1024 * 1024;

    private final FacebookGraphClient graphClient;
    private final PartnerService partnerService;

    // -----------------------------------------------------------------------
    // Public entry point
    // -----------------------------------------------------------------------

    /**
     * Publishes (or schedules) a Reel to the configured Facebook Page.
     *
     * @param file    binary video file (max ~100 MB for single-chunk; null if URL provided)
     * @param request request metadata (caption, videoUrl, scheduledPublishTime)
     * @return {@link PostResponse} with reel video ID and status
     */
    public PostResponse publishReel(MultipartFile file, ReelRequest request) {
        boolean hasFile = file != null && !file.isEmpty();
        boolean hasUrl  = request.videoUrl() != null && !request.videoUrl().isBlank();

        if (!hasFile && !hasUrl) {
            throw new FacebookApiException(
                    "Either a video file upload or a videoUrl must be provided for a Reel", 400);
        }

        log.info("Publishing Reel | hasFile={} | videoUrl={} | scheduled={}",
                hasFile, request.videoUrl(), request.scheduledPublishTime());

        Partner partner = partnerService.getPartnerByName(request.partnerName());

        if (hasFile) {
            return publishReelFromFile(partner, file, request);
        } else {
            return publishReelFromUrl(partner, request);
        }
    }

    // -----------------------------------------------------------------------
    // Remote URL flow
    // -----------------------------------------------------------------------

    /**
     * Publishes a Reel using a remote video URL (simpler flow — no binary upload needed).
     *
     * <p>Uses the {@code source_type=FROM_FILE_URL} parameter so Facebook fetches
     * the video from the provided URL directly.</p>
     */
    private PostResponse publishReelFromUrl(Partner partner, ReelRequest request) {
        log.debug("Reel URL flow: start phase | url={}", request.videoUrl());

        String endpoint = "/" + partner.getFacebookPageId() + "/video_reels";
        Optional<Long> scheduledTs = ScheduleUtil.toUnixSeconds(request.scheduledPublishTime());

        // ---- Start phase: register the remote URL ----
        MultiValueMap<String, String> startParams = new LinkedMultiValueMap<>();
        startParams.add("upload_phase", "start");
        startParams.add("video_state", "UNPUBLISHED");
        startParams.add("source_type", "FROM_FILE_URL");
        startParams.add("file_url", request.videoUrl());

        JsonNode startResponse = graphClient.postForm(endpoint, partner.getAccessToken(), startParams);
        String videoId = startResponse.path("video_id").asText();

        if (videoId.isBlank()) {
            throw new FacebookApiException(
                    "Reel start phase returned no video_id: " + startResponse, 500);
        }
        log.debug("Reel start phase complete | video_id={}", videoId);

        // ---- Finish phase: publish or schedule ----
        return finishReelUpload(endpoint, partner.getAccessToken(), videoId, request.caption(), scheduledTs);
    }

    // -----------------------------------------------------------------------
    // Local file upload flow (single chunk, ≤ 100 MB)
    // -----------------------------------------------------------------------

    /**
     * Publishes a Reel by uploading a local binary file.
     *
     * <p><b>Start</b> → get {@code video_id} + {@code upload_url}.<br>
     * <b>Upload</b> → POST binary to the returned {@code upload_url}.<br>
     * <b>Finish</b> → publish or schedule using {@code video_id}.</p>
     *
     * <p>If the file exceeds {@value #SINGLE_CHUNK_LIMIT_BYTES} bytes, a warning is logged
     * and the upload is attempted anyway — Facebook may reject it.
     * TODO: Implement chunked/resumable upload for files > 100 MB.</p>
     */
    private PostResponse publishReelFromFile(Partner partner, MultipartFile file, ReelRequest request) {
        if (file.getSize() > SINGLE_CHUNK_LIMIT_BYTES) {
            log.warn("Reel file size ({} bytes) exceeds the recommended single-chunk limit (100 MB). "
                    + "Consider implementing chunked upload for large files.", file.getSize());
            // NOTE: For files > 100 MB implement the Resumable Upload API:
            // https://developers.facebook.com/docs/video-api/guides/resumable-upload
        }

        String endpoint = "/" + partner.getFacebookPageId() + "/video_reels";
        Optional<Long> scheduledTs = ScheduleUtil.toUnixSeconds(request.scheduledPublishTime());

        // ---- Step 1: Start phase — get video_id and upload_url ----
        log.debug("Reel file flow: start phase | filename={} size={}",
                file.getOriginalFilename(), file.getSize());

        MultiValueMap<String, String> startParams = new LinkedMultiValueMap<>();
        startParams.add("upload_phase", "start");
        startParams.add("video_state", "UNPUBLISHED");

        JsonNode startResponse = graphClient.postForm(endpoint, partner.getAccessToken(), startParams);
        String videoId   = startResponse.path("video_id").asText();
        String uploadUrl = startResponse.path("upload_url").asText();

        if (videoId.isBlank() || uploadUrl.isBlank()) {
            throw new FacebookApiException(
                    "Reel start phase returned incomplete data: " + startResponse, 500);
        }
        log.debug("Reel start phase complete | video_id={} | upload_url={}", videoId, uploadUrl);

        // ---- Step 2: Binary upload to the dedicated upload_url ----
        // The upload URL is absolute (e.g. https://rupload.facebook.com/...).
        // We use the multipartRestClient with the FULL URL (not relative path).
        Map<String, String> uploadParams = new HashMap<>();

        log.debug("Reel file flow: uploading binary to upload_url");
        graphClient.postMultipartFile(uploadUrl, partner.getAccessToken(), file, "source", uploadParams);
        log.debug("Reel file flow: binary upload complete");

        // ---- Step 3: Finish phase — publish or schedule ----
        return finishReelUpload(endpoint, partner.getAccessToken(), videoId, request.caption(), scheduledTs);
    }

    // -----------------------------------------------------------------------
    // Finish phase (shared by both flows)
    // -----------------------------------------------------------------------

    /**
     * Completes the Reel upload by sending the finish phase request.
     *
     * @param endpoint    the {@code /{pageId}/video_reels} endpoint
     * @param videoId     the video ID obtained from the start phase
     * @param caption     the Reel caption
     * @param scheduledTs optional Unix epoch seconds for scheduling
     * @return structured {@link PostResponse}
     */
    private PostResponse finishReelUpload(String endpoint, String accessToken, String videoId,
                                           String caption, Optional<Long> scheduledTs) {
        log.debug("Reel finish phase | video_id={} | scheduled={}", videoId, scheduledTs.isPresent());

        MultiValueMap<String, String> finishParams = new LinkedMultiValueMap<>();
        finishParams.add("upload_phase", "finish");
        finishParams.add("video_id", videoId);
        finishParams.add("video_state", scheduledTs.isPresent() ? "SCHEDULED" : "PUBLISHED");

        if (caption != null && !caption.isBlank()) {
            finishParams.add("description", caption);
        }

        scheduledTs.ifPresent(ts -> finishParams.add("scheduled_publish_time", ts.toString()));

        JsonNode finishResponse = graphClient.postForm(endpoint, accessToken, finishParams);
        log.debug("Reel finish phase response: {}", finishResponse);

        boolean isScheduled = scheduledTs.isPresent();
        log.info("Reel {} | video_id={}", isScheduled ? "scheduled" : "published", videoId);

        return isScheduled
                ? PostResponse.scheduled(videoId)
                : PostResponse.success(videoId, "Reel published successfully");
    }
}
