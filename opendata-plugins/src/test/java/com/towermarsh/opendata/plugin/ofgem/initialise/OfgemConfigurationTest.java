/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.initialise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginEndpointDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tests the Ofgem configuration migration to shared validation.
 *
 * @author Terry Curran
 * @version 4.4.0
 * @since 2.0.0
 */
class OfgemConfigurationTest {

    /**
     * Verifies that the implementation uses shared typed property parsing.
     */
    @Test
    void usesSharedTypedPropertyParsing() {
        PluginDefinition definition = definition();
        property(definition, "download.output-filename", "  price-cap.xlsx  ");
        property(definition, "download.connect-timeout", "PT45S");
        property(definition, "download.request-timeout", "PT3M");
        property(definition, "archive.original-file", "yes");
        property(definition, "download.working-directory", "work/custom-ofgem");
        property(definition, "archive.directory", "archive/custom-ofgem");

        OfgemConfiguration configuration = OfgemConfiguration.from(definition);

        assertEquals("price-cap.xlsx", configuration.outputFilename());
        assertEquals(Duration.ofSeconds(45), configuration.connectTimeout());
        assertEquals(Duration.ofMinutes(3), configuration.requestTimeout());
        assertEquals(true, configuration.archiveOriginalFile());
        assertEquals(Path.of("work/custom-ofgem"), configuration.workingDirectory());
        assertEquals(Path.of("archive/custom-ofgem"), configuration.archiveDirectory());
        assertEquals(
                Path.of("work/custom-ofgem", "price-cap.xlsx").normalize(),
                configuration.downloadPath());
    }

    /**
     * Verifies that the implementation applies existing defaults when properties are absent.
     */
    @Test
    void appliesExistingDefaultsWhenPropertiesAreAbsent() {
        OfgemConfiguration configuration = OfgemConfiguration.from(definition());

        assertEquals(
                "ofgem-final-levelised-cap-rates.xlsx",
                configuration.outputFilename());
        assertEquals(Duration.ofSeconds(30), configuration.connectTimeout());
        assertEquals(Duration.ofSeconds(120), configuration.requestTimeout());
        assertEquals(true, configuration.archiveOriginalFile());
        assertEquals(Path.of("work/ofgem"), configuration.workingDirectory());
        assertEquals(Path.of("archive/ofgem"), configuration.archiveDirectory());
    }

    /**
     * Verifies that the implementation reports invalid boolean using plugin and property names.
     */
    @Test
    void reportsInvalidBooleanUsingPluginAndPropertyNames() {
        PluginDefinition definition = definition();
        property(definition, "archive.original-file", "sometimes");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> OfgemConfiguration.from(definition));

        assertEquals(
                "Plugin 'ofgem' property 'archive.original-file' must be a boolean.",
                exception.getMessage());
    }

    /**
     * Verifies that the implementation rejects non positive timeouts through shared validation rules.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsNonPositiveTimeoutsThroughSharedValidationRules() {
        PluginEndpointDefinition endpoint = mock(PluginEndpointDefinition.class);

        assertThrows(
                IllegalArgumentException.class,
                () -> new OfgemConfiguration(
                        endpoint,
                        "price-cap.xlsx",
                        Duration.ZERO,
                        Duration.ofSeconds(1),
                        true,
                        Path.of("work/ofgem"),
                        Path.of("archive/ofgem")));
    }

    /**
     * Returns the definition.
     *
     * @return result of definition
     */
    private static PluginDefinition definition() {
        PluginDefinition definition = mock(PluginDefinition.class);
        PluginEndpointDefinition endpoint = mock(PluginEndpointDefinition.class);
        when(definition.id()).thenReturn("ofgem");
        when(definition.requireEndpoint(OfgemConfiguration.ENDPOINT_NAME)).thenReturn(endpoint);
        when(definition.findProperty(anyString())).thenReturn(Optional.empty());
        return definition;
    }

    /**
     * Property.
     *
     * @param definition definition
     * @param name name
     * @param value value
     */
    private static void property(
            PluginDefinition definition,
            String name,
            String value) {
        when(definition.findProperty(name)).thenReturn(Optional.of(
                new PluginPropertyDefinition(
                        name,
                        value,
                        PluginPropertyType.STRING,
                        false,
                        "test property")));
    }
}
