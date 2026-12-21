/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests masking of sensitive values before they reach JavaFX dialogs.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ConfigurationDisplayMaskerTest {

    /**
     * Verifies that the implementation masks value when plugin definition marks
     * property sensitive.
     */
    @Test
    void masksValueWhenPluginDefinitionMarksPropertySensitive() {
        var values = Map.of(
                "property.api.value", "super-secret-value",
                "property.api.sensitive", "true",
                "property.api.description", "API credential");

        var entries = ConfigurationDisplayMasker.entries(values);

        assertEquals(ConfigurationDisplayMasker.MASKED_VALUE,
                value(entries, "property.api.value"));
        assertEquals("true", value(entries, "property.api.sensitive"));
    }

    /**
     * Verifies that the implementation masks conventional secret property names
     * but not ordinary key names.
     */
    @Test
    void masksConventionalSecretPropertyNamesButNotOrdinaryKeyNames() {
        var values = Map.of(
                "service.token", "abc",
                "property.location-key.value", "home",
                "database.password", "password");

        assertTrue(ConfigurationDisplayMasker.shouldMask("service.token", values));
        assertTrue(ConfigurationDisplayMasker.shouldMask("database.password", values));
        assertFalse(ConfigurationDisplayMasker.shouldMask(
                "property.location-key.value", values));
    }

    /**
     * Masks embedded credentials, ciphertext and account-specific values in
     * details.
     */
    @Test
    void masksRecognisedSecretsInDetails() {
        var rows = ConfigurationDisplayMasker.entries(Map.of(
                "property.location-name.value", "{aes}private-ciphertext",
                "property.account.number.value", "private-account",
                "endpoint.source.header.custom", "private-header",
                "property.some-url.value", "https://example.test/?key=private-key"));
        assertTrue(rows.stream().allMatch(entry -> "********".equals(entry.value())));
    }

    /**
     * Value.
     *
     * @param entries entries
     * @param property property
     * @return result of value
     */
    private static String value(
            List<ConfigurationDisplayEntry> entries,
            String property) {
        return entries.stream()
                .filter(entry -> entry.property().equals(property))
                .findFirst()
                .orElseThrow()
                .value();
    }
}
