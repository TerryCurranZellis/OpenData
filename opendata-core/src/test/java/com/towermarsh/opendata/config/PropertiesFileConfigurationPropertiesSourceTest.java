/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests external plugin definition registration sources.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class PropertiesFileConfigurationPropertiesSourceTest {

    /** Isolated temporary directory for external plugin properties fixtures. */
    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation external plugin file uses packaged
     * plugin definition format.
     *
     * @throws Exception if external plugin file uses packaged plugin definition
     * format fails
     */
    @Test
    void externalPluginFileUsesPackagedPluginDefinitionFormat() throws Exception {
        Path pluginFile = temporaryDirectory.resolve("example.properties");
        Files.writeString(pluginFile, """
                plugin.id=example
                plugin.display-name=Example Plugin
                plugin.description=External plugin definition
                plugin.implementation-class=com.towermarsh.opendata.plugin.example.ExamplePlugin
                plugin.enabled=false
                plugin.configuration-version=2
                dataset.id=example-data
                property.batch-size.value=250
                property.batch-size.type=integer
                """);

        var source = new PropertiesFileConfigurationPropertiesSource(pluginFile);
        var definition = new PropertiesPluginDefinitionLoader(source)
                .load("example", Map.of());

        assertEquals("example", definition.id());
        assertEquals("Example Plugin", definition.displayName());
        assertEquals(2, definition.configurationVersion());
        assertFalse(definition.enabled());
        assertEquals("250", source.loadPluginProperties("example")
                .get("property.batch-size.value"));
    }

    /**
     * Verifies that the implementation external plugin file must match
     * requested plugin id.
     *
     * @throws Exception if external plugin file must match requested plugin id
     * fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void externalPluginFileMustMatchRequestedPluginId() throws Exception {
        Path pluginFile = temporaryDirectory.resolve("example.properties");
        Files.writeString(pluginFile, """
                plugin.id=example
                plugin.display-name=Example Plugin
                plugin.implementation-class=example.ExamplePlugin
                dataset.id=example-data
                """);

        var source = new PropertiesFileConfigurationPropertiesSource(pluginFile);
        assertThrows(ConfigurationException.class,
                () -> new PropertiesPluginDefinitionLoader(source)
                        .load("different", Map.of()));
    }

    /**
     * Verifies that the implementation missing external plugin file is
     * rejected.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void missingExternalPluginFileIsRejected() {
        var source = new PropertiesFileConfigurationPropertiesSource(
                temporaryDirectory.resolve("missing.properties"));
        assertThrows(ConfigurationException.class,
                () -> source.loadPluginProperties("missing"));
    }

    /**
     * Verifies a Windows-style UTF-8 BOM and non-ASCII property values.
     *
     * @throws Exception if the fixture cannot be written
     */
    @Test
    void readsUnicodePropertiesWithBom() throws Exception {
        var file = temporaryDirectory.resolve("unicode.properties");
        Files.writeString(file, "\uFEFFplugin.display-name=Llŷn café 中文 £€\r\nproperty.sample.value=a\uFEFFb\r\n");
        var values = new PropertiesFileConfigurationPropertiesSource(file).loadPluginProperties("example");
        assertEquals("Llŷn café 中文 £€", values.get("plugin.display-name"));
        assertEquals("a\uFEFFb", values.get("property.sample.value"));
    }

    /**
     * Rejects malformed UTF-8 and UTF-16 files rather than substituting bytes.
     *
     * @throws Exception if the fixture cannot be written
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidEncoding() throws Exception {
        var file = temporaryDirectory.resolve("invalid.properties");
        var source = new PropertiesFileConfigurationPropertiesSource(file);
        for (var hex : java.util.List.of("6b3dff", "fffe6b003d007600")) {
            Files.write(file, java.util.HexFormat.of().parseHex(hex));
            assertThrows(ConfigurationException.class, () -> source.loadPluginProperties("example"));
        }
    }
}
