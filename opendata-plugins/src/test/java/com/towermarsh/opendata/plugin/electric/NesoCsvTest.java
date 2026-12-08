package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.plugin.electric.NesoCsv;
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
 * @version 4.5.0
 */
class NesoCsvTest {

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

    /** Verifies nullable measures and header alias precedence. */
    @Test
    void preservesNullableMeasuresAndAliasOrder() throws Exception {
        try (var parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get()
                .parse(new StringReader("first,second,empty,missingToken\n 12 ,34,,NULL\n"))) {
            var row = parser.iterator().next();
            assertEquals("12", NesoCsv.field(row, "first", "second"));
            assertEquals("34", NesoCsv.field(row, "unknown", "second"));
            assertNull(NesoCsv.number(row, "empty"));
            assertNull(NesoCsv.number(row, "missingToken"));
        }
    }
}
