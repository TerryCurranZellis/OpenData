package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.parsing.DataRow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for NesoCsv behaviour.
 *
 * @author Terry Curran
 * @version 4.6.0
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
        assertEquals(new BigDecimal("1000.5"), NesoCsv.number(row, "ND"));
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

    /**
     * Checks exact decimal parsing, valid grouping and malformed tokens.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void preservesExactValuesAndRejectsMalformedNumbers() {
        assertEquals(new BigDecimal("999999999999999.999"), number("999999999999999.999"));
        assertEquals(new BigDecimal("-1234.5600"), number("-1,234.5600"));
        assertEquals(new BigDecimal("1E+3"), number("1E+3"));
        assertEquals(new BigDecimal("0"), number("0"));
        assertNull(number(" null "));
        for (var token : List.of("NaN", "Infinity", "-Infinity", "1,23", "1.2,3", "1,,000", "0x1.0p0", "1d")) {
            assertThrows(IllegalArgumentException.class, () -> number(token));
        }
    }

    /**
     * Parses one source token through the real row contract.
     *
     * @param token candidate source text
     * @return exact decimal or null
     */
    private static BigDecimal number(String token) {
        return NesoCsv.number(new DataRow(1, List.of("ND"), Map.of("ND", token)), "ND");
    }
}
