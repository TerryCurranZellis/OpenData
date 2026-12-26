/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests runtime configuration loading from abstract property sources.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ApplicationRuntimeConfigurationTest {

    /**
     * Verifies that the implementation uses built in defaults when bootstrap
     * file is minimal.
     */
    @Test
    void usesBuiltInDefaultsWhenBootstrapFileIsMinimal() {
        var source = new ConfigurationPropertiesSource() {
            /** {@inheritDoc} */
            @Override
            public Map<String, String> loadApplicationProperties() {
                return Map.of(
                        "database.url", "jdbc:sqlserver://localhost;databaseName=OpenData",
                        "database.user", "OpenData",
                        "database.password", "");
            }

            /** {@inheritDoc} */
            @Override
            public Map<String, String> loadPluginProperties(String pluginId) {
                return Map.of();
            }
        };

        var runtime = ApplicationRuntimeConfiguration.load(source, Map.of());

        var bootstrap = new ApplicationBootstrapProperties("development",
                "jdbc:sqlserver://localhost;databaseName=OpenData", "OpenData", "", false);
        assertEquals(bootstrap.toDatabasePoolConfiguration(), runtime.database());
        assertEquals("OpenData", runtime.database().poolName());
        assertEquals(Path.of("logs"), runtime.logging().directory());
        assertEquals(4, runtime.execution().maxParallelPlugins());
        assertEquals(java.time.Duration.ofSeconds(30), runtime.execution().shutdownTimeout());
        assertEquals(10_485_760, runtime.logging().fileLimitBytes());
        assertEquals(10, runtime.logging().fileCount());
        assertEquals(true, runtime.logging().append());
        assertEquals("opendata", runtime.logging().filePrefix());
    }

    /**
     * Checks the active pool accepts configured overrides and rejects invalid
     * limits.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesPoolOverrides() {
        var overrides = Map.of(
                "database.url", "jdbc:sqlserver://localhost;databaseName=OpenData",
                "database.user", "OpenData",
                "database.password", "",
                "database.pool.max-total", "20",
                "database.pool.max-wait-seconds", "45",
                "logging.file-prefix", "custom-app");
        var runtime = ApplicationRuntimeConfiguration.load(overrides);
        assertEquals(20, runtime.database().maxTotal());
        assertEquals("custom-app", runtime.logging().filePrefix());
        assertEquals(java.time.Duration.ofSeconds(45), runtime.database().maxWait());
        assertThrows(ConfigurationException.class, () -> new DatabasePoolConfiguration(
                runtime.database().driverClass(), runtime.database().jdbcUrl(),
                runtime.database().user(), "", runtime.database().poolName(),
                5, 10, 1, java.time.Duration.ofSeconds(10), runtime.database().validationQuery()));
    }

    /**
     * Verifies that the implementation rejects invalid typed application value.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidTypedApplicationValue() {
        var source = new ConfigurationPropertiesSource() {
            /** {@inheritDoc} */
            @Override
            public Map<String, String> loadApplicationProperties() {
                return Map.of(
                        "database.url", "jdbc:sqlserver://localhost;databaseName=OpenData",
                        "database.user", "OpenData",
                        "database.password", "",
                        "execution.max-parallel-plugins", "many");
            }

            /** {@inheritDoc} */
            @Override
            public Map<String, String> loadPluginProperties(String pluginId) {
                return Map.of();
            }
        };

        assertThrows(ConfigurationException.class,
                () -> ApplicationRuntimeConfiguration.load(source, Map.of()));
    }
}
