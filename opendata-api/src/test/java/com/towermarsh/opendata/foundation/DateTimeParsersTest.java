/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Verifies shared date/time conversions across providers.
 * @author Terry Curran
 * @version 4.5.1
 */
class DateTimeParsersTest {

    /**
     * Verifies that the implementation accepts iso uk and case insensitive month names.
     */
    @Test
    void acceptsIsoUkAndCaseInsensitiveMonthNames() {
        var expected = LocalDate.of(2023, 1, 1);
        assertEquals(expected, DateTimeParsers.parseDate("2023-01-01"));
        assertEquals(expected, DateTimeParsers.parseDate("01/01/2023"));
        assertEquals(expected, DateTimeParsers.parseDate("01-JAN-2023"));
        assertEquals(expected, DateTimeParsers.parseDate("01-Jan-23"));
        assertEquals(expected, DateTimeParsers.parseDate(" 01-jan-23 "));
        assertEquals(LocalDate.of(2009, 1, 1), DateTimeParsers.parseDate("01-JAN-2009"));
        assertEquals(LocalDate.of(2024, 2, 29), DateTimeParsers.parseDate("29-FEB-2024"));
    }

    /**
     * Verifies that the implementation rejects invalid and unknown dates.
     */
    @Test
    void rejectsInvalidAndUnknownDates() {
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseDate("31-FEB-2024"));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseDate("2023-02-29"));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseDate("12/31/2023"));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseDate(""));
    }

    /**
     * Verifies that the implementation allows explicit provider specific formatters.
     */
    @Test
    void allowsExplicitProviderSpecificFormatters() {
        var usFormat = DateTimeFormatter.ofPattern("MM/dd/uuuu", Locale.US);
        assertEquals(LocalDate.of(2023, 12, 31),
                DateTimeParsers.parseDate("12/31/2023", List.of(usFormat)));
        assertThrows(IllegalArgumentException.class,
                () -> DateTimeParsers.parseDate("01/01/2023", List.of()));
    }

    /**
     * Verifies that the implementation handles instant offset and utc local timestamps.
     */
    @Test
    void handlesInstantOffsetAndUtcLocalTimestamps() {
        var expected = Instant.parse("2025-01-01T00:30:00Z");
        assertEquals(expected, DateTimeParsers.parseInstant("2025-01-01T00:30:00Z"));
        assertEquals(expected, DateTimeParsers.parseInstant("2025-01-01T01:30:00+01:00"));
        assertEquals(expected, DateTimeParsers.parseInstant("2025-01-01 00:30:00"));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseInstant("nonsense"));
    }

    /**
     * Verifies that the implementation formats iso or custom.
     */
    @Test
    void formatsIsoOrCustom() {
        var date = LocalDate.of(2023, 1, 1);
        assertEquals("2023-01-01", DateTimeParsers.formatDate(date));
        assertEquals("01/01/2023", DateTimeParsers.formatDate(date,
                DateTimeFormatter.ofPattern("dd/MM/uuuu")));
    }

    /** Verifies generic queries, formatter priority and fallback. */
    @Test
    void parsesGenericTemporalValues() {
        var formats = List.of(DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ISO_LOCAL_TIME);
        assertEquals(java.time.LocalTime.of(12, 30),
                DateTimeParsers.parse(" 12:30 ", java.time.LocalTime::from, formats));
        assertEquals(java.time.OffsetDateTime.parse("2025-01-01T12:30:00+02:00"),
                DateTimeParsers.parse("2025-01-01T12:30:00+02:00",
                        java.time.OffsetDateTime::from, List.of(DateTimeFormatter.ISO_OFFSET_DATE_TIME)));
        assertEquals(LocalDate.of(2025, 2, 1), DateTimeParsers.parse("01/02/2025",
                LocalDate::from, List.of(DateTimeFormatter.ofPattern("dd/MM/uuuu"),
                        DateTimeFormatter.ofPattern("MM/dd/uuuu"))));
    }

    /** Verifies generic failure contracts. */
    @Test
    void rejectsInvalidGenericInputs() {
        var formats = List.of(DateTimeFormatter.ISO_LOCAL_DATE);
        assertThrows(DateTimeParseException.class,
                () -> DateTimeParsers.parse("2025-02-29", LocalDate::from, formats));
        assertThrows(NullPointerException.class,
                () -> DateTimeParsers.parse(null, LocalDate::from, formats));
        assertThrows(NullPointerException.class,
                () -> DateTimeParsers.parse("2025-01-01", null, formats));
        assertThrows(IllegalArgumentException.class,
                () -> DateTimeParsers.parse("2025-01-01", LocalDate::from, List.of()));
    }
    /** Verifies strict ISO entry points do not broaden configuration acceptance. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void preservesStrictIsoPolicies() {
        assertEquals(LocalDate.of(2026, 12, 20), DateTimeParsers.parseIsoDate("2026-12-20"));
        assertEquals(java.time.LocalTime.of(10, 46), DateTimeParsers.parseIsoTime("10:46"));
        assertEquals(java.time.LocalDateTime.of(2026, 12, 20, 10, 46),
                DateTimeParsers.parseIsoDateTime("2026-12-20T10:46"));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseIsoDate("20/12/2026"));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseIsoDate(" 2026-12-20 "));
        assertThrows(DateTimeParseException.class, () -> DateTimeParsers.parseIsoInstant("2026-12-20T10:46:00"));
    }

    /** Verifies existing log, GUI and external timestamp representations. */
    @Test
    void formatsExistingTimestampPolicies() {
        var instant = Instant.parse("2026-07-01T09:08:07.123Z");
        var london = java.time.ZoneId.of("Europe/London");
        assertEquals("2026-07-01 10:08", DateTimeParsers.formatLogTimestamp(instant, london));
        assertEquals("01 Jul 2026 10:08", DateTimeParsers.formatLastRun(instant.atZone(london)));
        assertEquals("20260701100807", DateTimeParsers.formatStartupTimestamp(instant.atZone(london).toLocalDateTime()));
        assertEquals(instant.toString(), DateTimeParsers.formatInstant(instant));
        assertEquals(instant, DateTimeParsers.parseIsoInstant(DateTimeParsers.formatInstant(instant)));
        assertEquals(Instant.parse("2026-07-01T09:08:07Z"),
                DateTimeParsers.parseHttpDate("Wed, 1 Jul 2026 09:08:07 GMT").toInstant());
    }
}
