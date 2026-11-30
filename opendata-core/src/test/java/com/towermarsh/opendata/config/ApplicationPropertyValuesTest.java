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

/** Tests typed application-property access. @version 4.3.0
 * @author Terry Curran
 */
class ApplicationPropertyValuesTest {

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

    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidTypedValues() {
        var values = new ApplicationPropertyValues(Map.of("count", "twelve"));
        assertThrows(ConfigurationException.class, () -> values.integer("count", 1));
    }

    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void allowsBlankOptionalDefaultsButRequiresNamedValues() {
        var values = new ApplicationPropertyValues(Map.of());
        assertEquals("", values.text("database.password", ""));
        assertThrows(ConfigurationException.class, () -> values.requiredText("database.url"));
    }
}
