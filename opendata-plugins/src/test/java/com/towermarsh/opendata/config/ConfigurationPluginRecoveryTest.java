/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests recovery against real packaged plugin definitions.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
class ConfigurationPluginRecoveryTest {

    /** Restores a known previous version and its saved enabled status. */
    @Test
    void restoresSupportedVersion() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var current = snapshot(release, 3, true, "8");
        var saved = snapshot(release, 2, false, "6");
        var plan = ConfigurationRecoveryPlanner.restore(current, saved, new AesConfigurationPasswordCipher());
        assertTrue(plan.hasChanges());
        assertEquals(saved, plan.after());
        assertFalse(plan.after().plugins().get("openmeteo").descriptor().enabled());
        assertTrue(plan.report().toString().contains("3 -> 2"));
    }

    /** Rejects an unsupported saved plugin version. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesUnsupportedVersion() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        assertThrows(ConfigurationException.class, () -> ConfigurationRecoveryPlanner.restore(
                snapshot(release, 3, true, "8"), snapshot(release, 1, true, "6"),
                new AesConfigurationPasswordCipher()));
    }

    /** Rejects a backup whose stored enabled property conflicts with the registry. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesInconsistentEnabledStatus() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var current = snapshot(release, 3, true, "8");
        var saved = snapshot(release, 3, false, "6");
        var state = saved.plugins().get("openmeteo");
        var raw = new LinkedHashMap<>(state.properties());
        raw.put("plugin.enabled", "true");
        var inconsistent = new ConfigurationDatabaseSnapshot(saved.server(), saved.database(),
                false, false, Map.of(), Map.of("openmeteo",
                        new ConfigurationDatabaseSnapshot.PluginState(state.descriptor(), raw)));
        assertThrows(ConfigurationException.class, () -> ConfigurationRecoveryPlanner.restore(
                current, inconsistent, new AesConfigurationPasswordCipher()));
    }

    /** Resets retry settings without changing registry, version or unknown properties. */
    @Test
    void resetsOnlyEligiblePluginValues() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var current = snapshot(release, 3, false, "8");
        var plan = ConfigurationRecoveryPlanner.reset(current);
        var next = plan.after().plugins().get("openmeteo");
        assertEquals("6", next.properties().get("property.http.retry.max-attempts.value"));
        assertEquals("retain", next.properties().get("property.local-extension.value"));
        assertEquals(current.plugins().get("openmeteo").descriptor(), next.descriptor());
        assertFalse(ConfigurationRecoveryPlanner.reset(plan.after()).hasChanges());
    }

    /**
     * Constructs a representative installed plugin scope.
     * @param release packaged registration
     * @param version configuration version
     * @param enabled saved enabled state
     * @param attempts retry limit
     * @return snapshot
     */
    private static ConfigurationDatabaseSnapshot snapshot(PluginRegistration release, int version,
            boolean enabled, String attempts) {
        var descriptor = release.descriptor();
        var raw = new LinkedHashMap<>(release.properties());
        raw.put("plugin.configuration-version", Integer.toString(version));
        raw.put("plugin.enabled", Boolean.toString(enabled));
        raw.put("property.http.retry.max-attempts.value", attempts);
        raw.put("property.local-extension.value", "retain");
        var saved = new PluginDescriptor(descriptor.id(), descriptor.displayName(), descriptor.description(),
                descriptor.implementationClass(), enabled, version);
        return new ConfigurationDatabaseSnapshot("server", "OpenData", false, false, Map.of(),
                Map.of(descriptor.id(), new ConfigurationDatabaseSnapshot.PluginState(saved, raw)));
    }
}
