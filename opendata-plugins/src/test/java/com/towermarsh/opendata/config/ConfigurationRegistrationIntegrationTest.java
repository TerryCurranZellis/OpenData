/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.setup.InitialisationService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks first-run registration planning against actual packaged definitions.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
class ConfigurationRegistrationIntegrationTest {

    /** New wizard registrations use current definitions and are all disabled. */
    @Test
    void plansDisabledBundledRegistrations() {
        var before = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true,
                Map.of("logging.file-count", new ConfigurationDatabaseSnapshot.StoredProperty("20", false)), Map.of());
        var registrations = new PluginRegistrationResolver().resolveAllPackaged().stream()
                .map(InitialisationService::asDisabled).toList();
        var bootstrap = new ApplicationBootstrapProperties("4.5.0", "jdbc:sqlserver://server",
                "test-user", "test-password", true);
        var cipher = new AesConfigurationPasswordCipher();
        var after = ConfigurationRegistrationPlanner.plan(before, bootstrap, registrations, cipher, false);
        assertEquals(6, after.plugins().size());
        assertEquals(before.application(), after.application());
        for (var registration : registrations) {
            var state = after.plugins().get(registration.descriptor().id());
            assertFalse(state.descriptor().enabled());
            assertEquals("false", state.properties().get("plugin.enabled"));
            assertEquals(registration.properties(), state.properties());
        }
        assertEquals(after, ConfigurationRegistrationPlanner.plan(after, bootstrap,
                new PluginRegistrationResolver().resolveAllPackaged(), cipher, false));
    }
}
