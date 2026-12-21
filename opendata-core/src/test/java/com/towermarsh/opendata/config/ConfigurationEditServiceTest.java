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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests ordinary application editing without SQL Server or JavaFX.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
class ConfigurationEditServiceTest {

    /**
     * Only existing allowlisted values matching the displayed baseline are
     * eligible.
     */
    @Test
    void limitsEditableProperties() {
        var session = session();
        assertTrue(session.canEdit("application", "logging.file-count", "10"));
        assertFalse(session.canEdit("application", "logging.file-count", "11"));
        assertFalse(session.canEdit("application", "database.password", ""));
        assertFalse(session.canEdit("application", "database.url", "jdbc:sqlserver://test"));
        assertFalse(session.canEdit("effective", "logging.file-count", "10"));
        assertFalse(session.canEdit("application", "logging.append", "true"));
        assertEquals("INTEGER", session.type("application", "logging.file-count"));
    }

    /**
     * Checks that only changed values are returned, without modifying the
     * baseline.
     */
    @Test
    void validatesChangedValues() {
        var session = session();
        assertEquals(Map.of("logging.file-count", "20"), ConfigurationEditService.validate(
                session, "application", Map.of("logging.file-count", " 20 ", "logging.directory", "logs")));
        assertTrue(session.canEdit("application", "logging.file-count", "10"));
        assertTrue(ConfigurationEditService.validate(session, "application",
                Map.of("logging.file-count", "10")).isEmpty());
    }

    /**
     * Invalid formats, coupled pool sizes, missing keys and credential markers
     * are rejected.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidOrProtectedChanges() {
        var session = session();
        for (var changes : java.util.List.of(Map.of("logging.file-count", "abc"),
                Map.of("logging.file-count", ""),
                Map.of("database.pool.max-total", "1"),
                Map.of("database.password", "new-password"),
                Map.of("logging.append", "false"),
                Map.of("logging.directory", "password=secret"))) {
            assertThrows(ConfigurationException.class,
                    () -> ConfigurationEditService.validate(session, "application", changes));
        }
        assertFalse(session.acceptsOrdinaryValue("{aes}ciphertext"));
    }

    /**
     * Creates a complete application configuration with one absent release key.
     *
     * @return representative editing session
     */
    private static ConfigurationEditSession session() {
        var values = new LinkedHashMap<>(new ConfigurationCatalogue().applicationDefaults());
        values.put("database.url", "jdbc:sqlserver://test");
        values.put("database.user", "test-user");
        values.put("database.password", "");
        values.remove("logging.append");
        var stored = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.StoredProperty>();
        values.forEach((key, value) -> stored.put(key, new ConfigurationDatabaseSnapshot.StoredProperty(value, false)));
        return new ConfigurationEditSession(new ConfigurationDatabaseSnapshot(
                "server", "OpenData", true, false, stored, Map.of()));
    }
}
