/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginDirectoryProperty;
import com.towermarsh.opendata.config.model.PluginPropertyDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests shared typed property parsing for Octopus configuration.
 *
 * @author Terry Curran
 * @version 4.5.0
 * @since 2.0.0
 */
class OctopusConfigurationTest {

    /**
     * Verifies that the implementation builds paths using shared property
     * reader.
     */
    @Test
    void buildsPathsUsingSharedPropertyReader() {
        var configuration = OctopusConfiguration.from(definition(
                "octopus",
                Map.of(
                        PluginDirectoryProperty.INPUT.key(), property(
                                PluginDirectoryProperty.INPUT.key(),
                                " C:/Attachments/octopus "),
                        PluginDirectoryProperty.WORKING.key(), property(
                                PluginDirectoryProperty.WORKING.key(),
                                "work/octopus"),
                        PluginDirectoryProperty.ARCHIVE.key(), property(
                                PluginDirectoryProperty.ARCHIVE.key(),
                                "archive/octopus"))));

        assertEquals(Path.of("C:/Attachments/octopus"), configuration.inputDirectory());
        assertEquals(Path.of("work/octopus"), configuration.workingDirectory());
        assertEquals(Path.of("archive/octopus"), configuration.archiveDirectory());
    }

    /**
     * Verifies that the implementation rejects wrong plugin id.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsWrongPluginId() {
        assertThrows(IllegalArgumentException.class, () -> OctopusConfiguration.from(
                definition("openmeteo", validProperties())));
    }

    /**
     * Verifies that the implementation rejects missing required path.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMissingRequiredPath() {
        var properties = Map.of(
                PluginDirectoryProperty.INPUT.key(),
                property(PluginDirectoryProperty.INPUT.key(), "input"),
                PluginDirectoryProperty.WORKING.key(),
                property(PluginDirectoryProperty.WORKING.key(), "work"));

        assertThrows(IllegalArgumentException.class, () -> OctopusConfiguration.from(
                definition("octopus", properties)));
    }

    /**
     * Verifies that the implementation rejects blank required path.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsBlankRequiredPath() {
        var properties = Map.of(
                PluginDirectoryProperty.INPUT.key(),
                property(PluginDirectoryProperty.INPUT.key(), "   "),
                PluginDirectoryProperty.WORKING.key(),
                property(PluginDirectoryProperty.WORKING.key(), "work"),
                PluginDirectoryProperty.ARCHIVE.key(),
                property(PluginDirectoryProperty.ARCHIVE.key(), "archive"));

        assertThrows(IllegalArgumentException.class, () -> OctopusConfiguration.from(
                definition("octopus", properties)));
    }

    /**
     * Returns the valid properties.
     *
     * @return result of valid properties
     */
    private static Map<String, PluginPropertyDefinition> validProperties() {
        return Map.of(
                PluginDirectoryProperty.INPUT.key(),
                property(PluginDirectoryProperty.INPUT.key(), "input"),
                PluginDirectoryProperty.WORKING.key(),
                property(PluginDirectoryProperty.WORKING.key(), "work"),
                PluginDirectoryProperty.ARCHIVE.key(),
                property(PluginDirectoryProperty.ARCHIVE.key(), "archive"));
    }

    /**
     * Property.
     *
     * @param name name
     * @param value value
     * @return result of property
     */
    private static PluginPropertyDefinition property(
            String name,
            String value) {
        return new PluginPropertyDefinition(
                name,
                value,
                PluginPropertyType.PATH,
                false,
                "test property");
    }

    /**
     * Definition.
     *
     * @param id id
     * @param properties properties
     * @return result of definition
     */
    private static PluginDefinition definition(
            String id,
            Map<String, PluginPropertyDefinition> properties) {
        return new PluginDefinition(
                id,
                "Octopus Energy",
                "Test definition",
                "com.towermarsh.opendata.plugin.octopus.OctopusPlugin",
                true,
                1,
                "octopus-statements",
                List.of(),
                properties,
                Map.of());
    }
}
