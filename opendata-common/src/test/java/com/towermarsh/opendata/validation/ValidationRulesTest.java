/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.validation;

import com.towermarsh.opendata.foundation.ValidationRules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Tests reusable validation rules.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
class ValidationRulesTest {

    /**
     * Verifies that the implementation trims text and checks length.
     */
    @Test
    void trimsTextAndChecksLength() {
        assertEquals("OpenData", ValidationRules.requireText(" OpenData ", "name", 20));
        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationRules.requireText("too long", "name", 3));
    }

    /**
     * Verifies that the implementation validates ranges durations and date order.
     */
    @Test
    void validatesRangesDurationsAndDateOrder() {
        assertEquals(500, ValidationRules.requireRange(500, 1, 10_000, "batchSize"));
        assertEquals(
                Duration.ofSeconds(30),
                ValidationRules.requirePositive(Duration.ofSeconds(30), "timeout"));
        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationRules.requireDateOrder(
                        LocalDate.of(2026, 8, 5),
                        LocalDate.of(2026, 8, 4),
                        "range"));
    }

    /**
     * Verifies that the implementation validates and qualifies sql identifiers.
     */
    @Test
    void validatesAndQualifiesSqlIdentifiers() {
        assertEquals("[openmeteo].[DailyWeather]",
                SqlIdentifiers.qualify("openmeteo", "DailyWeather"));
        assertThrows(
                IllegalArgumentException.class,
                () -> SqlIdentifiers.requireSafe("core;drop table", "schema"));
    }

    /** Verifies generic validation preserves values and reports duplicate keys. */
    @Test
    void validatesTypedValuesAndUniqueKeys() throws java.io.IOException {
        assertEquals(42, ValidationRules.requireValue(42, "value"));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.requireValue(null, "value"));
        var seen = new java.util.HashSet<String>();
        ValidationRules.requireUnique(seen, "key", java.io.IOException::new);
        assertThrows(java.io.IOException.class,
                () -> ValidationRules.requireUnique(seen, "key", java.io.IOException::new));
    }
}
