/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests canonical and legacy electricity HTTP settings.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class NesoSettingsTest {

    /** Verifies canonical and legacy settings retain configured durations. */
    @Test
    void readsCanonicalAndLegacyTimeouts() {
        var canonical = "http.connect-timeout";
        var legacy = "http.request-timeout-seconds";
        var definition = new PluginDefinition("electric-demand", "Electric demand", "",
                "example.Plugin", true, 2, "historic-demand-data", List.of(), Map.of(
                        canonical, new PluginPropertyDefinition(canonical, "PT45S", PluginPropertyType.DURATION, false, ""),
                        legacy, new PluginPropertyDefinition(legacy, "240", PluginPropertyType.STRING, false, "")),
                Map.of());
        var settings = NesoSettings.from(definition, "historic-demand-data");
        assertEquals(Duration.ofSeconds(45), settings.connectTimeout());
        assertEquals(Duration.ofMinutes(4), settings.requestTimeout());
    }

    /** Verifies unchanged defaults when no override is present. */
    @Test
    void retainsDefaultTimeouts() {
        var definition = new PluginDefinition("electric-supply", "Electric supply", "",
                "example.Plugin", true, 2, "historic-generation-mix", List.of(), Map.of(), Map.of());
        var settings = NesoSettings.from(definition, "historic-generation-mix");
        assertEquals(Duration.ofSeconds(30), settings.connectTimeout());
        assertEquals(Duration.ofMinutes(3), settings.requestTimeout());
    }
}
