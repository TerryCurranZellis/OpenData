/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests shared configuration text conversion.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class PropertyParsersTest {

    /** Verifies all supported boolean aliases. */
    @Test
    void acceptsBooleanAliases() {
        for (var value : List.of("true", " YES ", "1", "ON")) {
            assertTrue(PropertyParsers.parseBoolean(value));
        }
        for (var value : List.of("false", " NO ", "0", "OFF")) {
            assertFalse(PropertyParsers.parseBoolean(value));
        }
    }

    /** Verifies invalid tokens are not silently converted to false. */
    @Test
    void rejectsInvalidTokens() {
        assertTrue(PropertyParsers.booleanValue("").isEmpty());
        assertTrue(PropertyParsers.booleanValue("unknown").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> PropertyParsers.parseBoolean("unknown"));
        assertThrows(NullPointerException.class, () -> PropertyParsers.parseBoolean(null));
    }

    /** Verifies existing trim semantics, including non-ASCII whitespace. */
    @Test
    void preservesTrimSemantics() {
        assertTrue(PropertyParsers.trimmedNonEmpty(null).isEmpty());
        assertTrue(PropertyParsers.trimmedNonEmpty("  ").isEmpty());
        assertEquals("value", PropertyParsers.trimmedNonEmpty(" value ").orElseThrow());
        assertEquals("\u2003", PropertyParsers.trimmedNonEmpty("\u2003").orElseThrow());
    }
}
