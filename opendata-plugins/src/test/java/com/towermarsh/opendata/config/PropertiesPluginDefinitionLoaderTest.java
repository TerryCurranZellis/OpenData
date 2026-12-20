/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.towermarsh.opendata.config.model.DatasetFormat;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import com.towermarsh.opendata.config.model.DownloadStrategyType;

/**
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.5.0
 */
class PropertiesPluginDefinitionLoaderTest {

    /**
     * Verifies that the implementation loads structured ofgem definition.
     */
    @Test
    void loadsStructuredOfgemDefinition() {
        var loader = new PropertiesPluginDefinitionLoader();
        var definition = loader.load("ofgem", Map.of());

        assertEquals("ofgem", definition.id());
        assertEquals("ofgem-energy-price-cap", definition.datasetId());
        assertEquals(1, definition.endpoints().size());

        var endpoint =
                definition.requireEndpoint("price-cap-publication");

        assertEquals(DatasetFormat.HTML, endpoint.contentFormat());
        assertEquals(
                DownloadStrategyType.HTML_LINK_DISCOVERY,
                endpoint.strategy());
        assertTrue(endpoint.linkDiscovery().isPresent());
        assertEquals(
                "dbo",
                definition.requireProperty("database.target-schema"));
    }

    /**
     * Verifies that the implementation runtime override changes structured property.
     */
    @Test
    void runtimeOverrideChangesStructuredProperty() {
        var loader = new PropertiesPluginDefinitionLoader();
        var definition = loader.load(
                "ofgem",
                Map.of(
                        "property.database.target-schema.value",
                        "stage"));

        assertEquals(
                "stage",
                definition.requireProperty("database.target-schema"));
    }

    /**
     * Verifies that the implementation loads octopus definition without endpoints.
     */
    @Test
    void loadsOctopusDefinitionWithoutEndpoints() {
        var loader = new PropertiesPluginDefinitionLoader();
        var definition = loader.load(
                "octopus",
                Map.of(
                        "property.input.directory.value", "data/in",
                        "property.working.directory.value", "data/work",
                        "property.archive.directory.value", "data/archive"));

        assertEquals("octopus", definition.id());
        assertTrue(definition.endpoints().isEmpty());
        assertEquals("data/in", definition.requireProperty("input.directory"));
    }
    /** Checks packaged definitions and legacy runtime overrides resolve to canonical durations. */
    @Test
    void resolvesCanonicalHttpTimeouts() {
        var loader = new PropertiesPluginDefinitionLoader();
        for (var plugin : java.util.List.of("ofgem", "openmeteo", "electric-demand", "electric-supply")) {
            var definition = loader.load(plugin, Map.of());
            assertEquals("PT30S", definition.requireProperty("http.connect-timeout"));
            assertEquals(PluginPropertyType.DURATION, definition.findProperty("http.request-timeout").orElseThrow().type());
        }
        var overridden = loader.load("openmeteo", Map.of("property.request-timeout-seconds.value", "95"));
        assertEquals("PT1M35S", overridden.requireProperty("http.request-timeout"));
        assertTrue(overridden.findProperty("request-timeout-seconds").isEmpty());
    }
    /** Verifies supported local temporal types and rejection of invalid dates. */
    @Test
    void validatesLocalTemporalProperties() {
        var loader = new PropertiesPluginDefinitionLoader();
        var definition = loader.load("openmeteo", Map.of(
                "property.example-time.value", "12:30:00",
                "property.example-time.type", "TIME",
                "property.example-datetime.value", "2026-12-08T12:30:00",
                "property.example-datetime.type", "DATETIME"));
        assertEquals(PluginPropertyType.DATE, definition.findProperty("start-date").orElseThrow().type());
        assertEquals(PluginPropertyType.TIME, definition.findProperty("example-time").orElseThrow().type());
        assertEquals(PluginPropertyType.DATETIME, definition.findProperty("example-datetime").orElseThrow().type());
        org.junit.jupiter.api.Assertions.assertThrows(
                com.towermarsh.opendata.exception.ConfigurationException.class,
                () -> loader.load("openmeteo", Map.of("property.start-date.value", "2026-02-30")));
    }
}
