package com.facebook.poster.exception;

import lombok.Getter;

/**
 * Thrown when the Meta Graph API returns an error response.
 *
 * <p>Carries the original HTTP status, Graph API error code, and human-readable message
 * so that the global exception handler can surface them cleanly to the caller.</p>
 */
@Getter
public class FacebookApiException extends RuntimeException {

    /** HTTP status code returned by the Graph API. */
    private final int httpStatus;

    /** Meta Graph API error code (from the {@code error.code} field). */
    private final int errorCode;

    /** Meta Graph API error subcode (from the {@code error.error_subcode} field, may be 0). */
    private final int errorSubcode;

    /**
     * Constructs a FacebookApiException.
     *
     * @param message      human-readable error message from Graph API
     * @param httpStatus   HTTP status code of the response
     * @param errorCode    Graph API {@code error.code}
     * @param errorSubcode Graph API {@code error.error_subcode} (0 if absent)
     */
    public FacebookApiException(String message, int httpStatus, int errorCode, int errorSubcode) {
        super(message);
        this.httpStatus  = httpStatus;
        this.errorCode   = errorCode;
        this.errorSubcode = errorSubcode;
    }

    /**
     * Constructs a FacebookApiException without subcodes (e.g. network/parse errors).
     *
     * @param message    human-readable error
     * @param httpStatus HTTP status code
     */
    public FacebookApiException(String message, int httpStatus) {
        this(message, httpStatus, 0, 0);
    }
}
