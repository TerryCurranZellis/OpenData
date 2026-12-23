/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests shared packaged/external plugin registration resolution.
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
class PluginRegistrationResolverTest {

    /** Temporary directory for external plugin definition fixtures. */
    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation lists packaged plugin catalogue.
     */
    @Test
    void listsPackagedPluginCatalogue() {
        var resolver = new PluginRegistrationResolver();

        var ids = resolver.packagedPlugins().stream()
                .map(plugin -> plugin.id())
                .toList();

        assertEquals(List.of("electric-demand", "electric-supply", "octopus", "octopus-adjustment", "ofgem", "openmeteo"), ids);
    }

    /**
     * Verifies that the implementation resolves named packaged registration.
     */
    @Test
    void resolvesNamedPackagedRegistration() {
        var resolver = new PluginRegistrationResolver();

        var registrations = resolver.resolvePackaged(List.of("ofgem"));

        assertEquals(1, registrations.size());
        assertEquals("ofgem", registrations.get(0).descriptor().id());
        assertEquals("ofgem", registrations.get(0).properties().get("plugin.id"));
        assertFalse(registrations.get(0).properties().isEmpty());
    }

    /**
     * Verifies that the implementation resolves external file using its plugin id.
     *
     * @throws IOException if resolves external file using its plugin id fails
     */
    @Test
    void resolvesExternalFileUsingItsPluginId() throws IOException {
        var file = copyPackagedPlugin("ofgem");
        var resolver = new PluginRegistrationResolver();

        var registration = resolver.resolveFile(file);

        assertEquals("ofgem", registration.descriptor().id());
        assertTrue(registration.properties().containsKey("dataset.id"));
    }

    /** Verifies legacy external timeouts are persisted as canonical durations. */
    @Test
    void resolvesLegacyTimeoutsForRegistration() throws IOException {
        var file = copyPackagedPlugin("openmeteo");
        var legacy = Files.readString(file)
                .replace("property.http.request-timeout.value=PT60S", "property.request-timeout-seconds.value=95")
                .replace("property.http.request-timeout.type=DURATION", "property.request-timeout-seconds.type=INTEGER")
                .replace("property.http.request-timeout.sensitive", "property.request-timeout-seconds.sensitive")
                .replace("property.http.request-timeout.description", "property.request-timeout-seconds.description");
        Files.writeString(file, legacy);
        var registration = new PluginRegistrationResolver().resolveFile(file);
        assertEquals("PT1M35S", registration.properties().get("property.http.request-timeout.value"));
        assertEquals("DURATION", registration.properties().get("property.http.request-timeout.type"));
        assertFalse(registration.properties().containsKey("property.request-timeout-seconds.value"));
        assertEquals("Complete request timeout.", registration.properties().get("property.http.request-timeout.description"));
    }

    /**
     * Verifies that the implementation preserves cli requested id validation for external file.
     *
     * @throws IOException if preserves cli requested id validation for external file fails
     */
    @Test
    void preservesCliRequestedIdValidationForExternalFile() throws IOException {
        var file = copyPackagedPlugin("ofgem");
        var resolver = new PluginRegistrationResolver();

        assertThrows(
                ConfigurationException.class,
                () -> resolver.resolveFile("openmeteo", file));
    }

    /**
     * Copy packaged plugin.
     *
     * @param pluginId plugin id
     * @return result of copy packaged plugin
     * @throws IOException if copy packaged plugin fails
     */
    private Path copyPackagedPlugin( String pluginId) throws IOException {
        var resource = "config/plugins/" + pluginId + ".properties";
        var target = temporaryDirectory.resolve(pluginId + ".properties");
        try (var input = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream(resource)) {
            if (input == null) {
                throw new IOException("Test resource was not found: " + resource);
            }
            Files.copy(input, target);
        }
        return target;
    }
}
