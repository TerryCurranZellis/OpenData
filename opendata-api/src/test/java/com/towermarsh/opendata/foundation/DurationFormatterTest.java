/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Tests shared elapsed-duration formatting.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class DurationFormatterTest {

    /**
     * Verifies that the implementation formats zero and sub hour durations.
     */
    @Test
    void formatsZeroAndSubHourDurations() {
        assertEquals("00:00:00", DurationFormatter.formatElapsed(Duration.ZERO));
        assertEquals("00:02:03", DurationFormatter.formatElapsed(Duration.ofSeconds(123)));
    }

    /**
     * Verifies that the implementation preserves total hours beyond one day.
     */
    @Test
    void preservesTotalHoursBeyondOneDay() {
        assertEquals("49:02:03",
                DurationFormatter.formatElapsed(Duration.ofHours(49).plusMinutes(2).plusSeconds(3)));
    }

    /**
     * Verifies that the implementation rejects negative durations.
     */
    @Test
    void rejectsNegativeDurations() {
        assertThrows(IllegalArgumentException.class,
                () -> DurationFormatter.formatElapsed(Duration.ofSeconds(-1)));
    }

    /**
     * Verifies all predefined formats against independent expected values.
     */
    @Test
    void formatsAllPredefinedStyles() {
        var value = Duration.ofHours(27).plusMinutes(15).plusSeconds(30);
        assertEquals("PT27H15M30S", DurationFormatter.format(value, DurationFormat.ISO_8601));
        assertEquals("27:15:30", DurationFormatter.format(value, DurationFormat.HH_MM_SS));
        assertEquals("27:15:30.000", DurationFormatter.format(value, DurationFormat.HH_MM_SS_SSS));
        assertEquals("01:03:15:30", DurationFormatter.format(value, DurationFormat.DD_HH_MM_SS));
        assertEquals("1d 3h 15m 30s", DurationFormatter.format(value, DurationFormat.COMPACT));
        assertEquals("1 day, 3 hrs, 15 mins, 30 secs", DurationFormatter.format(value, DurationFormat.SHORT));
        assertEquals("1 day, 3 hours, 15 minutes, 30 seconds", DurationFormatter.format(value, DurationFormat.LONG));
        assertEquals("98130", DurationFormatter.format(value, DurationFormat.TOTAL_SECONDS));
        assertEquals("98130000", DurationFormatter.format(value, DurationFormat.TOTAL_MILLISECONDS));
    }

    /**
     * Checks zero, sub-second values, truncation and ISO-8601 round trips.
     */
    @Test
    void preservesFractionalContracts() {
        var value = Duration.ofNanos(999_999_999);
        assertEquals("PT0.999999999S", DurationFormatter.format(value, DurationFormat.ISO_8601));
        assertEquals(value, Duration.parse(DurationFormatter.format(value, DurationFormat.ISO_8601)));
        assertEquals("00:00:00", DurationFormatter.format(value, DurationFormat.HH_MM_SS));
        assertEquals("00:00:00.999", DurationFormatter.format(value, DurationFormat.HH_MM_SS_SSS));
        assertEquals("00:00:00:00", DurationFormatter.format(value, DurationFormat.DD_HH_MM_SS));
        assertEquals("0s", DurationFormatter.format(value, DurationFormat.COMPACT));
        assertEquals("0 secs", DurationFormatter.format(Duration.ZERO, DurationFormat.SHORT));
        assertEquals("0 seconds", DurationFormatter.format(Duration.ZERO, DurationFormat.LONG));
        assertEquals("0", DurationFormatter.format(value, DurationFormat.TOTAL_SECONDS));
        assertEquals("999", DurationFormatter.format(value, DurationFormat.TOTAL_MILLISECONDS));
        assertEquals("PT0S", DurationFormatter.format(Duration.ZERO, DurationFormat.ISO_8601));
    }

    /**
     * Checks day boundaries, total hours, singular units and omitted zero units.
     */
    @Test
    void handlesDayBoundariesAndPluralisation() {
        var value = Duration.ofDays(1).plusHours(1).plusMinutes(1).plusSeconds(1);
        assertEquals("25:01:01", DurationFormatter.format(value, DurationFormat.HH_MM_SS));
        assertEquals("01:01:01:01", DurationFormatter.format(value, DurationFormat.DD_HH_MM_SS));
        assertEquals("1 day, 1 hr, 1 min, 1 sec", DurationFormatter.format(value, DurationFormat.SHORT));
        assertEquals("1 day, 1 hour, 1 minute, 1 second", DurationFormatter.format(value, DurationFormat.LONG));
        assertEquals("2d", DurationFormatter.format(Duration.ofDays(2), DurationFormat.COMPACT));
        assertEquals("24:00:00", DurationFormatter.format(Duration.ofDays(1), DurationFormat.HH_MM_SS));
        assertEquals("00:23:59:59", DurationFormatter.format(Duration.ofSeconds(86_399), DurationFormat.DD_HH_MM_SS));
    }

    /**
     * Checks that total milliseconds do not overflow even at the largest duration.
     */
    @Test
    void handlesMaximumDuration() {
        var value = Duration.ofSeconds(Long.MAX_VALUE, 999_999_999);
        assertEquals("9223372036854775807", DurationFormatter.format(value, DurationFormat.TOTAL_SECONDS));
        assertEquals("9223372036854775807999", DurationFormatter.format(value, DurationFormat.TOTAL_MILLISECONDS));
        assertEquals(value, Duration.parse(DurationFormatter.format(value, DurationFormat.ISO_8601)));
    }

    /**
     * Checks null and negative input handling for every format.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidInputs() {
        for (var format : DurationFormat.values()) {
            assertThrows(NullPointerException.class, () -> DurationFormatter.format(null, format));
            assertThrows(IllegalArgumentException.class, () -> DurationFormatter.format(Duration.ofNanos(-1), format));
        }
        assertThrows(NullPointerException.class, () -> DurationFormatter.format(Duration.ZERO, null));
        assertThrows(NullPointerException.class, () -> DurationFormatter.formatElapsed(null));
    }

    /**
     * Verifies fixed presentation even when the default formatting locale differs.
     */
    @Test
    void usesFixedPresentationLocale() {
        var previous = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("ar-EG"));
            var value = Duration.ofSeconds(123).plusMillis(456);
            assertEquals("00:02:03.456", DurationFormatter.format(value, DurationFormat.HH_MM_SS_SSS));
            assertEquals("2 mins, 3 secs", DurationFormatter.format(value, DurationFormat.SHORT));
            assertEquals("123456", DurationFormatter.format(value, DurationFormat.TOTAL_MILLISECONDS));
            assertEquals(String.format("%02d:%02d:%02d", 0, 2, 3), DurationFormatter.formatElapsed(value));
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, previous);
        }
    }
}
