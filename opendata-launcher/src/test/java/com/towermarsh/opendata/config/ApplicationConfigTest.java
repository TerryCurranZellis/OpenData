/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.towermarsh.opendata.core.config.model.BootstrapConfig;

/**
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.4.0
 */
class ApplicationConfigTest {

    /**
     * Verifies that the implementation exposes selected plugin identifier.
     */
    @Test
    void exposesSelectedPluginIdentifier() {
        var plugin =
                new PropertiesPluginDefinitionLoader().load("ofgem", Map.of());

        var config = new ApplicationConfig(
                new BootstrapConfig(
                        "OpenData",
                        "test",
                        Path.of("work"),
                        Path.of("archive"),
                        Path.of("failed"),
                        Map.of()),
                plugin,
                Map.of(),
                true,
                false);

        assertEquals("ofgem", config.pluginId());
    }
}
