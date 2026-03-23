package com.facebook.poster.service;

import com.facebook.poster.client.FacebookGraphClient;
import com.facebook.poster.dto.request.TextLinkRequest;
import com.facebook.poster.dto.response.PostResponse;
import com.facebook.poster.entity.Partner;
import com.facebook.poster.util.ScheduleUtil;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.Optional;

/**
 * Service for publishing text-only and text+link posts (including YouTube embeds)
 * to a Facebook Page via {@code /{pageId}/feed}.
 *
 * <p>YouTube URLs are automatically embedded as a video player by Facebook
 * when passed as the {@code link} field — no special handling required.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TextPostService {

    private final FacebookGraphClient graphClient;
    private final PartnerService partnerService;

    // -----------------------------------------------------------------------
    // Text / Link post
    // -----------------------------------------------------------------------

    /**
     * Publishes (or schedules) a text or text+link post on the configured Facebook Page.
     *
     * @param request the post request containing message, optional link, and optional schedule time
     * @return {@link PostResponse} with post ID and status
     */
    public PostResponse publishTextPost(TextLinkRequest request) {
        log.info("Publishing text/link post | scheduled={}", request.scheduledPublishTime());

        Partner partner = partnerService.getPartnerByName(request.partnerName());
        String endpoint = "/" + partner.getFacebookPageId() + "/feed";
        MultiValueMap<String, String> params = buildFeedParams(
                request.message(),
                request.link(),
                request.scheduledPublishTime()
        );

        JsonNode response = graphClient.postForm(endpoint, partner.getAccessToken(), params);
        return buildResponse(response, request.scheduledPublishTime());
    }

    // -----------------------------------------------------------------------
    // YouTube post (identical flow — Facebook auto-embeds the player)
    // -----------------------------------------------------------------------

    /**
     * Publishes (or schedules) a YouTube video embed post.
     *
     * <p>Facebook's crawler picks up the YouTube URL and renders an embedded player
     * automatically — no special API field is needed beyond {@code link}.</p>
     *
     * @param request the post request with the YouTube URL as {@code link}
     * @return {@link PostResponse} with post ID and status
     */
    public PostResponse publishYouTubePost(TextLinkRequest request) {
        log.info("Publishing YouTube embed post | url={} | scheduled={}",
                request.link(), request.scheduledPublishTime());

        // Identical to text+link — Facebook handles YouTube embed automatically
        return publishTextPost(request);
    }

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

    /**
     * Builds the form parameters for a {@code /{pageId}/feed} call.
     *
     * @param message   post message
     * @param link      optional URL (link preview or YouTube)
     * @param scheduled optional ISO 8601 schedule datetime
     * @return populated {@link MultiValueMap}
     */
    private MultiValueMap<String, String> buildFeedParams(String message, String link, String scheduled) {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("message", message);

        if (link != null && !link.isBlank()) {
            params.add("link", link);
        }

        Optional<Long> scheduledTs = ScheduleUtil.toUnixSeconds(scheduled);
        if (scheduledTs.isPresent()) {
            params.add("published", "false");
            params.add("scheduled_publish_time", scheduledTs.get().toString());
        } else {
            params.add("published", "true");
        }

        return params;
    }

    /**
     * Maps the Graph API JSON response to a {@link PostResponse}.
     *
     * <p>A successful feed post returns {@code { "id": "pageId_postId" }}.</p>
     *
     * @param responseNode  raw JSON from Graph API
     * @param scheduledTime the original schedule string (null/blank → immediate)
     * @return structured post response
     */
    private PostResponse buildResponse(JsonNode responseNode, String scheduledTime) {
        String postId = responseNode.path("id").asText();
        boolean isScheduled = scheduledTime != null && !scheduledTime.isBlank();

        if (isScheduled) {
            return PostResponse.scheduled(postId);
        }

        // Build a direct Facebook permalink from the post ID (format: pageId_postId)
        String url = buildPostUrl(postId);
        return PostResponse.published(postId, url);
    }

    /**
     * Constructs a direct permalink for a feed post.
     * Facebook post IDs for pages use the format "pageId_postId".
     */
    private String buildPostUrl(String postId) {
        return "https://www.facebook.com/permalink.php?story_fbid=" + postId;
    }
}
