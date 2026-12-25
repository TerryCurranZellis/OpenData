/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Exercises the setup retry backup boundary using actual AES files and mocked
 * read-only SQL snapshots.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
class ConfigurationRegistrationServiceTest {

    /** Isolated temporary directory for bootstrap and verified backup fixtures. */
    @TempDir
    Path directory;

    /**
     * Verifies a setup retry publishes an authenticated initial snapshot before
     * the caller can complete the bootstrap.
     *
     * @throws Exception on fixture or backup failure
     */
    @Test
    void publishesInitialBackupBeforeBootstrapCompletion() throws Exception {
        var cipher = cipher();
        var loader = loader(cipher);
        var bootstrap = bootstrap();
        var snapshot = snapshot(cipher, bootstrap);
        var messages = new ArrayList<String>();
        new ConfigurationRegistrationService(database(snapshot), loader, cipher).initialise(
                bootstrap, List.of(), pending -> {
            throw new AssertionError("No DDL on a retry");
        }, messages::add);
        assertTrue(loader.initialisationRequested());
        Path backup;
        try (var paths = Files.list(directory.resolve("backups"))) {
            var entries = paths.toList();
            assertEquals(1, entries.size());
            backup = entries.getFirst();
        }
        assertTrue(backup.getFileName().toString().startsWith("opendata-initial-"));
        assertEquals(snapshot, new ConfigurationBackupFile(cipher).read(backup).snapshot());
        assertTrue(messages.stream().anyMatch(message -> message.startsWith("Verified initial configuration backup:")));
        loader.completeInitialisation(bootstrap, directory.resolve("key"));
        assertFalse(loader.initialisationRequested());
    }

    /**
     * Verifies a failed initial backup cannot clear the first-run marker.
     *
     * @throws Exception on fixture creation failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void failedInitialBackupLeavesInitTrue() throws Exception {
        var cipher = cipher();
        var loader = loader(cipher);
        var bootstrap = bootstrap();
        var snapshot = snapshot(cipher, bootstrap);
        Files.writeString(directory.resolve("backups"), "not a directory");
        var service = new ConfigurationRegistrationService(database(snapshot), loader, cipher);
        assertThrows(IOException.class, () -> service.initialise(bootstrap, List.of(),
                pending -> {
                    throw new AssertionError("No DDL on a retry");
                }, message -> {
                }));
        assertTrue(loader.initialisationRequested());
    }

    /**
     * Supplies a complete already-seeded installation on every snapshot read.
     *
     * @param snapshot persisted fixture
     * @return read-only mocked resource manager
     * @throws SQLException on mock setup failure
     */
    private static DatabaseResourceManager database(ConfigurationDatabaseSnapshot snapshot) throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var identity = mock(PreparedStatement.class);
        var identityRows = mock(ResultSet.class);
        var application = mock(PreparedStatement.class);
        var rows = mock(ResultSet.class);
        var registry = mock(PreparedStatement.class);
        var registryRows = mock(ResultSet.class);
        var values = snapshot.application().entrySet().stream().toList();
        var cursor = new AtomicInteger(-1);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        doReturn(identity).when(connection).prepareStatement(contains("SERVERPROPERTY"));
        doReturn(application).when(connection).prepareStatement(contains("application_property WITH (UPDLOCK, HOLDLOCK)"));
        doReturn(registry).when(connection).prepareStatement(contains("plugin_registry WITH (UPDLOCK, HOLDLOCK)"));
        when(identity.executeQuery()).thenReturn(identityRows);
        when(identityRows.next()).thenReturn(true);
        when(identityRows.getNString(1)).thenReturn(snapshot.server());
        when(identityRows.getNString(2)).thenReturn(snapshot.database());
        when(application.executeQuery()).thenAnswer(invocation -> {
            cursor.set(-1);
            return rows;
        });
        when(rows.next()).thenAnswer(invocation -> cursor.incrementAndGet() < values.size());
        when(rows.getString(1)).thenAnswer(invocation -> values.get(cursor.get()).getKey());
        when(rows.getNString(2)).thenAnswer(invocation -> values.get(cursor.get()).getValue().value());
        when(rows.getBoolean(3)).thenAnswer(invocation -> values.get(cursor.get()).getValue().encrypted());
        when(registry.executeQuery()).thenReturn(registryRows);
        return database;
    }

    /**
     * Produces a seeded snapshot using the actual catalogue and explicit AES
     * key.
     *
     * @param cipher installation cipher
     * @param bootstrap installation connection
     * @return seeded installation fixture
     */
    private static ConfigurationDatabaseSnapshot snapshot(ConfigurationPasswordCipher cipher,
            ApplicationBootstrapProperties bootstrap) {
        return ConfigurationRegistrationPlanner.plan(new ConfigurationDatabaseSnapshot(
                "server", "OpenData", true, true, Map.of(), Map.of()), bootstrap, List.of(), cipher, true);
    }

    /**
     * Creates a writable test bootstrap with the first-run marker.
     *
     * @param cipher installation cipher
     * @return bootstrap loader
     * @throws IOException on fixture creation failure
     */
    private ApplicationBootstrapPropertiesLoader loader(ConfigurationPasswordCipher cipher) throws IOException {
        var file = Files.writeString(directory.resolve("application.properties"), "init=true\n");
        return new ApplicationBootstrapPropertiesLoader(file, getClass().getClassLoader(), cipher);
    }

    /**
     * Creates an isolated AES key.
     *
     * @return explicit cipher
     * @throws IOException on key creation failure
     */
    private AesConfigurationPasswordCipher cipher() throws IOException {
        var key = Files.writeString(directory.resolve("key"), Base64.getEncoder().encodeToString(new byte[32]));
        return new AesConfigurationPasswordCipher(key);
    }

    /**
     * @return non-production bootstrap settings
     */
    private static ApplicationBootstrapProperties bootstrap() {
        return new ApplicationBootstrapProperties("4.5.0", "jdbc:sqlserver://server;databaseName=OpenData",
                "test-user", "test-password", true);
    }
}
