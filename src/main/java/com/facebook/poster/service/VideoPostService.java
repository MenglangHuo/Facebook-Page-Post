package com.facebook.poster.service;

import com.facebook.poster.client.FacebookGraphClient;
import com.facebook.poster.dto.request.VideoRequest;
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
 * Service for publishing video posts to a Facebook Page via the Meta Graph API v21.0.
 *
 * <h2>Upload Flow — Binary File</h2>
 * <p>POST {@code multipart/form-data} to {@code /{pageId}/videos} with fields:
 * {@code source} (file), {@code title}, {@code description}, and optionally
 * {@code scheduled_publish_time} + {@code published=false}.</p>
 *
 * <h2>Upload Flow — Remote URL</h2>
 * <p>POST {@code application/x-www-form-urlencoded} to {@code /{pageId}/videos} with fields:
 * {@code file_url} (remote MP4), {@code title}, {@code description}.</p>
 *
 * <p><b>Note on large files:</b> For videos larger than the multipart limit configured
 * in application.yml (500 MB), use the Facebook Resumable Upload API instead.
 * See: <a href="https://developers.facebook.com/docs/video-api/guides/reels-publishing">
 * Meta Resumable Upload Docs</a>.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VideoPostService {

    private final FacebookGraphClient graphClient;
    private final PartnerService partnerService;

    // -----------------------------------------------------------------------
    // Publish video
    // -----------------------------------------------------------------------

    /**
     * Publishes (or schedules) a video post to the configured Facebook Page.
     *
     * @param file    binary video file (may be null if videoUrl is set in request)
     * @param request request metadata (title, description, videoUrl, scheduledPublishTime)
     * @return {@link PostResponse} with video ID and status
     */
    public PostResponse publishVideo(MultipartFile file, VideoRequest request) {
        boolean hasFile = file != null && !file.isEmpty();
        boolean hasUrl  = request.videoUrl() != null && !request.videoUrl().isBlank();

        if (!hasFile && !hasUrl) {
            throw new FacebookApiException(
                    "Either a video file upload or a videoUrl must be provided", 400);
        }

        log.info("Publishing video post | hasFile={} | videoUrl={} | scheduled={}",
                hasFile, request.videoUrl(), request.scheduledPublishTime());

        Partner partner = partnerService.getPartnerByName(request.partnerName());
        String endpoint = "/" + partner.getFacebookPageId() + "/videos";
        Optional<Long> scheduledTs = ScheduleUtil.toUnixSeconds(request.scheduledPublishTime());

        JsonNode response;

        if (hasFile) {
            response = uploadVideoFile(endpoint, partner.getAccessToken(), file, request, scheduledTs);
        } else {
            response = uploadVideoByUrl(endpoint, partner.getAccessToken(), request, scheduledTs);
        }

        String videoId = response.path("id").asText();
        boolean isScheduled = scheduledTs.isPresent();

        log.info("Video post {} | videoId={}", isScheduled ? "scheduled" : "published", videoId);

        return isScheduled
                ? PostResponse.scheduled(videoId)
                : PostResponse.success(videoId, "Video uploaded and published successfully");
    }

    // -----------------------------------------------------------------------
    // Internal: binary file upload
    // -----------------------------------------------------------------------

    /**
     * Uploads a binary video via multipart to {@code /{pageId}/videos}.
     */
    private JsonNode uploadVideoFile(String endpoint, String accessToken, MultipartFile file,
                                     VideoRequest request, Optional<Long> scheduledTs) {
        Map<String, String> params = new HashMap<>();

        if (request.title() != null)       params.put("title", request.title());
        if (request.description() != null) params.put("description", request.description());

        scheduledTs.ifPresentOrElse(ts -> {
            params.put("published", "false");
            params.put("scheduled_publish_time", ts.toString());
        }, () -> params.put("published", "true"));

        log.debug("Uploading video file '{}' ({} bytes) to {}",
                file.getOriginalFilename(), file.getSize(), endpoint);

        return graphClient.postMultipartFile(endpoint, accessToken, file, "source", params);
    }

    // -----------------------------------------------------------------------
    // Internal: URL-based upload
    // -----------------------------------------------------------------------

    /**
     * Uploads a video by remote URL to {@code /{pageId}/videos}.
     *
     * <p>Facebook will fetch the video from the provided URL. The URL must be
     * publicly accessible and point to a supported video format (MP4 recommended).</p>
     */
    private JsonNode uploadVideoByUrl(String endpoint, String accessToken, VideoRequest request,
                                      Optional<Long> scheduledTs) {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();

        params.add("file_url", request.videoUrl());
        if (request.title() != null)       params.add("title", request.title());
        if (request.description() != null) params.add("description", request.description());

        scheduledTs.ifPresentOrElse(ts -> {
            params.add("published", "false");
            params.add("scheduled_publish_time", ts.toString());
        }, () -> params.add("published", "true"));

        log.debug("Uploading video by URL: {}", request.videoUrl());

        return graphClient.postForm(endpoint, accessToken, params);
    }
}
