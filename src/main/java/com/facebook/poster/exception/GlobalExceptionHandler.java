package com.facebook.poster.exception;

import com.facebook.poster.dto.response.PostResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

/**
 * Centralized exception handler that converts application exceptions into
 * clean, structured {@link PostResponse} error bodies.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // -----------------------------------------------------------------------
    // Facebook / Graph API errors
    // -----------------------------------------------------------------------

    /**
     * Handles errors returned by the Meta Graph API (4xx or 5xx from Facebook).
     */
    @ExceptionHandler(FacebookApiException.class)
    public ResponseEntity<PostResponse> handleFacebookApiException(FacebookApiException ex) {
        log.error("Facebook API error [httpStatus={}, code={}, subcode={}]: {}",
                ex.getHttpStatus(), ex.getErrorCode(), ex.getErrorSubcode(), ex.getMessage());

        HttpStatus status = ex.getHttpStatus() >= 500
                ? HttpStatus.BAD_GATEWAY
                : HttpStatus.BAD_REQUEST;

        String detail = String.format("Facebook API error (code=%d, subcode=%d): %s",
                ex.getErrorCode(), ex.getErrorSubcode(), ex.getMessage());

        return ResponseEntity.status(status).body(PostResponse.error(detail));
    }

    // -----------------------------------------------------------------------
    // Validation errors
    // -----------------------------------------------------------------------

    /**
     * Handles Spring Validation failures (e.g. @NotBlank, @Size).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<PostResponse> handleValidationException(MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));

        log.warn("Validation failed: {}", errors);
        return ResponseEntity.badRequest().body(PostResponse.error("Validation failed: " + errors));
    }

    // -----------------------------------------------------------------------
    // File size exceeded
    // -----------------------------------------------------------------------

    /**
     * Handles multipart file upload size exceeded (configured in application.yml).
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<PostResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        log.warn("Upload size exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(PostResponse.error("File size exceeds the maximum allowed limit (photos: 50 MB, videos: 500 MB)"));
    }

    // -----------------------------------------------------------------------
    // Generic / unexpected errors
    // -----------------------------------------------------------------------

    /**
     * Catch-all for any unhandled exceptions.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<PostResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(PostResponse.error("An unexpected error occurred: " + ex.getMessage()));
    }
}
