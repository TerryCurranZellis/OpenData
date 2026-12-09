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
 * Verifies versioned synchronisation using the real packaged provider definitions.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
class ConfigurationSynchronisationPlannerTest {

    /** Checks all six bundled provider validation hooks and supported migrations. */
    @Test
    void validatesAllBundledProviders() {
        var catalogue = new ConfigurationCatalogue();
        for (var descriptor : catalogue.plugins()) {
            var release = catalogue.plugin(descriptor.id());
            var priorVersion = switch (descriptor.id()) {
                case "electric-demand", "electric-supply", "openmeteo" -> 2;
                case "ofgem", "octopus", "octopus-adjustment" -> 1;
                default -> throw new AssertionError("Unexpected bundled plugin.");
            };
            var installed = installed(release, priorVersion);
            var migrated = ConfigurationSynchronisationPlanner.plugin(installed, release);
            assertEquals(descriptor.configurationVersion(), migrated.descriptor().configurationVersion());
            assertEquals(Integer.toString(descriptor.configurationVersion()),
                    migrated.properties().get("plugin.configuration-version"));
            assertFalse(migrated.descriptor().enabled());
            assertEquals(migrated, ConfigurationSynchronisationPlanner.plugin(migrated, release));
        }
    }

    /** Checks legacy customised timeouts, explicit blanks, sensitivity and unknown values survive. */
    @Test
    void migratesLegacyValuesAndRetainsCustomisation() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var previous = installed(release, 2);
        var raw = new LinkedHashMap<>(previous.properties());
        raw.keySet().removeIf(key -> key.startsWith("property.http.request-timeout.")
                || key.startsWith("property.http.retry."));
        raw.put("property.request-timeout-seconds.value", "95");
        raw.put("property.request-timeout-seconds.type", "INTEGER");
        raw.put("property.request-timeout-seconds.sensitive", "true");
        raw.put("property.location-name.value", "Local customisation");
        raw.put("property.end-date.value", "");
        raw.put("property.local-extension.value", "retain");
        var snapshot = new ConfigurationDatabaseSnapshot("test-server", "OpenData",
                false, false, Map.of(), Map.of("openmeteo",
                        new ConfigurationDatabaseSnapshot.PluginState(previous.descriptor(), raw)));
        var plan = ConfigurationSynchronisationPlanner.plan(snapshot);
        assertTrue(plan.hasChanges());
        var next = plan.plugins().get("openmeteo");
        assertEquals("PT1M35S", next.properties().get("property.http.request-timeout.value"));
        assertEquals("true", next.properties().get("property.http.request-timeout.sensitive"));
        assertEquals("6", next.properties().get("property.http.retry.max-attempts.value"));
        assertEquals("", next.properties().get("property.end-date.value"));
        assertEquals("retain", next.properties().get("property.local-extension.value"));
        assertEquals("Local customisation", next.properties().get("property.location-name.value"));
        assertFalse(next.properties().containsKey("property.request-timeout-seconds.value"));
        assertFalse(next.descriptor().enabled());
        assertEquals(3, next.descriptor().configurationVersion());
        assertFalse(plan.report().toString().contains("Local customisation"));
        var repeated = ConfigurationSynchronisationPlanner.plan(new ConfigurationDatabaseSnapshot(
                "test-server", "OpenData", false, false, Map.of(), Map.of("openmeteo", next)));
        assertFalse(repeated.hasChanges());
    }

    /** Checks unsupported old versions and newer versions cannot be silently rewritten. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesUnsupportedVersions() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        assertThrows(ConfigurationException.class, () ->
                ConfigurationSynchronisationPlanner.plugin(installed(release, 1), release));
        assertThrows(ConfigurationException.class, () ->
                ConfigurationSynchronisationPlanner.plugin(installed(release, 99), release));
    }

    /** Checks missing account-specific defaults are not silently installed. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void requiresAccountInput() {
        var release = new ConfigurationCatalogue().plugin("octopus-adjustment");
        var previous = installed(release, 1);
        var raw = new LinkedHashMap<>(previous.properties());
        raw.remove("property.account.number.value");
        assertThrows(ConfigurationException.class, () -> ConfigurationSynchronisationPlanner.plugin(
                new ConfigurationDatabaseSnapshot.PluginState(previous.descriptor(), raw), release));
    }

    /** Checks provider-level numeric limits are validated before a transaction can be requested. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidRetryLimit() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var previous = installed(release, 2);
        var raw = new LinkedHashMap<>(previous.properties());
        raw.put("property.http.retry.max-attempts.value", "99");
        assertThrows(ConfigurationException.class, () -> ConfigurationSynchronisationPlanner.plugin(
                new ConfigurationDatabaseSnapshot.PluginState(previous.descriptor(), raw), release));
    }

    /**
     * Constructs a disabled prior-version installation from a packaged definition.
     *
     * @param release current packaged definition
     * @param version prior installed configuration version
     * @return representative installed state
     */
    private static ConfigurationDatabaseSnapshot.PluginState installed(PluginRegistration release, int version) {
        var descriptor = release.descriptor();
        var raw = new LinkedHashMap<>(release.properties());
        raw.put("plugin.configuration-version", Integer.toString(version));
        return new ConfigurationDatabaseSnapshot.PluginState(new PluginDescriptor(descriptor.id(),
                descriptor.displayName(), descriptor.description(), descriptor.implementationClass(), false, version), raw);
    }
}
