package com.facebook.poster.service;

import com.facebook.poster.client.FacebookGraphClient;
import com.facebook.poster.dto.request.PhotoRequest;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service for publishing single-photo and multi-photo (album/carousel) posts
 * to a Facebook Page via the Meta Graph API v21.0.
 *
 * <h2>Single Photo Flow</h2>
 * <ol>
 *   <li>POST binary file (or URL) to {@code /{pageId}/photos}</li>
 *   <li>Optionally set {@code scheduled_publish_time} + {@code published=false}</li>
 * </ol>
 *
 * <h2>Multi-Photo (Album/Carousel) Flow</h2>
 * <p>As documented in the Meta Graph API for album posts:</p>
 * <ol>
 *   <li>Upload each photo to {@code /{pageId}/photos} with {@code published=false}
 *       to get a {@code media_fbid} for each image.</li>
 *   <li>Create the feed post to {@code /{pageId}/feed} using
 *       {@code attached_media[0]={"media_fbid":"id1"}, attached_media[1]=...}.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PhotoPostService {

    private final FacebookGraphClient graphClient;
    private final PartnerService partnerService;

    // -----------------------------------------------------------------------
    // Single Photo
    // -----------------------------------------------------------------------

    /**
     * Publishes (or schedules) a single photo post.
     *
     * @param file    binary image file (may be null if photoUrl is provided)
     * @param request request metadata (message, photoUrl, link, scheduledPublishTime)
     * @return {@link PostResponse} with post ID and status
     */
    public PostResponse publishSinglePhoto(MultipartFile file, PhotoRequest request) {
        log.info("Publishing single photo post | hasFile={} | photoUrl={} | scheduled={}",
                file != null && !file.isEmpty(), request.photoUrl(), request.scheduledPublishTime());

        boolean hasFile = file != null && !file.isEmpty();
        boolean hasUrl  = request.photoUrl() != null && !request.photoUrl().isBlank();

        if (!hasFile && !hasUrl) {
            throw new FacebookApiException("Either a file upload or a photoUrl must be provided", 400);
        }

        Partner partner = partnerService.getPartnerByName(request.partnerName());
        String endpoint = "/" + partner.getFacebookPageId() + "/photos";
        Optional<Long> scheduledTs = ScheduleUtil.toUnixSeconds(request.scheduledPublishTime());

        JsonNode response;

        if (hasFile) {
            // ---- Binary upload path ----
            Map<String, String> extraParams = new HashMap<>();
            if (request.message() != null) extraParams.put("caption", request.message());
            if (request.link() != null)    extraParams.put("link", request.link());

            scheduledTs.ifPresentOrElse(ts -> {
                extraParams.put("published", "false");
                extraParams.put("scheduled_publish_time", ts.toString());
            }, () -> extraParams.put("published", "true"));

            response = graphClient.postMultipartFile(endpoint, partner.getAccessToken(), file, "source", extraParams);

        } else {
            // ---- URL upload path ----
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("url", request.photoUrl());
            if (request.message() != null) params.add("caption", request.message());
            if (request.link() != null)    params.add("link", request.link());

            scheduledTs.ifPresentOrElse(ts -> {
                params.add("published", "false");
                params.add("scheduled_publish_time", ts.toString());
            }, () -> params.add("published", "true"));

            response = graphClient.postForm(endpoint, partner.getAccessToken(), params);
        }

        String postId = response.path("id").asText();
        boolean isScheduled = scheduledTs.isPresent();

        log.info("Single photo post {} | postId={}", isScheduled ? "scheduled" : "published", postId);
        return isScheduled
                ? PostResponse.scheduled(postId)
                : PostResponse.published(postId, buildPhotoUrl(postId));
    }

    // -----------------------------------------------------------------------
    // Multi-Photo Album / Carousel
    // -----------------------------------------------------------------------

    /**
     * Publishes (or schedules) a multi-photo album post.
     *
     * <p><b>Step 1:</b> Each photo is first uploaded to {@code /{pageId}/photos}
     * with {@code published=false} to obtain a {@code media_fbid}.</p>
     *
     * <p><b>Step 2:</b> A feed post is created at {@code /{pageId}/feed} using
     * {@code attached_media[N]={"media_fbid":"..."}} for each photo.</p>
     *
     * @param files     list of binary image files (may be null/empty if photoUrls are provided)
     * @param photoUrls list of publicly accessible image URLs (used if files are not provided)
     * @param message   album caption
     * @param scheduledPublishTime optional ISO 8601 schedule datetime
     * @return {@link PostResponse} with post ID and status
     */
    public PostResponse publishMultiPhoto(List<MultipartFile> files,
                                          com.facebook.poster.dto.request.MultiPhotoRequest request) {
        List<String> photoUrls = request.photoUrls();
        String message = request.message();
        String scheduledPublishTime = request.scheduledPublishTime();
        
        boolean hasFiles = files != null && files.stream().anyMatch(f -> !f.isEmpty());
        boolean hasUrls  = photoUrls != null && !photoUrls.isEmpty();

        if (!hasFiles && !hasUrls) {
            throw new FacebookApiException(
                    "Either image files or photoUrls must be provided for a multi-photo post", 400);
        }

        int count = hasFiles ? files.size() : photoUrls.size();
        if (count > 10) {
            throw new FacebookApiException(
                    "Facebook supports a maximum of 10 photos per album post (received " + count + ")", 400);
        }

        log.info("Publishing multi-photo album | photoCount={} | hasFiles={} | scheduled={}",
                count, hasFiles, scheduledPublishTime);

        Partner partner = partnerService.getPartnerByName(request.partnerName());

        // ---- Step 1: Upload each photo with published=false to collect media_fbids ----
        List<String> mediaFbids = new ArrayList<>();

        if (hasFiles) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String fbid = uploadPhotoUnpublished(partner, file, null);
                    mediaFbids.add(fbid);
                    log.debug("Uploaded photo → media_fbid={}", fbid);
                }
            }
        } else {
            for (String url : photoUrls) {
                String fbid = uploadPhotoUnpublishedByUrl(partner, url);
                mediaFbids.add(fbid);
                log.debug("Uploaded photo by URL → media_fbid={}", fbid);
            }
        }

        log.info("All {} photos uploaded as unpublished. Creating album feed post.", mediaFbids.size());

        // ---- Step 2: Create the album feed post with attached_media[] ----
        String feedEndpoint = "/" + partner.getFacebookPageId() + "/feed";
        MultiValueMap<String, String> feedParams = new LinkedMultiValueMap<>();

        if (message != null && !message.isBlank()) {
            feedParams.add("message", message);
        }

        // Attach each photo using indexed attached_media[] params
        // Format: attached_media[0]={"media_fbid":"123"}, attached_media[1]={"media_fbid":"456"} ...
        for (int i = 0; i < mediaFbids.size(); i++) {
            feedParams.add("attached_media[" + i + "]",
                    "{\"media_fbid\":\"" + mediaFbids.get(i) + "\"}");
        }

        Optional<Long> scheduledTs = ScheduleUtil.toUnixSeconds(scheduledPublishTime);
        scheduledTs.ifPresentOrElse(ts -> {
            feedParams.add("published", "false");
            feedParams.add("scheduled_publish_time", ts.toString());
        }, () -> feedParams.add("published", "true"));

        JsonNode feedResponse = graphClient.postForm(feedEndpoint, partner.getAccessToken(), feedParams);
        String postId = feedResponse.path("id").asText();

        boolean isScheduled = scheduledTs.isPresent();
        log.info("Multi-photo album {} | postId={}", isScheduled ? "scheduled" : "published", postId);

        return isScheduled
                ? PostResponse.scheduled(postId)
                : PostResponse.published(postId, buildPhotoUrl(postId));
    }

    // -----------------------------------------------------------------------
    // Internal: upload a single photo as unpublished (to get media_fbid)
    // -----------------------------------------------------------------------

    /**
     * Uploads a binary photo to {@code /{pageId}/photos} with {@code published=false}.
     *
     * @return the {@code media_fbid} of the uploaded photo
     */
    private String uploadPhotoUnpublished(Partner partner, MultipartFile file, String caption) {
        String endpoint = "/" + partner.getFacebookPageId() + "/photos";
        Map<String, String> params = new HashMap<>();
        params.put("published", "false");
        if (caption != null) params.put("caption", caption);

        JsonNode response = graphClient.postMultipartFile(endpoint, partner.getAccessToken(), file, "source", params);
        String fbid = response.path("id").asText();

        if (fbid.isBlank()) {
            throw new FacebookApiException(
                    "Failed to upload photo (no id returned): " + response, 500);
        }
        return fbid;
    }

    /**
     * Uploads a photo by URL to {@code /{pageId}/photos} with {@code published=false}.
     *
     * @return the {@code media_fbid} of the uploaded photo
     */
    private String uploadPhotoUnpublishedByUrl(Partner partner, String photoUrl) {
        String endpoint = "/" + partner.getFacebookPageId() + "/photos";
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("url", photoUrl);
        params.add("published", "false");

        JsonNode response = graphClient.postForm(endpoint, partner.getAccessToken(), params);
        String fbid = response.path("id").asText();

        if (fbid.isBlank()) {
            throw new FacebookApiException(
                    "Failed to upload photo by URL (no id returned): " + response, 500);
        }
        return fbid;
    }

    private String buildPhotoUrl(String postId) {
        return "https://www.facebook.com/photo/?fbid=" + postId;
    }
}
