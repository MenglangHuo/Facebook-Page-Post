package com.facebook.poster.client;

import com.facebook.poster.exception.FacebookApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * Low-level HTTP client wrapping {@link RestClient} for Meta Graph API calls.
 *
 * <p>All Graph API errors are caught here and re-thrown as
 * {@link FacebookApiException} so callers only deal with domain exceptions.</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FacebookGraphClient {

    private final RestClient facebookRestClient;
    private final RestClient multipartRestClient;
    private final ObjectMapper objectMapper;

    // -----------------------------------------------------------------------
    // JSON / form-data POST (text, links, scheduling params)
    // -----------------------------------------------------------------------

    /**
     * Posts a {@code application/x-www-form-urlencoded} body to a Graph API endpoint.
     *
     * @param endpoint relative path under the versioned base URL, e.g. "/{pageId}/feed"
     * @param params   form fields (access_token is appended automatically)
     * @return parsed JSON response node
     */
    public JsonNode postForm(String endpoint, String accessToken, MultiValueMap<String, String> params) {
        // Inject the page access token
        params.add("access_token", accessToken);

        log.debug("Graph API POST (form) → {} | params={}", endpoint,
                sanitizeForLog(params));

        try {
            ResponseEntity<String> response = facebookRestClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(params)
                    .retrieve()
                    .toEntity(String.class);

            log.debug("Graph API response [{}]: {}", response.getStatusCode(), response.getBody());
            return parseJson(response.getBody());

        } catch (HttpClientErrorException | HttpServerErrorException ex) {
            assert ex instanceof HttpClientErrorException;
            throw translateHttpException((HttpClientErrorException) ex);
        }
    }

    // -----------------------------------------------------------------------
    // Multipart POST — binary file upload (photos / videos)
    // -----------------------------------------------------------------------

    /**
     * Uploads a binary file to a Graph API endpoint via {@code multipart/form-data}.
     *
     * @param endpoint    relative path, e.g. "/{pageId}/photos"
     * @param accessToken the Facebook Page Access Token to use
     * @param file        the file to upload
     * @param fieldName   form field name for the file (e.g. "source" or "source")
     * @param extraParams additional string form fields (access_token appended automatically)
     * @return parsed JSON response node
     */
    public JsonNode postMultipartFile(String endpoint, String accessToken, MultipartFile file,
                                      String fieldName, Map<String, String> extraParams) {
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            // Binary file resource — Spring wraps it for multipart
            body.add(fieldName, new NamedByteArrayResource(
                    file.getBytes(), file.getOriginalFilename()));

            // Extra string fields (message, title, published, etc.)
            extraParams.forEach(body::add);
            body.add("access_token", accessToken);

            log.debug("Graph API POST (multipart-file) → {} | file={} size={}",
                    endpoint, file.getOriginalFilename(), file.getSize());

            ResponseEntity<String> response = multipartRestClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .toEntity(String.class);

            log.debug("Graph API response [{}]: {}", response.getStatusCode(), response.getBody());
            return parseJson(response.getBody());

        } catch (HttpClientErrorException | HttpServerErrorException ex) {
            throw translateHttpException(ex);
        } catch (IOException ex) {
            throw new FacebookApiException("Failed to read uploaded file: " + ex.getMessage(), 400);
        }
    }

    /**
     * Uploads a remote-URL sourced resource (e.g. photo by URL, reel by URL)
     * via a simple JSON or form-data payload.
     *
     * @param endpoint    relative path
     * @param params      form fields including the URL field
     * @return parsed JSON response node
     */
    public JsonNode postFormWithUrl(String endpoint, String accessToken, MultiValueMap<String, String> params) {
        // Delegates to postForm — separated for readability at call sites
        return postForm(endpoint, accessToken, params);
    }

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

    /**
     * Parses a JSON string into a {@link JsonNode}, throwing on failure.
     */
    private JsonNode parseJson(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            throw new FacebookApiException(
                    "Failed to parse Graph API response: " + body, 500);
        }
    }

    /**
     * Converts Spring HTTP exceptions into {@link FacebookApiException},
     * extracting Graph API error codes from the response body when available.
     */
    private FacebookApiException translateHttpException(RestClientResponseException ex){

        String rawBody = ex.getResponseBodyAsString();

        log.error("Graph API HTTP error [{}]: {}", ex.getStatusCode(), rawBody);

        int httpStatus = ex.getStatusCode().value();
        int errorCode = 0;
        int errorSubcode = 0;
        String message = rawBody;

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            JsonNode error = root.path("error");
            if (!error.isMissingNode()) {
                message    = error.path("message").asText(rawBody);
                errorCode  = error.path("code").asInt(0);
                errorSubcode = error.path("error_subcode").asInt(0);
            }
        } catch (Exception ignored) {
            // keep message as raw body
        }

        return new FacebookApiException(message, httpStatus, errorCode, errorSubcode);
    }

    /**
     * Masks the access_token value before logging to avoid leaking secrets.
     */
    private MultiValueMap<String, String> sanitizeForLog(MultiValueMap<String, String> params) {
        MultiValueMap<String, String> safe = new LinkedMultiValueMap<>(params);
        if (safe.containsKey("access_token")) {
            safe.set("access_token", "***REDACTED***");
        }
        return safe;
    }

    // -----------------------------------------------------------------------
    // Inner class — named ByteArrayResource for proper multipart filename
    // -----------------------------------------------------------------------

    /**
     * {@link ByteArrayResource} subclass that carries a filename,
     * which Spring uses as the {@code Content-Disposition: filename} in multipart uploads.
     */
    private static class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename != null ? filename : "upload";
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
