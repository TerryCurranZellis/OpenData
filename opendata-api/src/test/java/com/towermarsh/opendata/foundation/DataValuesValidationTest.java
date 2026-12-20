/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Tests reusable validation rules.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
class DataValuesValidationTest {

    /**
     * Verifies that the implementation trims text and checks length.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void trimsTextAndChecksLength() {
        assertEquals("OpenData", DataValues.requireText(" OpenData ", "name", 20));
        assertThrows(
                IllegalArgumentException.class,
                () -> DataValues.requireText("too long", "name", 3));
    }

    /**
     * Verifies that the implementation validates ranges durations and date order.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesRangesDurationsAndDateOrder() {
        assertEquals(500, DataValues.requireRange(500, 1, 10_000, "batchSize"));
        assertEquals(
                Duration.ofSeconds(30),
                DataValues.requirePositive(Duration.ofSeconds(30), "timeout"));
        assertThrows(
                IllegalArgumentException.class,
                () -> DataValues.requireDateOrder(
                        LocalDate.of(2026, 8, 5),
                        LocalDate.of(2026, 8, 4),
                        "range"));
    }

    /**
     * Verifies that the implementation validates and qualifies sql identifiers.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesAndQualifiesSqlIdentifiers() {
        assertEquals("[openmeteo].[DailyWeather]",
                SqlNames.qualify("openmeteo", "DailyWeather"));
        assertThrows(
                IllegalArgumentException.class,
                () -> SqlNames.requireSafe("core;drop table", "schema"));
    }

    /** Verifies generic validation preserves values and reports duplicate keys. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesTypedValuesAndUniqueKeys() throws java.io.IOException {
        assertEquals(42, DataValues.requireValue(42, "value"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireValue(null, "value"));
        var seen = new java.util.HashSet<String>();
        DataValues.requireUnique(seen, "key", java.io.IOException::new);
        assertThrows(java.io.IOException.class,
                () -> DataValues.requireUnique(seen, "key", java.io.IOException::new));
    }

    /** Verifies that Unicode blankness, legacy trim and null errors remain distinct. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void preservesDistinctTextValidationContracts() {
        assertEquals("value", DataValues.requireTrimmedNonBlank(" value ", "invalid"));
        assertEquals("value", DataValues.requireTrimmedNonEmpty(" value ", "field", "invalid"));
        assertEquals("invalid", assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireTrimmedNonBlank(null, "invalid")).getMessage());
        assertEquals("field", assertThrows(NullPointerException.class,
                () -> DataValues.requireTrimmedNonEmpty(null, "field", "invalid")).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireTrimmedNonBlank("\u2003", "invalid"));
        assertEquals("\u2003", DataValues.requireTrimmedNonEmpty("\u2003", "field", "invalid"));
        assertEquals("", DataValues.requireTrimmedNonBlank("\u0000", "invalid"));
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireTrimmedNonEmpty("\u0000", "field", "invalid"));
    }

    /** Verifies hexadecimal digest normalisation and the supplied validation diagnostic. */
    @Test
    void normalisesSha256AndRetainsCallerDiagnostics() {
        assertEquals("ab".repeat(32), DataValues.requireSha256("AB".repeat(32), "invalid"));
        assertEquals("invalid", assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireSha256("g".repeat(64), "invalid")).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireSha256("a".repeat(63), "invalid"));
    }

    /** Checks shared SQL grammar and the distinct setup policy. */
    @Test
    void preservesSqlIdentifierPolicies() {
        assertEquals("[_table]", SqlNames.quote("_table", "table"));
        assertEquals("A".repeat(128), SqlNames.requireSafe("A".repeat(128), "table"));
        assertEquals(true, SqlNames.isSafeIdentifier("_table", true));
        assertEquals(false, SqlNames.isSafeIdentifier("_table", false));
        assertEquals(false, SqlNames.isSafeIdentifier("A".repeat(129), true));
        assertEquals(false, SqlNames.isSafeIdentifier("a;b", true));
        assertEquals(false, SqlNames.isSafeIdentifier("", false));
    }
    /** Verifies non-blank validation does not alter password whitespace or default handling. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void preservesUnnormalisedText() {
        assertEquals(" secret ", DataValues.requireNonBlank(" secret ", "required"));
        assertEquals("required", assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireNonBlank(null, "required")).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requireNonBlank("\u2003", "required"));
        assertEquals(java.util.Optional.of(" value "), DataValues.nonBlankText(" value "));
        assertEquals(java.util.Optional.empty(), DataValues.nonBlankText("\u2003"));
        assertEquals(java.util.Optional.empty(), DataValues.nonBlankText(null));
        assertEquals(java.util.Optional.of("\u0000"), DataValues.nonBlankText("\u0000"));
    }
}
