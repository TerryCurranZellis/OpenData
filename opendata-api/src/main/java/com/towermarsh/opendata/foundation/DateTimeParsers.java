/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalQuery;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Shared date, time and timestamp parsing and formatting for OpenData.
 *
 * <p>
 * Built-in local-date formats are ISO ({@code 2023-01-01}), UK numeric
 * ({@code 01/01/2023}), English abbreviated month with four-digit year
 * ({@code 01-JAN-2009}), and English abbreviated month with two-digit year
 * ({@code 01-Jan-23}). Two-digit years are interpreted as 2000-2099. Numeric
 * month/day order is deliberately UK-first; ambiguous US dates must be parsed
 * using an explicitly supplied formatter.</p>
 *
 * <p>
 * All formatters are immutable and safe to reuse across plugin threads. Invalid
 * dates are rejected rather than silently corrected.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class DateTimeParsers {

    /** Strict local-date parsers in configured resolution order. */
    private static final List<DateTimeFormatter> DEFAULT_DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT),
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("dd-MMM-uuuu")
                    .toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT),
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("dd-MMM-uu")
                    .toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT)
    );

    /** Minute-resolution timestamp format for log output. */
    private static final DateTimeFormatter LOG_TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    /** Compact second-resolution timestamp for startup identifiers. */
    private static final DateTimeFormatter STARTUP_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    /** UK presentation format for the last execution timestamp. */
    private static final DateTimeFormatter LAST_RUN_TIMESTAMP
            = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.UK);

    /**
     * Creates a date time parsers instance.
     */
    private DateTimeParsers() {
        // Utility class.
    }

    /**
     * Parses a local date using the common supported formats, in order.
     *
     * @param text date text; surrounding whitespace is ignored
     * @return parsed date
     * @throws DateTimeParseException when no supported format matches
     */
    public static LocalDate parseDate(String text) {
        return parseDate(text, DEFAULT_DATE_FORMATTERS);
    }

    /**
     * Parses a local date using caller-supplied formatters, in order. Use this
     * when a provider has its own format or ambiguous numeric order.
     *
     * @param text date text; surrounding whitespace is ignored
     * @param formatters non-empty list of accepted formatters
     * @return parsed date
     * @throws DateTimeParseException when no formatter accepts the date
     * @throws IllegalArgumentException when the formatter list is empty
     */
    public static LocalDate parseDate(
            String text, List<DateTimeFormatter> formatters) {
        return parse(text, LocalDate::from, formatters, "Unsupported or invalid date: ");
    }

    /**
     * Parses text with the first formatter that satisfies the temporal query.
     *
     * @param <T> result type
     * @param text temporal text; surrounding whitespace is ignored
     * @param query temporal result query
     * @param formatters non-empty ordered list of formatters
     * @return first successfully parsed result
     * @throws DateTimeParseException when no formatter succeeds
     * @throws IllegalArgumentException when the formatter list is empty
     * @throws NullPointerException when a required argument or attempted
     * formatter is null
     * @since 4.5.0
     */
    public static <T> T parse(String text, TemporalQuery<T> query,
            List<DateTimeFormatter> formatters) {
        return parse(text, query, formatters, "Unsupported or invalid temporal value: ");
    }

    /**
     * Tries the accepted formats in order, retaining the last parse failure.
     *
     * @param <T> result type
     * @param text temporal text
     * @param query temporal result query
     * @param formatters ordered accepted formats
     * @param errorPrefix diagnostic prefix
     * @return parsed value
     */
    private static <T> T parse(String text, TemporalQuery<T> query,
            List<DateTimeFormatter> formatters, String errorPrefix) {
        var value = Objects.requireNonNull(text, "text").trim();
        Objects.requireNonNull(formatters, "formatters");
        Objects.requireNonNull(query, "query");
        if (formatters.isEmpty()) {
            throw new IllegalArgumentException("formatters must not be empty");
        }
        DateTimeParseException lastFailure = null;
        for (var formatter : formatters) {
            try {
                return Objects.requireNonNull(formatter, "formatter").parse(value, query);
            } catch (DateTimeParseException exception) {
                lastFailure = exception;
            }
        }
        throw new DateTimeParseException(errorPrefix + value, value, 0, lastFailure);
    }

    /**
     * Parses an ISO instant, offset date/time, or ISO local date/time. Local
     * date/times with no offset are interpreted in UTC, matching the existing
     * electricity-plugin behaviour. A space may replace the T.
     *
     * @param text timestamp text
     * @return UTC instant
     * @throws DateTimeParseException when the value is not supported
     */
    public static Instant parseInstant(String text) {
        var value = Objects.requireNonNull(text, "text").trim();
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException exception) {
            // Try an ISO offset timestamp.
        }
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (DateTimeParseException exception) {
            // Try a local timestamp, interpreted as UTC.
        }
        try {
            return LocalDateTime.parse(value.replace(' ', 'T'))
                    .toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException exception) {
            throw new DateTimeParseException(
                    "Unsupported or invalid timestamp: " + value,
                    value, 0, exception);
        }
    }

    /**
     * Formats a date in ISO-8601 ({@code uuuu-MM-dd}).
     *
     * @param date date to format
     * @return ISO date text
     */
    public static String formatDate(LocalDate date) {
        return formatDate(date, DateTimeFormatter.ISO_LOCAL_DATE);
    }

    /**
     * Formats a date with a caller-supplied formatter.
     *
     * @param date date to format
     * @param formatter formatter to use
     * @return formatted date
     */
    public static String formatDate(
            LocalDate date, DateTimeFormatter formatter) {
        return format(Objects.requireNonNull(date, "date"), formatter);
    }

    /**
     * Parses an ISO local date only, without trimming or accepting alternate
     * formats.
     *
     * @param text ISO date text
     * @return parsed date
     */
    public static LocalDate parseIsoDate(String text) {
        return LocalDate.parse(text);
    }

    /**
     * Parses an ISO local time only, without trimming.
     *
     * @param text ISO time text
     * @return parsed time
     */
    public static LocalTime parseIsoTime(String text) {
        return LocalTime.parse(text);
    }

    /**
     * Parses an ISO local date-time only, without trimming or assigning a zone.
     *
     * @param text ISO date-time text
     * @return parsed date-time
     */
    public static LocalDateTime parseIsoDateTime(String text) {
        return LocalDateTime.parse(text);
    }

    /**
     * Parses an ISO instant without the flexible local-timestamp fallback.
     *
     * @param text ISO instant text
     * @return parsed instant
     */
    public static Instant parseIsoInstant(String text) {
        return Instant.parse(text);
    }

    /**
     * Parses a year-month using the caller's exact formatter and whitespace
     * policy.
     *
     * @param text month text
     * @param formatter accepted formatter
     * @return parsed year-month
     */
    public static YearMonth parseYearMonth(String text, DateTimeFormatter formatter) {
        return YearMonth.parse(text, formatter);
    }

    /**
     * Parses an HTTP date using the RFC 1123 format.
     *
     * @param text HTTP date text
     * @return parsed zoned timestamp
     */
    public static ZonedDateTime parseHttpDate(String text) {
        return ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME);
    }

    /**
     * Formats any supported temporal value using the caller's formatter.
     *
     * @param value temporal value
     * @param formatter output format
     * @return formatted text
     */
    public static String format(TemporalAccessor value, DateTimeFormatter formatter) {
        return Objects.requireNonNull(formatter, "formatter").format(Objects.requireNonNull(value, "value"));
    }

    /**
     * Formats an instant using the existing ISO UTC representation.
     *
     * @param instant instant to format
     * @return ISO instant text
     */
    public static String formatInstant(Instant instant) {
        return format(instant, DateTimeFormatter.ISO_INSTANT);
    }

    /**
     * Formats a log timestamp in the supplied display zone.
     *
     * @param instant event timestamp
     * @param zone display zone
     * @return timestamp in yyyy-MM-dd HH:mm form
     */
    public static String formatLogTimestamp(Instant instant, ZoneId zone) {
        return format(instant, LOG_TIMESTAMP.withZone(Objects.requireNonNull(zone, "zone")));
    }

    /**
     * Formats a local startup timestamp for a log filename.
     *
     * @param timestamp local startup time
     * @return timestamp in yyyyMMddHHmmss form
     */
    public static String formatStartupTimestamp(LocalDateTime timestamp) {
        return format(timestamp, STARTUP_TIMESTAMP);
    }

    /**
     * Formats the GUI's last-run timestamp in its existing UK display format.
     *
     * @param timestamp zoned display timestamp
     * @return timestamp in dd MMM yyyy HH:mm form
     */
    public static String formatLastRun(ZonedDateTime timestamp) {
        return format(timestamp, LAST_RUN_TIMESTAMP);
    }
}
