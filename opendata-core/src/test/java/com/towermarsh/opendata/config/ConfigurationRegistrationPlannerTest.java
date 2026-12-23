/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests additive seeding, retry behaviour and protected installation identity.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
class ConfigurationRegistrationPlannerTest {

    /** Isolated temporary directory for registration and setup fixtures. */
    @TempDir
    Path directory;

    /**
     * Verifies fresh setup uses release defaults and an explicitly selected AES
     * key.
     *
     * @throws IOException if the fixture key cannot be created
     */
    @Test
    void seedsFromCatalogueWithoutBootstrapOnlyKeys() throws IOException {
        var cipher = cipher();
        var result = ConfigurationRegistrationPlanner.plan(empty(), bootstrap(), List.of(), cipher, true);
        new ConfigurationCatalogue().applicationDefaults().forEach((key, value)
                -> assertEquals(new ConfigurationDatabaseSnapshot.StoredProperty(value, false),
                        result.application().get(key)));
        var password = result.application().get("database.password");
        assertTrue(password.encrypted());
        assertEquals(bootstrap().databasePassword(), cipher.decrypt(password.value()));
        assertFalse(result.application().containsKey("init"));
        assertFalse(result.application().containsKey("security.aes-key-file"));
        assertFalse(ConfigurationRegistrationPlanner.backupScope(empty()).isPresent());
        assertEquals(result, ConfigurationRegistrationPlanner.plan(result, bootstrap(), List.of(), cipher, true));
    }

    /**
     * Verifies an interrupted setup retry preserves customised settings,
     * unknown keys and the original stored ciphertext while inserting only
     * missing defaults.
     *
     * @throws IOException if the fixture key cannot be created
     */
    @Test
    void preservesExistingApplicationValuesOnRetry() throws IOException {
        var cipher = cipher();
        var first = ConfigurationRegistrationPlanner.plan(empty(), bootstrap(), List.of(), cipher, true);
        var stored = new LinkedHashMap<>(first.application());
        stored.put("logging.file-count", new ConfigurationDatabaseSnapshot.StoredProperty("20", false));
        stored.put("local.extension", new ConfigurationDatabaseSnapshot.StoredProperty("", false));
        stored.remove("logging.append");
        var before = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true, stored, Map.of());
        var after = ConfigurationRegistrationPlanner.plan(before, bootstrap(), List.of(), cipher, true);
        assertTrue(after.application().entrySet().containsAll(stored.entrySet()));
        assertEquals("true", after.application().get("logging.append").value());
        assertEquals(before, ConfigurationRegistrationPlanner.backupScope(before).orElseThrow());
    }

    /**
     * Verifies repeated registration cannot modify existing registry metadata
     * or plugin values even if the supplied definition has a different version.
     *
     * @throws IOException if the fixture key cannot be created
     */
    @Test
    void preservesRegisteredPluginAndApplication() throws IOException {
        var cipher = cipher();
        var existing = new PluginDescriptor("example", "Installed", "Local description", "example.Plugin", false, 1);
        var state = new ConfigurationDatabaseSnapshot.PluginState(existing,
                Map.of("plugin.id", "example", "plugin.enabled", "false", "property.custom.value", ""));
        var before = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true,
                Map.of("logging.file-count", new ConfigurationDatabaseSnapshot.StoredProperty("20", false)),
                Map.of("example", state));
        var release = new PluginRegistration(new PluginDescriptor("example", "Release", "", "example.Plugin", true, 2),
                Map.of("plugin.id", "example", "plugin.enabled", "true"));
        assertEquals(before, ConfigurationRegistrationPlanner.plan(before, bootstrap(),
                List.of(release), cipher, false));
        assertThrows(ConfigurationException.class, () -> ConfigurationRegistrationPlanner.plan(before, bootstrap(),
                List.of(new PluginRegistration(new PluginDescriptor("example", "Release", "",
                        "other.Plugin", true, 2), Map.of("plugin.id", "example"))), cipher, false));
    }

    /**
     * Rejects mismatched installation credentials instead of replacing them.
     *
     * @throws IOException if the fixture key cannot be created
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsConflictingBootstrap() throws IOException {
        var cipher = cipher();
        var first = ConfigurationRegistrationPlanner.plan(empty(), bootstrap(), List.of(), cipher, true);
        assertThrows(ConfigurationException.class, () -> ConfigurationRegistrationPlanner.plan(first,
                bootstrap().withDatabasePassword("different-password"), List.of(), cipher, true));
        var different = new ApplicationBootstrapProperties("4.5.0", "jdbc:sqlserver://other",
                "test-user", "test-password", true);
        assertThrows(ConfigurationException.class, () -> ConfigurationRegistrationPlanner.plan(first,
                different, List.of(), cipher, true));
    }

    /**
     * @return empty SQL configuration fixture
     */
    private static ConfigurationDatabaseSnapshot empty() {
        return new ConfigurationDatabaseSnapshot("server", "OpenData", true, true, Map.of(), Map.of());
    }

    /**
     * @return representative non-production bootstrap settings
     */
    private static ApplicationBootstrapProperties bootstrap() {
        return new ApplicationBootstrapProperties("4.5.0", "jdbc:sqlserver://server;databaseName=OpenData",
                "test-user", "test-password", true);
    }

    /**
     * Creates a temporary installation key for deterministic fixture setup.
     *
     * @return AES cipher using the explicit key
     * @throws IOException if the key cannot be written
     */
    private AesConfigurationPasswordCipher cipher() throws IOException {
        var key = Files.writeString(directory.resolve("key"), Base64.getEncoder().encodeToString(new byte[32]));
        return new AesConfigurationPasswordCipher(key);
    }
}
