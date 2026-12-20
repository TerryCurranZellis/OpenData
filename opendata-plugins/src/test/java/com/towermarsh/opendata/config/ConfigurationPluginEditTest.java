/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks ordinary edits against actual bundled provider configuration types.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
class ConfigurationPluginEditTest {

    /** Allows supported canonical values and validates the provider retry limit. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesOpenMeteoEdits() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var session = session(release, release.properties());
        var scope = "plugin:openmeteo";
        var key = "property.http.retry.max-attempts.value";
        assertTrue(session.canEdit(scope, key, release.properties().get(key)));
        assertEquals(Map.of(key, "8"), ConfigurationEditService.validate(session, scope, Map.of(key, "8")));
        assertThrows(ConfigurationException.class,
                () -> ConfigurationEditService.validate(session, scope, Map.of(key, "99")));
        assertFalse(session.canEdit(scope, "plugin.enabled", release.properties().get("plugin.enabled")));
    }

    /** Rejects sensitive metadata and account-specific keys even when declared non-sensitive. */
    @Test
    void protectsSensitiveProperties() {
        var release = new ConfigurationCatalogue().plugin("openmeteo");
        var raw = new LinkedHashMap<>(release.properties());
        raw.put("property.location-name.sensitive", "true");
        var session = session(release, raw);
        assertFalse(session.canEdit("plugin:openmeteo", "property.location-name.value",
                raw.get("property.location-name.value")));
        var octopus = new ConfigurationCatalogue().plugin("octopus-adjustment");
        assertFalse(session(octopus, octopus.properties()).canEdit("plugin:octopus-adjustment",
                "property.account.number.value", octopus.properties().get("property.account.number.value")));
    }

    /**
     * Constructs a captured scope from a bundled definition and raw properties.
     *
     * @param release packaged registration
     * @param raw installed properties
     * @return representative editing session
     */
    private static ConfigurationEditSession session(PluginRegistration release, Map<String, String> raw) {
        return new ConfigurationEditSession(new ConfigurationDatabaseSnapshot("server", "OpenData",
                false, false, Map.of(), Map.of(release.descriptor().id(),
                        new ConfigurationDatabaseSnapshot.PluginState(release.descriptor(), raw))));
    }
}
