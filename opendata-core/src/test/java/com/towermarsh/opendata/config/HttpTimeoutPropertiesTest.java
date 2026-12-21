/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests migration of flattened HTTP timeout properties.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class HttpTimeoutPropertiesTest {

    /**
     * Checks stored legacy values, types and unrelated metadata.
     */
    @Test
    void convertsStoredSecondsAndDurationGroups() {
        var source = Map.of(
                "property.http.connect-timeout-seconds.value", "45",
                "property.http.connect-timeout-seconds.type", "STRING",
                "property.http.connect-timeout-seconds.description", "Connection limit",
                "property.download.request-timeout.value", "PT2M",
                "property.download.request-timeout.type", "duration",
                "property.database.batch-size.value", "500");
        var result = HttpTimeoutProperties.canonicalise(source);
        assertEquals("PT45S", result.get("property.http.connect-timeout.value"));
        assertEquals("PT2M", result.get("property.http.request-timeout.value"));
        assertEquals("DURATION", result.get("property.http.connect-timeout.type"));
        assertEquals("DURATION", result.get("property.http.request-timeout.type"));
        assertEquals("Connection limit", result.get("property.http.connect-timeout.description"));
        assertEquals("500", result.get("property.database.batch-size.value"));
        assertFalse(result.containsKey("property.http.connect-timeout-seconds.value"));
        assertFalse(result.containsKey("property.download.request-timeout.value"));
        assertEquals("45", source.get("property.http.connect-timeout-seconds.value"));
        assertEquals(result, HttpTimeoutProperties.canonicalise(result));
    }

    /**
     * Checks a legacy override beats a canonical stored value and vice versa.
     */
    @Test
    void preservesOverridePrecedenceAcrossAliases() {
        var stored = Map.of("property.http.request-timeout.value", "PT3M",
                "property.http.request-timeout.description", "Request limit");
        var legacy = Map.of("PROPERTY.REQUEST-TIMEOUT-SECONDS.VALUE", "90");
        var result = HttpTimeoutProperties.canonicalise(HttpTimeoutProperties.overlay(stored, legacy));
        assertEquals("PT1M30S", result.get("property.http.request-timeout.value"));
        assertEquals("Request limit", result.get("property.http.request-timeout.description"));

        var canonical = Map.of("property.http.request-timeout.value", "PT4M");
        result = HttpTimeoutProperties.canonicalise(HttpTimeoutProperties.overlay(
                Map.of("property.download.request-timeout.value", "PT1M"), canonical));
        assertEquals("PT4M", result.get("property.http.request-timeout.value"));
    }

    /**
     * Checks canonical precedence, blank values and validation.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesSelectedValuesOnly() {
        var source = Map.of("property.http.connect-timeout.value", "PT40S",
                "property.connect-timeout-seconds.value", "invalid");
        assertEquals("PT40S", HttpTimeoutProperties.canonicalise(source)
                .get("property.http.connect-timeout.value"));
        assertEquals("", HttpTimeoutProperties.canonicalise(HttpTimeoutProperties.overlay(
                source, Map.of("property.connect-timeout-seconds.value", "")))
                .get("property.http.connect-timeout.value"));
        assertThrows(ConfigurationException.class, () -> HttpTimeoutProperties.canonicalise(
                Map.of("property.connect-timeout-seconds.value", "-1")));
        assertThrows(ConfigurationException.class, () -> HttpTimeoutProperties.canonicalise(
                Map.of("property.http.request-timeout.value", "90")));
    }
}
