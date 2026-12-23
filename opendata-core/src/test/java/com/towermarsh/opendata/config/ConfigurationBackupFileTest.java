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
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests authenticated backup creation and verification using temporary AES
 * keys.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ConfigurationBackupFileTest {

    /** Isolated temporary directory for encrypted backup fixtures. */
    @TempDir
    Path directory;

    /**
     * Checks that complete selected configuration is protected and recoverable,
     * including existing encrypted values and plaintext sensitive plugin
     * values.
     *
     * @throws IOException on test filesystem failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void createsVerifiedEncryptedBackup() throws IOException {
        var codec = codec("key", (byte) 1);
        var snapshot = snapshot("private-plugin-value");
        var target = codec.write(directory.resolve("backup"), snapshot);
        assertEquals(directory.resolve("backup").toAbsolutePath(), target);
        var file = target.resolve(ConfigurationBackupFile.FILE_NAME);
        var text = Files.readString(file);
        assertTrue(text.contains("{aes}"));
        for (var secret : java.util.List.of("private-plugin-value", "existing-ciphertext",
                "demo-server", "private-account", "registry.enabled")) {
            assertFalse(text.contains(secret));
        }
        assertFalse(snapshot.toString().contains("private-plugin-value"));
        codec.verify(target, snapshot);
        assertEquals(snapshot, codec.read(target).snapshot());
        assertThrows(IOException.class, () -> codec.write(target, snapshot));
        assertThrows(ConfigurationException.class, () -> codec.verify(target, snapshot("changed-value")));
    }

    /**
     * Verifies wrong-key and corrupted-payload failures are detected.
     *
     * @throws IOException on test filesystem failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsWrongKeyAndTampering() throws IOException {
        var codec = codec("key", (byte) 1);
        var snapshot = snapshot("private-plugin-value");
        var target = codec.write(directory.resolve("backup"), snapshot);
        var wrong = codec("wrong-key", (byte) 2);
        assertThrows(ConfigurationException.class, () -> wrong.verify(target, snapshot));

        var file = target.resolve(ConfigurationBackupFile.FILE_NAME);
        var values = new java.util.Properties();
        try (var reader = Files.newBufferedReader(file)) {
            values.load(reader);
        }
        var encrypted = values.getProperty("backup.payload");
        var index = AesConfigurationPasswordCipher.ENCRYPTED_PREFIX.length() + 10;
        var replacement = encrypted.charAt(index) == 'A' ? 'B' : 'A';
        values.setProperty("backup.payload", encrypted.substring(0, index)
                + replacement + encrypted.substring(index + 1));
        try (var writer = Files.newBufferedWriter(file)) {
            values.store(writer, null);
        }
        assertThrows(ConfigurationException.class, () -> codec.verify(target, snapshot));
    }

    /**
     * Checks that missing encryption material prevents publication.
     *
     * @throws IOException on test filesystem failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesBackupWithoutKey() throws IOException {
        var codec = new ConfigurationBackupFile(
                new AesConfigurationPasswordCipher(directory.resolve("missing.key")));
        var target = directory.resolve("backup");
        assertThrows(ConfigurationException.class, () -> codec.write(target, snapshot("secret")));
        assertFalse(Files.exists(target));
    }

    /**
     * Checks that a filesystem root cannot be used as a backup destination.
     *
     * @throws IOException if the temporary key cannot be created
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsRootDestination() throws IOException {
        var codec = codec("key", (byte) 1);
        var root = directory.toAbsolutePath().getRoot();
        assertThrows(IOException.class, () -> codec.write(root, snapshot("secret")));
    }

    /**
     * Rejects incomplete or ambiguous authenticated snapshot fields.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMalformedSnapshot() {
        var original = snapshot("private-plugin-value");
        var raw = new java.util.LinkedHashMap<>(original.payload());
        assertEquals(original, ConfigurationBackupDecoder.decode(raw));
        raw.remove("application.encrypted.blank");
        assertThrows(ConfigurationException.class, () -> ConfigurationBackupDecoder.decode(raw));
        raw.put("application.encrypted.blank", "false");
        raw.put("unexpected.field", "value");
        assertThrows(ConfigurationException.class, () -> ConfigurationBackupDecoder.decode(raw));
        raw.remove("unexpected.field");
        raw.put("scope.application", "invalid");
        assertThrows(ConfigurationException.class, () -> ConfigurationBackupDecoder.decode(raw));
    }

    /**
     * Builds an installation-independent cipher fixture.
     *
     * @param name temporary key filename
     * @param fill deterministic test key byte
     * @return backup codec
     * @throws IOException if the key cannot be written
     */
    private ConfigurationBackupFile codec(String name, byte fill) throws IOException {
        var key = new byte[32];
        java.util.Arrays.fill(key, fill);
        var file = Files.writeString(directory.resolve(name), Base64.getEncoder().encodeToString(key));
        return new ConfigurationBackupFile(new AesConfigurationPasswordCipher(file));
    }

    /**
     * Builds a representative raw SQL configuration fixture.
     *
     * @param pluginValue sensitive plugin property
     * @return immutable configuration snapshot
     */
    private static ConfigurationDatabaseSnapshot snapshot(String pluginValue) {
        var descriptor = new PluginDescriptor("test-plugin", "Test", "", "example.Plugin", false, 2);
        return new ConfigurationDatabaseSnapshot("demo-server", "OpenData", true, true,
                Map.of("database.password", new ConfigurationDatabaseSnapshot.StoredProperty("{aes}existing-ciphertext", true),
                        "database.user", new ConfigurationDatabaseSnapshot.StoredProperty("private-account", false),
                        "blank", new ConfigurationDatabaseSnapshot.StoredProperty("", false)),
                Map.of("test-plugin", new ConfigurationDatabaseSnapshot.PluginState(descriptor,
                        Map.of("property.secret.value", pluginValue, "plugin.enabled", "false"))));
    }
}
