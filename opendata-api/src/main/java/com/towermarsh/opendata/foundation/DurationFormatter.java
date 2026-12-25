/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.math.BigInteger;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

/**
 * Formats elapsed application and plugin durations consistently.
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.6.0
 */
public final class DurationFormatter {

    /**
     * Creates a duration formatter instance.
     */
    private DurationFormatter() {
        // Utility class.
    }

    /**
     * Formats a non-negative duration as total-hours {@code HH:mm:ss}.
     *
     * @param duration elapsed duration
     * @return formatted duration
     * @throws IllegalArgumentException when the duration is negative
     */
    public static String formatElapsed(Duration duration) {
        var value = Objects.requireNonNull(duration, "duration");
        if (value.isNegative()) {
            throw new IllegalArgumentException("duration must not be negative");
        }
        return String.format(
                "%02d:%02d:%02d",
                value.toHours(),
                value.toMinutesPart(),
                value.toSecondsPart());
    }

    /**
     * Formats a non-negative elapsed duration using a predefined format.
     * Unlike the legacy elapsed method, these formats use fixed UK
     * presentation conventions independently of the JVM default locale.
     * ISO-8601 preserves nanoseconds; other formats truncate to their
     * smallest displayed unit. Total milliseconds can exceed a long.
     *
     * @param duration elapsed duration
     * @param format requested presentation
     * @return formatted duration
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if the duration is negative
     * @since 4.6.0
     */
    public static String format(Duration duration, DurationFormat format) {
        var value = Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(format, "format");
        if (value.isNegative()) {
            throw new IllegalArgumentException("duration must not be negative");
        }
        return switch (format) {
            case ISO_8601 -> value.toString();
            case HH_MM_SS -> String.format(Locale.UK, "%02d:%02d:%02d",
                    value.toHours(), value.toMinutesPart(), value.toSecondsPart());
            case HH_MM_SS_SSS -> String.format(Locale.UK, "%02d:%02d:%02d.%03d",
                    value.toHours(), value.toMinutesPart(), value.toSecondsPart(), value.toMillisPart());
            case DD_HH_MM_SS -> String.format(Locale.UK, "%02d:%02d:%02d:%02d",
                    value.toDays(), value.toHoursPart(), value.toMinutesPart(), value.toSecondsPart());
            case COMPACT, SHORT, LONG -> formatWords(value, format);
            case TOTAL_SECONDS -> Long.toString(value.getSeconds());
            case TOTAL_MILLISECONDS -> BigInteger.valueOf(value.getSeconds())
                    .multiply(BigInteger.valueOf(1_000))
                    .add(BigInteger.valueOf(value.toMillisPart())).toString();
        };
    }

    /**
     * Formats non-zero day, hour, minute and second components in English.
     * Zero or sub-second durations are displayed as zero seconds.
     *
     * @param value non-negative elapsed duration
     * @param format compact, abbreviated or full unit names
     * @return formatted duration
     */
    private static String formatWords(Duration value, DurationFormat format) {
        var result = new StringBuilder();
        appendUnit(result, value.toDays(), "d", "day", "day", format);
        appendUnit(result, value.toHoursPart(), "h", "hr", "hour", format);
        appendUnit(result, value.toMinutesPart(), "m", "min", "minute", format);
        appendUnit(result, value.toSecondsPart(), "s", "sec", "second", format);
        if (result.isEmpty()) {
            return switch (format) {
                case COMPACT -> "0s";
                case SHORT -> "0 secs";
                case LONG -> "0 seconds";
                default -> throw new IllegalArgumentException("Unsupported word format: " + format);
            };
        }
        return result.toString();
    }

    /**
     * Appends a non-zero component with the selected separator and unit name.
     *
     * @param result destination buffer
     * @param amount component value
     * @param compact compact unit suffix
     * @param abbreviated abbreviated singular unit
     * @param full full singular unit
     * @param format compact, abbreviated or full unit names
     */
    private static void appendUnit(StringBuilder result, long amount, String compact,
            String abbreviated, String full, DurationFormat format) {
        if (amount == 0) {
            return;
        }
        if (!result.isEmpty()) {
            result.append(format == DurationFormat.COMPACT ? " " : ", ");
        }
        result.append(amount);
        if (format == DurationFormat.COMPACT) {
            result.append(compact);
        } else {
            result.append(' ').append(format == DurationFormat.SHORT ? abbreviated : full);
            if (amount != 1) {
                result.append('s');
            }
        }
    }
}
