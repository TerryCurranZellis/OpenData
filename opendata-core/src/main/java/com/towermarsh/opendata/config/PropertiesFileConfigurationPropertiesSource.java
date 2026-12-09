/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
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
 * @version 4.5.0
 */
public final class PropertiesFileConfigurationPropertiesSource
        implements ConfigurationPropertiesSource {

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
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return Map.copyOf(ConfigurationPropertyReader.read(reader));
        } catch (IOException exception) {
            throw new ConfigurationException(
                    "Unable to read plugin definition file: " + file,
                    exception);
        }
    }

}
