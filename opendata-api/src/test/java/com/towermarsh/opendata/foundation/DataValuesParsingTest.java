/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests shared configuration text conversion.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class DataValuesParsingTest {

    /** Verifies all supported boolean aliases. */
    @Test
    void acceptsBooleanAliases() {
        for (var value : List.of("true", " YES ", "1", "ON")) {
            assertTrue(DataValues.parseBoolean(value));
        }
        for (var value : List.of("false", " NO ", "0", "OFF")) {
            assertFalse(DataValues.parseBoolean(value));
        }
    }

    /** Verifies invalid tokens are not silently converted to false. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidTokens() {
        assertTrue(DataValues.booleanValue("").isEmpty());
        assertTrue(DataValues.booleanValue("unknown").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> DataValues.parseBoolean("unknown"));
        assertThrows(NullPointerException.class, () -> DataValues.parseBoolean(null));
    }

    /** Verifies existing trim semantics, including non-ASCII whitespace. */
    @Test
    void preservesTrimSemantics() {
        assertTrue(DataValues.trimmedNonEmpty(null).isEmpty());
        assertTrue(DataValues.trimmedNonEmpty("  ").isEmpty());
        assertEquals("value", DataValues.trimmedNonEmpty(" value ").orElseThrow());
        assertEquals("\u2003", DataValues.trimmedNonEmpty("\u2003").orElseThrow());
    }

    /** Verifies typed conversions preserve the supplied input. */
    @Test
    void convertsUsingGenericParser() {
        var result = DataValues.parse("42", Integer::parseInt, IllegalArgumentException::new);
        assertEquals(42, result);
        assertEquals(new java.math.BigDecimal("12.30"),
                DataValues.parse("12.30", java.math.BigDecimal::new, IllegalArgumentException::new));
        assertEquals(" text ", DataValues.parse(" text ", value -> value, IllegalArgumentException::new));
    }

    /** Verifies both checked and unchecked conversion failures retain their cause. */
    @Test
    void translatesConversionFailures() {
        var failure = new java.io.IOException("conversion failed");
        var translated = assertThrows(IllegalArgumentException.class,
                () -> DataValues.parse("input", value -> { throw failure; },
                        cause -> new IllegalArgumentException("invalid property", cause)));
        assertEquals("invalid property", translated.getMessage());
        assertSame(failure, translated.getCause());
        var number = assertThrows(IllegalArgumentException.class,
                () -> DataValues.parse("invalid", Integer::parseInt,
                        cause -> new IllegalArgumentException("invalid number", cause)));
        assertTrue(number.getCause() instanceof NumberFormatException);
    }

    /** Verifies conversion failures may also be translated into checked exceptions. */
    @Test
    void preservesCheckedFailureContract() {
        var error = assertThrows(java.io.IOException.class,
                () -> DataValues.parse("invalid", Integer::parseInt,
                        cause -> new java.io.IOException("invalid field", cause)));
        assertEquals("invalid field", error.getMessage());
        assertTrue(error.getCause() instanceof NumberFormatException);
    }
}
