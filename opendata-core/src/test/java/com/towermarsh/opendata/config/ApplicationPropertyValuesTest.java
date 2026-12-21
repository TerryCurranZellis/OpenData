/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests typed application-property access. @version 4.5.1
 *
 * @author Terry Curran
 */
class ApplicationPropertyValuesTest {

    /**
     * Verifies that the implementation parses types case insensitively.
     */
    @Test
    void parsesTypesCaseInsensitively() {
        var values = new ApplicationPropertyValues(Map.of(
                "COUNT", " 12 ",
                "enabled", "yes",
                "timeout", "PT45S"));
        assertEquals(12, values.integer("count", 1));
        assertTrue(values.bool("ENABLED", false));
        assertEquals(Duration.ofSeconds(45), values.duration("timeout", Duration.ZERO));
        assertFalse(values.bool("missing", false));
    }

    /**
     * Verifies that the implementation parses custom typed value with generic
     * mapper.
     */
    @Test
    void parsesCustomTypedValueWithGenericMapper() {
        var values = new ApplicationPropertyValues(Map.of("workers", " 8 "));
        assertEquals(8L, values.parse("workers", 1L, Long::parseLong, "a long integer"));
        assertEquals(3L, values.parse("missing", 3L, Long::parseLong, "a long integer"));
    }

    /**
     * Verifies that the implementation excludes raw property values from error
     * messages.
     */
    @Test
    void excludesRawPropertyValuesFromErrorMessages() {
        var values = new ApplicationPropertyValues(Map.of("secret", "supersecret-value"));
        var error = assertThrows(ConfigurationException.class,
                () -> values.parse("secret", 1, Integer::parseInt, "an integer"));
        assertFalse(error.getMessage().contains("supersecret-value"));
    }

    /**
     * Verifies that the implementation rejects invalid typed values.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidTypedValues() {
        var values = new ApplicationPropertyValues(Map.of("count", "twelve"));
        assertThrows(ConfigurationException.class, () -> values.integer("count", 1));
    }

    /**
     * Verifies that the implementation allows blank optional defaults but
     * requires named values.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void allowsBlankOptionalDefaultsButRequiresNamedValues() {
        var values = new ApplicationPropertyValues(Map.of());
        assertEquals("", values.text("database.password", ""));
        assertThrows(ConfigurationException.class, () -> values.requiredText("database.url"));
    }

    /**
     * Preserves the application-specific Unicode blank and trim policies.
     */
    @Test
    void preservesBlankAndDefaultSemantics() {
        var values = new ApplicationPropertyValues(Map.of("blank", "\u2003", "nul", "\u0000"));
        assertFalse(values.contains("blank"));
        assertEquals("fallback", values.text("blank", " fallback "));
        assertEquals(9, values.integer("blank", 9));
        assertTrue(values.contains("nul"));
        assertEquals("", values.text("nul", "fallback"));
        assertThrows(ConfigurationException.class, () -> values.integer("nul", 9));
    }
}
