package com.facebook.poster.util;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Utility for converting ISO 8601 scheduling strings to Unix epoch seconds
 * required by the Meta Graph API {@code scheduled_publish_time} field.
 */
@UtilityClass
@Slf4j
public class ScheduleUtil {

    /**
     * Parses an optional ISO 8601 datetime string and returns the corresponding
     * Unix timestamp in seconds, or {@link Optional#empty()} if the input is blank/null.
     *
     * <p>The Graph API requires:
     * <ul>
     *   <li>The scheduled time must be at least 10 minutes in the future.</li>
     *   <li>The scheduled time must be at most 6 months in the future.</li>
     *   <li>When scheduling, {@code published} must be set to {@code false}.</li>
     * </ul>
     * </p>
     *
     * @param isoDatetime ISO 8601 string, e.g. "2026-04-01T10:00:00Z"
     * @return Optional Unix timestamp in seconds
     * @throws IllegalArgumentException if the string is present but cannot be parsed
     */
    public Optional<Long> toUnixSeconds(String isoDatetime) {
        if (isoDatetime == null || isoDatetime.isBlank()) {
            return Optional.empty();
        }

        try {
            // OffsetDateTime handles both "Z" (UTC) and "+HH:MM" zone offsets
            OffsetDateTime odt = OffsetDateTime.parse(isoDatetime, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            Instant instant = odt.toInstant();
            long epochSecond = instant.getEpochSecond();

            // Warn but allow — let Facebook validate the business rules server-side
            if (instant.isBefore(Instant.now().plusSeconds(600))) {
                log.warn("scheduledPublishTime '{}' is less than 10 minutes in the future; "
                        + "Facebook may reject this request.", isoDatetime);
            }

            log.debug("Parsed scheduledPublishTime '{}' → Unix epoch={}", isoDatetime, epochSecond);
            return Optional.of(epochSecond);

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid scheduledPublishTime format '" + isoDatetime + "'. "
                    + "Expected ISO 8601 with timezone offset, e.g. '2026-04-01T10:00:00Z'", e);
        }
    }
}
