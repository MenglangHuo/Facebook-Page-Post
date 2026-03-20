package com.facebook.poster.util;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link ScheduleUtil}.
 */
class ScheduleUtilTest {

    @Test
    void toUnixSeconds_returnsEmpty_whenNull() {
        Optional<Long> result = ScheduleUtil.toUnixSeconds(null);
        assertThat(result).isEmpty();
    }

    @Test
    void toUnixSeconds_returnsEmpty_whenBlank() {
        Optional<Long> result = ScheduleUtil.toUnixSeconds("   ");
        assertThat(result).isEmpty();
    }

    @Test
    void toUnixSeconds_parsesUtcString() {
        // 2026-04-01T10:00:00Z → 1775037600
        Optional<Long> result = ScheduleUtil.toUnixSeconds("2026-04-01T10:00:00Z");
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(Instant.parse("2026-04-01T10:00:00Z").getEpochSecond());
    }

    @Test
    void toUnixSeconds_parsesOffsetString() {
        Optional<Long> result = ScheduleUtil.toUnixSeconds("2026-04-01T12:00:00+02:00");
        assertThat(result).isPresent();
        // +02:00 offset → same instant as 10:00:00Z
        assertThat(result.get()).isEqualTo(Instant.parse("2026-04-01T10:00:00Z").getEpochSecond());
    }

    @Test
    void toUnixSeconds_throwsOnInvalidFormat() {
        assertThatThrownBy(() -> ScheduleUtil.toUnixSeconds("not-a-date"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid scheduledPublishTime format");
    }

    @Test
    void toUnixSeconds_throwsOnDateWithoutTimezone() {
        // ISO date without timezone offset should fail
        assertThatThrownBy(() -> ScheduleUtil.toUnixSeconds("2026-04-01T10:00:00"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
