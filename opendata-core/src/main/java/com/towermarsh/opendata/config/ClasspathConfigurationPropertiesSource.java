/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.TextEncoding;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/**
 * Loads configuration properties from packaged classpath resources.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class ClasspathConfigurationPropertiesSource
        implements ConfigurationPropertiesSource {

    /**
     * Application resource name.
     */
    public static final String APPLICATION_RESOURCE = "config/application.properties";

    /**
     * Classpath resource path template parameterized by the normalized plugin
     * identifier.
     */
    private static final String PLUGIN_RESOURCE_PATTERN = "config/plugins/%s.properties";

    /**
     * Class loader used to locate packaged configuration properties.
     */
    private final ClassLoader classLoader;

    /**
     * Creates a source backed by the thread context class loader.
     */
    public ClasspathConfigurationPropertiesSource() {
        this(Thread.currentThread().getContextClassLoader());
    }

    /**
     * Creates a source backed by one class loader.
     *
     * @param classLoader class loader containing the resources
     */
    public ClasspathConfigurationPropertiesSource(ClassLoader classLoader) {
        this.classLoader = Objects.requireNonNull(classLoader, "classLoader");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> loadApplicationProperties() {
        return loadRequiredResource(APPLICATION_RESOURCE, true);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> loadPluginProperties(String pluginId) {
        var resourceName = PLUGIN_RESOURCE_PATTERN.formatted(ConfigurationPropertyReader.normaliseKey(pluginId));
        return loadRequiredResource(resourceName, false);
    }

    /**
     * Reads one properties resource.
     *
     * @param resourceName resource name
     * @param allowMissing whether absence should return an empty map
     * @return normalised property values
     */
    private Map<String, String> loadRequiredResource(
            String resourceName,
            boolean allowMissing) {
        try (var input = classLoader.getResourceAsStream(resourceName)) {
            if (input == null) {
                if (allowMissing) {
                    return Map.of();
                }
                throw new ConfigurationException(
                        "Plugin properties resource was not found: " + resourceName);
            }
            try (var reader = TextEncoding.utf8Reader(input)) {
                return ConfigurationPropertyReader.read(reader);
            }
        } catch (IOException exception) {
            throw new ConfigurationException(
                    "Unable to read configuration resource: " + resourceName,
                    exception);
        }
    }

}
