/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Verifies configuration validation retains existing caller contracts.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ConfigurationValidationTest {

    /**
     * Verifies shared text validation retains exception messages and causes.
     */
    @Test
    void preservesConfigurationErrors() {
        var bootstrap = assertThrows(ConfigurationException.class,
                () -> new ApplicationBootstrapProperties(" ", "url", "user", "", false));
        assertEquals("applicationVersion must not be blank.", bootstrap.getMessage());
        assertInstanceOf(IllegalArgumentException.class, bootstrap.getCause());
        var pool = assertThrows(ConfigurationException.class,
                () -> new DatabasePoolConfiguration(null, "url", "user", "", "pool",
                        8, 8, 1, Duration.ofSeconds(30), "SELECT 1"));
        assertEquals("driverClass must not be blank.", pool.getMessage());
        assertInstanceOf(IllegalArgumentException.class, pool.getCause());
    }

    /**
     * Verifies application blank properties default while malformed ones fail.
     */
    @Test
    void preservesApplicationPropertyDefaults() {
        var values = new ApplicationPropertyValues(Map.of("blank", " ", "invalid", "unknown"));
        assertEquals(true, values.bool("blank", true));
        var error = assertThrows(ConfigurationException.class, () -> values.bool("invalid", false));
        assertEquals("Application property must be a boolean: invalid", error.getMessage());
        assertEquals("Unsupported boolean value", error.getCause().getMessage());
    }
}
