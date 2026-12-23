/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.time.Duration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises release catalogue export and additive planning against packaged plugins.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ConfigurationCatalogueTest {

    /** Temporary directory for exported release catalogue fixtures. */
    @TempDir
    Path directory;

    /** Exports complete defaults and round-trips each plugin through the existing loader. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void exportsCompleteReleaseCatalogue() throws IOException {
        var target = directory.resolve("defaults");
        var catalogue = new ConfigurationCatalogue();
        assertEquals(target.toAbsolutePath(), new ConfigurationDefaultsExporter()
                .export(target, true, List.of(), true));
        try (var reader = Files.newBufferedReader(target.resolve("application.properties"))) {
            var values = new java.util.Properties();
            values.load(reader);
            assertEquals(catalogue.applicationDefaults(), values);
            assertFalse(values.containsKey("database.password"));
            assertFalse(values.containsKey("init"));
        }
        for (var plugin : catalogue.plugins()) {
            var file = target.resolve("plugins").resolve(plugin.id() + ".properties");
            var registration = new PluginRegistrationResolver().resolveFile(plugin.id(), file);
            assertEquals(catalogue.plugin(plugin.id()).properties(), registration.properties());
        }
        try (var reader = Files.newBufferedReader(target.resolve("manifest.properties"))) {
            var manifest = new java.util.Properties();
            manifest.load(reader);
            assertEquals("release-defaults", manifest.getProperty("catalogue.kind"));
            assertEquals("1", manifest.getProperty("catalogue.format-version"));
        }
        assertThrows(IOException.class, () -> new ConfigurationDefaultsExporter()
                .export(target, true, List.of(), true));
    }

    /** Checks named plugin export does not include unrelated scopes. */
    @Test
    void exportsNamedPluginOnly() throws IOException {
        var target = new ConfigurationDefaultsExporter().export(
                directory.resolve("ofgem-defaults"), false, List.of("ofgem"), false);
        assertFalse(Files.exists(target.resolve("application.properties")));
        assertTrue(Files.isRegularFile(target.resolve("plugins/ofgem.properties")));
        try (var files = Files.list(target.resolve("plugins"))) {
            assertEquals(1, files.count());
        }
    }

    /** Checks preserved custom values, explicit blanks, disabled state and timeout conversion. */
    @Test
    void plansLegacyMigrationBeforeDefaultInsertion() {
        var release = new ConfigurationCatalogue().plugin("openmeteo").properties();
        var installed = new LinkedHashMap<>(release);
        installed.put("plugin.enabled", "false");
        installed.put("property.end-date.value", "");
        installed.put("property.location-name.value", "Custom location");
        installed.put("property.local-extension.value", "retained");
        installed.keySet().removeIf(key -> key.startsWith("property.http.request-timeout.")
                || key.startsWith("property.http.retry."));
        installed.put("property.request-timeout-seconds.value", "95");
        installed.put("property.request-timeout-seconds.type", "INTEGER");
        var original = Map.copyOf(installed);

        var proposed = ConfigurationMergePlanner.plugin(installed, release);
        assertEquals("PT1M35S", proposed.get("property.http.request-timeout.value"));
        assertEquals("DURATION", proposed.get("property.http.request-timeout.type"));
        assertFalse(proposed.containsKey("property.request-timeout-seconds.value"));
        assertEquals("6", proposed.get("property.http.retry.max-attempts.value"));
        assertEquals("false", proposed.get("plugin.enabled"));
        assertEquals("", proposed.get("property.end-date.value"));
        assertEquals("Custom location", proposed.get("property.location-name.value"));
        assertEquals("retained", proposed.get("property.local-extension.value"));
        assertEquals(original, installed);
        assertEquals(proposed, ConfigurationMergePlanner.plugin(proposed, release));
    }

    /** Conflicting aliases and unsupported downgrades fail without changing the input. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsAmbiguousMigrationsAndDowngrades() {
        var release = new ConfigurationCatalogue().plugin("openmeteo").properties();
        var installed = new LinkedHashMap<>(release);
        installed.put("property.request-timeout-seconds.value", "95");
        assertThrows(ConfigurationException.class, () -> ConfigurationMergePlanner.plugin(installed, release));
        installed.remove("property.request-timeout-seconds.value");
        installed.put("plugin.configuration-version", "999");
        assertThrows(ConfigurationException.class, () -> ConfigurationMergePlanner.plugin(installed, release));
    }

    /** Guards packaged network defaults against drift from Java fallbacks. */
    @Test
    void networkDefaultsMatchRuntimeFallbacks() {
        var catalogue = new ConfigurationCatalogue();
        var requests = Map.of("ofgem", Duration.ofMinutes(2),
                "openmeteo", Duration.ofMinutes(1),
                "electric-demand", HttpTimeoutProperty.REQUEST_TIMEOUT.defaultValue(),
                "electric-supply", HttpTimeoutProperty.REQUEST_TIMEOUT.defaultValue());
        var retry = HttpRetryPolicy.defaults();
        requests.forEach((id, requestTimeout) -> {
            var values = catalogue.plugin(id).properties();
            var connectKey = "property." + HttpTimeoutProperty.CONNECT_TIMEOUT.key() + ".value";
            var requestKey = "property." + HttpTimeoutProperty.REQUEST_TIMEOUT.key() + ".value";
            assertEquals(HttpTimeoutProperty.CONNECT_TIMEOUT.defaultValue(),
                    Duration.parse(values.get(connectKey)), id);
            assertEquals(requestTimeout, Duration.parse(values.get(requestKey)), id);
            assertEquals(Integer.toString(retry.maxAttempts()),
                    values.get("property." + HttpRetryPolicy.MAX_ATTEMPTS_KEY + ".value"), id);
            assertEquals(retry.initialDelay(),
                    Duration.parse(values.get("property." + HttpRetryPolicy.INITIAL_DELAY_KEY + ".value")), id);
        });
    }
}
