package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.parsing.DataRow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for NesoCsv behaviour.
 *
 * @author Terry Curran
 * @version 4.5.1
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
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void fieldsAndNumbers() {
        var row = new DataRow(1, List.of("ND", "TSD"), Map.of("ND", "1,000.5", "TSD", ""));
        assertEquals(1000.5, NesoCsv.number(row, "ND"));
        assertNull(NesoCsv.number(row, "TSD"));
        assertThrows(IllegalArgumentException.class, () -> row.field("MISSING"));
    }

    /** Verifies nullable measures and header alias precedence. */
    @Test
    void preservesNullableMeasuresAndAliasOrder() {
        var row = new DataRow(1, List.of("first", "second", "empty", "missingToken"),
                Map.of("first", " 12 ", "second", "34", "empty", "", "missingToken", "NULL"));
        assertEquals("12", row.field("first", "second"));
        assertEquals("34", row.field("unknown", "second"));
        assertNull(NesoCsv.number(row, "empty"));
        assertNull(NesoCsv.number(row, "missingToken"));
    }
}
