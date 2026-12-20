/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.plugin.PluginDescriptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.4.0
 */
class ClasspathPluginRegistryTest {

    /**
     * Verifies that the implementation lists all bundled plugins from single classpath index.
     */
    @Test
    void listsAllBundledPluginsFromSingleClasspathIndex() {
        PluginRegistry registry =
                new ClasspathPluginRegistry();

        assertEquals(
                List.of("electric-demand", "electric-supply", "octopus", "octopus-adjustment", "ofgem", "openmeteo"),
                registry.list().stream()
                        .map(PluginDescriptor::id)
                        .toList());

        assertTrue(registry.requireEnabled("OPENMETEO").enabled());
        assertTrue(registry.requireEnabled("OCTOPUS").enabled());
    }

    /**
     * Checks that all provider definitions are discoverable from a single classpath index.
     *
     * @throws java.io.IOException if resources cannot be listed
     */
    @Test
    void usesOneConsolidatedIndex() throws java.io.IOException {
        var resources = java.util.Collections.list(getClass().getClassLoader()
                .getResources("config/plugins/index.properties"));
        assertEquals(1, resources.size());
    }
}
