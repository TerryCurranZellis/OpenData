/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.setup;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.config.AesConfigurationPasswordCipher;
import com.towermarsh.opendata.config.ApplicationBootstrapProperties;
import com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies first-run flag handling and encrypted write-on-success behaviour.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class FirstRunPropertiesTest {

    /** Temporary directory for first-run configuration files. */
    @TempDir
    Path directory;

    /**
     * Ensures no database secret is needed to detect the initialisation switch.
     */
    @Test
    void initialisationGateDoesNotRequireDatabasePassword() throws Exception {
        var file = directory.resolve("config/application.properties");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "init=true\ncustom.value=keep-me\n");
        var loader = new ApplicationBootstrapPropertiesLoader(file,
                getClass().getClassLoader(), new AesConfigurationPasswordCipher(directory.resolve("key")));
        assertTrue(loader.initialisationRequested());
        assertThrows(ConfigurationException.class, () -> loader.load(Map.of()));
    }

    /**
     * A failed setup must never change init to false or create a main-GUI-ready
     * file.
     */
    @Test
    void failedDatabaseInitialisationKeepsInitTrue() throws Exception {
        var file = directory.resolve("retry/application.properties");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "init=true\n");
        var key = directory.resolve("retry/key.txt");
        var loader = new ApplicationBootstrapPropertiesLoader(file,
                getClass().getClassLoader(), new AesConfigurationPasswordCipher(key));
        var resolver = org.mockito.Mockito.mock(
                com.towermarsh.opendata.config.PluginRegistrationResolver.class);
        org.mockito.Mockito.when(resolver.resolveAllPackaged()).thenReturn(java.util.List.of());
        var sql = org.mockito.Mockito.mock(SqlServerInitialiser.class);
        org.mockito.Mockito.doThrow(new IllegalStateException("Simulated SQL connection failure"))
                .when(sql).initialise(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
        var service = new InitialisationService(loader, resolver,
                new com.towermarsh.opendata.config.PluginConfigurationDirectoryScanner(
                        java.util.List.of(directory.resolve("nonexistent"))), sql);
        var request = new InitialisationRequest("localhost", 1433, "OpenData",
                "admin", "not-persisted", "OpenData", "application-password", key, false);
        assertThrows(IllegalStateException.class,
                () -> service.initialise(request, ignored -> {
                }));
        assertTrue(loader.initialisationRequested());
        assertFalse(Files.readString(file).contains("database.password"));
    }

    /**
     * Ensures only the last successful call clears init and writes AES
     * ciphertext.
     */
    @Test
    void completingSetupPreservesOtherSettings() throws Exception {
        var file = directory.resolve("config/application.properties");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "init=true\ncustom.value=keep-me\n");
        var key = directory.resolve("secrets/key.txt");
        InitialisationService.prepareKey(key);
        var cipher = new AesConfigurationPasswordCipher(key);
        var loader = new ApplicationBootstrapPropertiesLoader(file, getClass().getClassLoader(), cipher);
        loader.completeInitialisation(new ApplicationBootstrapProperties(
                "4.0.0", "jdbc:sqlserver://localhost;databaseName=OpenData",
                "OpenData", "secret", true), key);
        assertFalse(loader.initialisationRequested());
        var text = Files.readString(file);
        assertTrue(text.contains("custom.value=keep-me"));
        assertFalse(text.contains("database.password=secret"));
        assertTrue(text.contains("{aes}"));
        assertEquals("secret", loader.load(Map.of()).databasePassword());
    }
}
