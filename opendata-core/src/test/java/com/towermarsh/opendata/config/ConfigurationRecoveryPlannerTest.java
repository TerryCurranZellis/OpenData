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
 * Tests same-database application recovery and conservative reset planning.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
class ConfigurationRecoveryPlannerTest {

    /**
     * Restores exact saved values, flags, and absent/present distinctions.
     */
    @Test
    void restoresSavedApplication() {
        var current = snapshot("20");
        var savedValues = new LinkedHashMap<>(snapshot("10").application());
        savedValues.remove("local.extension");
        savedValues.put("local.blank", property(""));
        var saved = new ConfigurationDatabaseSnapshot("server", "OpenData", true, false, savedValues, Map.of());
        var plan = ConfigurationRecoveryPlanner.restore(current, saved, new AesConfigurationPasswordCipher());
        assertTrue(plan.hasChanges());
        assertEquals(saved, plan.after());
        assertTrue(plan.report().contains("  REMOVE local.extension"));
        assertTrue(plan.report().contains("  ADD local.blank"));
        assertFalse(plan.report().toString().contains("private-value"));
        assertFalse(ConfigurationRecoveryPlanner.restore(saved, saved, new AesConfigurationPasswordCipher()).hasChanges());
    }

    /**
     * Rejects unrelated databases, missing scopes, and database routing
     * changes.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesIncompatibleBackup() {
        var current = snapshot("20");
        var cipher = new AesConfigurationPasswordCipher();
        var other = new ConfigurationDatabaseSnapshot("other", "OpenData", true, false,
                current.application(), Map.of());
        assertThrows(ConfigurationException.class, () -> ConfigurationRecoveryPlanner.restore(current, other, cipher));
        var missing = new ConfigurationDatabaseSnapshot("server", "OpenData", false, false, Map.of(), Map.of());
        assertThrows(ConfigurationException.class, () -> ConfigurationRecoveryPlanner.restore(current, missing, cipher));
        var values = new LinkedHashMap<>(current.application());
        values.put("database.url", property("jdbc:sqlserver://other"));
        var redirected = new ConfigurationDatabaseSnapshot("server", "OpenData", true, false, values, Map.of());
        assertThrows(ConfigurationException.class, () -> ConfigurationRecoveryPlanner.restore(current, redirected, cipher));
    }

    /**
     * Resets supported installed operational values, not unknown keys or
     * credentials.
     */
    @Test
    void resetsOperationalValuesOnly() {
        var current = snapshot("20");
        var plan = ConfigurationRecoveryPlanner.reset(current);
        assertTrue(plan.hasChanges());
        var values = plan.after().application();
        assertEquals(property("10"), values.get("logging.file-count"));
        assertEquals(current.application().get("database.user"), values.get("database.user"));
        assertEquals(current.application().get("database.password"), values.get("database.password"));
        assertEquals(current.application().get("local.extension"), values.get("local.extension"));
        assertFalse(values.containsKey("logging.append"));
        assertFalse(ConfigurationRecoveryPlanner.reset(plan.after()).hasChanges());
    }

    /**
     * Creates a representative installed application snapshot.
     *
     * @param count log file count
     * @return snapshot
     */
    private static ConfigurationDatabaseSnapshot snapshot(String count) {
        var values = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.StoredProperty>();
        new ConfigurationCatalogue().applicationDefaults().forEach((key, value) -> values.put(key, property(value)));
        values.remove("logging.append");
        values.put("logging.file-count", property(count));
        values.put("database.url", property("jdbc:sqlserver://server;databaseName=OpenData"));
        values.put("database.user", property("test-user"));
        values.put("database.password", property(""));
        values.put("local.extension", property("private-value"));
        return new ConfigurationDatabaseSnapshot("server", "OpenData", true, false, values, Map.of());
    }

    /**
     * Creates a non-encrypted test property.
     *
     * @param value raw value
     * @return stored property
     */
    private static ConfigurationDatabaseSnapshot.StoredProperty property(String value) {
        return new ConfigurationDatabaseSnapshot.StoredProperty(value, false);
    }
}
