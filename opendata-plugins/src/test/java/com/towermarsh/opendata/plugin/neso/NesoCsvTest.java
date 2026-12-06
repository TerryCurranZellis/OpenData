package com.towermarsh.opendata.plugin.neso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.time.LocalDate;
import org.apache.commons.csv.CSVFormat;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for NesoCsv behaviour.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
class NesoCsvTest {

    /**
     * Verifies that the implementation date formats.
     */
//    @Test
//    void dateFormats() {
//        assertEquals(LocalDate.of(2025, 1, 1), NesoCsv.parseDate("01/01/2025"));
//        assertEquals(LocalDate.of(2025, 1, 1), NesoCsv.parseDate("2025-01-01"));
//        assertEquals(LocalDate.of(2009, 1, 1), NesoCsv.parseDate("01-JAN-2009"));
//        assertEquals(LocalDate.of(2023, 1, 1), NesoCsv.parseDate("01-Jan-23"));
//    }

    /**
     * Verifies that the implementation timestamp utc.
     */
//    @Test
//    void timestampUtc() {
//        assertEquals(Instant.parse("2025-01-01T00:30:00Z"), NesoCsv.parseInstant("2025-01-01T00:30:00+00:00"));
//        assertEquals(Instant.parse("2025-01-01T00:30:00Z"), NesoCsv.parseInstant("2025-01-01 00:30:00"));
//    }

    /**
     * Verifies that the implementation year selection.
     */
    @Test
    void yearSelection() {
        assertTrue(NesoCsv.includesYear("Historic Demand Data 2025", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)));
        assertFalse(NesoCsv.includesYear("Historic Demand Data 2024", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)));
    }

    /**
     * Verifies that the implementation fields and numbers.
     *
     * @throws Exception if fields and numbers fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void fieldsAndNumbers() throws Exception {
        try (var parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get()
                .parse(new StringReader("ND,TSD\n\"1,000.5\",\n"))) {
            var record = parser.iterator().next();
            assertEquals(1000.5, NesoCsv.number(record, "ND"));
            assertNull(NesoCsv.number(record, "TSD"));
            assertThrows(IllegalArgumentException.class, () -> NesoCsv.field(record, "MISSING"));
        }
    }
}
