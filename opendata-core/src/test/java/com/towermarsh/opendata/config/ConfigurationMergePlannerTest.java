/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Tests pure application configuration merging.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ConfigurationMergePlannerTest {

    /**
     * Existing values, including empty values, always win over defaults.
     */
    @Test
    void preservesInstalledApplicationValues() {
        var installed = Map.of("logging.file-count", "20", "logging.directory", "",
                "database.password", "{enc}example", "local.setting", "custom");
        var defaults = new ConfigurationCatalogue().applicationDefaults();
        var proposed = ConfigurationMergePlanner.application(installed, defaults);
        assertEquals("20", proposed.get("logging.file-count"));
        assertEquals("", proposed.get("logging.directory"));
        assertEquals("{enc}example", proposed.get("database.password"));
        assertEquals("custom", proposed.get("local.setting"));
        assertEquals(defaults.get("database.pool.max-total"), proposed.get("database.pool.max-total"));
        assertEquals(proposed, ConfigurationMergePlanner.application(proposed, defaults));
        assertFalse(defaults.containsKey("database.password"));
    }
}
