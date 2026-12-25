/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests bootstrap property loading and encrypted password persistence.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ApplicationBootstrapPropertiesLoaderTest {

    /** Isolated temporary directory for writable bootstrap configuration. */
    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation stores encrypted password and loads
     * plain text value.
     *
     * @throws Exception if stores encrypted password and loads plain text value
     * fails
     */
    @Test
    void storesEncryptedPasswordAndLoadsPlainTextValue() throws Exception {
        ConfigurationPasswordCipher cipher = new ConfigurationPasswordCipher() {
            /** {@inheritDoc} */
            @Override
            public String encrypt(String plainText) {
                return plainText.isBlank()
                        ? plainText
                        : "{enc}" + Base64.getEncoder().encodeToString(plainText.getBytes());
            }

            /** {@inheritDoc} */
            @Override
            public String decrypt(String storedValue) {
                return storedValue.startsWith("{enc}")
                        ? new String(Base64.getDecoder().decode(storedValue.substring(5)))
                        : storedValue;
            }

            /** {@inheritDoc} */
            @Override
            public boolean isEncrypted(String storedValue) {
                return storedValue != null && storedValue.startsWith("{enc}");
            }
        };
        var propertiesFile = temporaryDirectory.resolve("config/application.properties");
        var loader = new ApplicationBootstrapPropertiesLoader(
                propertiesFile,
                Thread.currentThread().getContextClassLoader(),
                cipher);
        var bootstrap = new ApplicationBootstrapProperties(
                "2.1.0",
                "jdbc:sqlserver://localhost;databaseName=OpenData",
                "OpenData",
                "secret-value",
                true);

        loader.store(bootstrap);

        var storedText = Files.readString(propertiesFile);
        assertFalse(storedText.contains("secret-value"));
        assertTrue(storedText.contains("{enc}"));

        var loaded = loader.load(Map.of());
        assertTrue(loaded.useDatabaseProperties());
        org.junit.jupiter.api.Assertions.assertEquals("secret-value", loaded.databasePassword());
    }
}
