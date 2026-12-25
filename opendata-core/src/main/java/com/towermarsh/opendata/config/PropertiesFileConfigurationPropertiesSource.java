/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.TextEncoding;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * Reads one plugin definition from an external UTF-8 properties file.
 *
 * <p>
 * The file uses the same unprefixed format as the packaged
 * {@code config/plugins/<id>.properties} resources.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class PropertiesFileConfigurationPropertiesSource
        implements ConfigurationPropertiesSource {

    /**
     * Absolute, normalized path to the external plugin definition file.
     */
    private final Path file;

    /**
     * Creates a file-backed plugin configuration source.
     *
     * @param file plugin definition properties file
     */
    public PropertiesFileConfigurationPropertiesSource(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
    }

    /**
     * {@inheritDoc}
     *
     * @return result of load application properties
     */
    @Override
    public Map<String, String> loadApplicationProperties() {
        return Map.of();
    }

    /**
     * {@inheritDoc}
     *
     * @param pluginId requested plugin id
     * @return result of load plugin properties
     */
    @Override
    public Map<String, String> loadPluginProperties(String pluginId) {
        if (!Files.isRegularFile(file)) {
            throw new ConfigurationException("Plugin definition file was not found: " + file);
        }
        try (var input = Files.newInputStream(file); var reader = TextEncoding.utf8Reader(input)) {
            return Map.copyOf(ConfigurationPropertyReader.read(reader));
        } catch (IOException exception) {
            throw new ConfigurationException(
                    "Unable to read plugin definition file: " + file,
                    exception);
        }
    }

}
