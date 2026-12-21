/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests phase-two comparison and secret masking without JavaFX or SQL Server.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ConfigurationManagementComparisonTest {

    /**
     * Existing blank values remain distinct from absent properties.
     */
    @Test
    void preservesBlankAndCustomisedValues() {
        var rows = ConfigurationManagementComparison.compare(
                Map.of("property.start-date.value", "", "property.http.request-timeout.value", "PT90S",
                        "property.legacy.value", "old"),
                Map.of("property.start-date.value", "2000-01-01",
                        "property.start-date.type", "DATE",
                        "property.start-date.description", "Start date",
                        "property.http.request-timeout.value", "PT60S",
                        "property.http.retry.max-attempts.value", "6"), false);
        assertEquals("", row(rows, "property.start-date.value").current());
        assertEquals("Customised", row(rows, "property.start-date.value").status());
        assertEquals("DATE", row(rows, "property.start-date.value").type());
        assertEquals("Start date", row(rows, "property.start-date.value").description());
        assertEquals("PT90S", row(rows, "property.http.request-timeout.value").current());
        assertEquals("Catalogue only", row(rows, "property.http.retry.max-attempts.value").status());
        assertEquals("Installed only", row(rows, "property.legacy.value").status());
        assertFalse(rows.stream().anyMatch(item -> item.property().endsWith(".description")));
    }

    /**
     * A sensitivity declaration in either source protects both values.
     */
    @Test
    void protectsBothSidesOfSensitiveComparison() {
        var rows = ConfigurationManagementComparison.compare(Map.of(
                "property.api.value", "private-one", "property.api.sensitive", "true",
                "endpoint.source.header.authorization", "Bearer private-two",
                "endpoint.source.url", "https://example.test/path?key=private-three",
                "property.unknown.value", "private-four"),
                Map.of("property.api.value", "private-five",
                        "property.api.sensitive", "false"), false);
        var protectedRow = row(rows, "property.api.value");
        assertEquals("Protected", protectedRow.status());
        assertEquals("********", protectedRow.current());
        assertEquals("********", protectedRow.defaultValue());
        assertFalse(rows.toString().contains("private-"));
    }

    /**
     * Database credentials, connection URLs and unknown values are hidden.
     */
    @Test
    void protectsApplicationSettings() {
        var rows = ConfigurationManagementComparison.compare(Map.of(
                "database.password", "{enc}ciphertext",
                "database.url", "jdbc:sqlserver://localhost;password=private",
                "logging.file-count", "20",
                "unrecognised.setting", "private-value"),
                Map.of("logging.file-count", "10"), true);
        assertEquals("20", row(rows, "logging.file-count").current());
        assertEquals("Customised", row(rows, "logging.file-count").status());
        assertFalse(rows.toString().contains("private"));
        assertFalse(rows.toString().contains("ciphertext"));
        assertTrue(rows.stream().anyMatch(item -> item.current().equals("********")));
    }

    /**
     * Cipher markers and SQL encryption flags mask both sides, regardless of
     * key name.
     */
    @Test
    void masksCiphertextAndEncryptedFlags() {
        var rows = ConfigurationManagementComparison.compare(
                Map.of("logging.file-count", "{aes}private-ciphertext", "logging.directory", "private-path"),
                Map.of("logging.file-count", "10", "logging.directory", "logs"), true,
                java.util.Set.of("logging.directory"));
        assertEquals("Protected", row(rows, "logging.file-count").status());
        assertEquals("********", row(rows, "logging.file-count").current());
        assertEquals("********", row(rows, "logging.directory").defaultValue());
        assertFalse(rows.toString().contains("private-"));
    }

    /**
     * Finds one comparison row by its property key.
     *
     * @param rows comparison rows
     * @param key property key
     * @return matching row
     */
    private static ConfigurationManagementSnapshot.Row row(
            List<ConfigurationManagementSnapshot.Row> rows, String key) {
        return rows.stream().filter(item -> item.property().equals(key)).findFirst().orElseThrow();
    }
}
