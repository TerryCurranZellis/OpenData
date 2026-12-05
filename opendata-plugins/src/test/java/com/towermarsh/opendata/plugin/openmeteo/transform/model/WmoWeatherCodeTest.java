/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class WmoWeatherCodeTest {

    /**
     * Verifies that the implementation maps known weather codes.
     */
    @Test
    void mapsKnownWeatherCodes() {
        assertEquals("Clear sky", WmoWeatherCode.description(0));
        assertEquals(WmoWeatherCode.CLEAR_SKY, WmoWeatherCode.fromCode(0));
        assertEquals(0, WmoWeatherCode.CLEAR_SKY.code());
        assertEquals("Heavy freezing rain", WmoWeatherCode.description(67));
        assertEquals(
                "Thunderstorm with heavy hail",
                WmoWeatherCode.description(99));
    }

    /**
     * Verifies that the implementation maps unknown weather code.
     */
    @Test
    void mapsUnknownWeatherCode() {
        assertEquals("Unknown", WmoWeatherCode.description(1234));
        assertEquals(WmoWeatherCode.UNKNOWN, WmoWeatherCode.fromCode(1234));
    }
}
