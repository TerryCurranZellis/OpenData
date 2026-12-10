/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies guarded configuration persistence and recovery without a live database.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
@ExtendWith(MockitoExtension.class)
class JdbcConfigurationSnapshotStoreTest {

    @TempDir
    Path directory;
    @Mock private DatabaseResourceManager database;
    @Mock private Connection connection;
    @Mock private PreparedStatement identity;
    @Mock private PreparedStatement read;
    @Mock private PreparedStatement insert;
    @Mock private PreparedStatement recoveryDelete;
    @Mock private PreparedStatement recoveryInsert;
    @Mock private PreparedStatement recoveryUpdate;
    @Mock private ResultSet identityRows;
    @Mock private ResultSet propertyRows;

    /**
     * Checks a verified matching snapshot permits an absent default insertion.
     *
     * @throws Exception on fixture or transaction failure
     */
    @Test
    void commitsVerifiedAddition() throws Exception {
        mockRead("20");
        when(connection.prepareStatement(contains("INSERT INTO core.application_property"))).thenReturn(insert);
        var expected = snapshot("20");
        var codec = codec();
        var backup = codec.write(directory.resolve("backup"), expected);
        new JdbcConfigurationSnapshotStore(database).insertMissing(expected, additions(), Map.of(), backup, codec);
        verify(insert).setString(1, "logging.append");
        verify(insert).setString(2, "true");
        verify(insert).executeBatch();
        verify(connection).commit();
        verify(connection).setAutoCommit(true);
        verify(connection, never()).rollback();
    }

    /**
     * Checks concurrent changes prevent any insertion even with a valid backup.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsStaleSnapshot() throws Exception {
        mockRead("30");
        var expected = snapshot("20");
        var codec = codec();
        var backup = codec.write(directory.resolve("backup"), expected);
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .insertMissing(expected, additions(), Map.of(), backup, codec));
        verify(connection, never()).prepareStatement(contains("INSERT INTO"));
        verify(connection, never()).commit();
        verify(connection).rollback();
    }

    /**
     * Checks a missing backup prevents any database mutation.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesWriteWithoutBackup() throws Exception {
        mockRead("20");
        var codec = codec();
        assertThrows(IOException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .insertMissing(snapshot("20"), additions(), Map.of(), directory.resolve("missing"), codec));
        verify(connection, never()).prepareStatement(contains("INSERT INTO"));
        verify(connection, never()).commit();
        verify(connection).rollback();
    }

    /**
     * Checks a batch write failure rolls back rather than committing partial changes.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rollsBackFailedInsert() throws Exception {
        mockRead("20");
        when(connection.prepareStatement(contains("INSERT INTO core.application_property"))).thenReturn(insert);
        when(insert.executeBatch()).thenThrow(new SQLException("simulated failure"));
        var expected = snapshot("20");
        var codec = codec();
        var backup = codec.write(directory.resolve("backup"), expected);
        assertThrows(DatabaseAccessException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .insertMissing(expected, additions(), Map.of(), backup, codec));
        verify(connection).rollback();
        verify(connection, never()).commit();
        verify(connection).setAutoCommit(true);
    }

    /**
     * Checks an existing property cannot be changed by the additive primitive.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesReplacement() throws Exception {
        mockRead("20");
        var expected = snapshot("20");
        var codec = codec();
        var backup = codec.write(directory.resolve("backup"), expected);
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .insertMissing(expected, Map.of("logging.file-count", "10"), Map.of(), backup, codec));
        verify(connection, never()).prepareStatement(contains("INSERT INTO"));
        verify(connection).rollback();
    }

    /**
     * Verifies the live synchronisation transaction rejects a stale captured state
     * before attempting backup verification or any write.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsStaleSynchronisationPlan() throws Exception {
        mockRead("30");
        var plan = new ConfigurationSynchronisationPlan(snapshot("20"), additions(), Map.of(),
                java.util.List.of("ADD logging.append"));
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .synchronise(plan, directory.resolve("missing"), codec()));
        verify(connection, never()).prepareStatement(contains("INSERT INTO"));
        verify(connection, never()).commit();
        verify(connection).rollback();
    }

    /**
     * Verifies a matching synchronisation snapshot still requires a verified backup.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesSynchronisationWithoutBackup() throws Exception {
        mockRead("20");
        var plan = new ConfigurationSynchronisationPlan(snapshot("20"), additions(), Map.of(),
                java.util.List.of("ADD logging.append"));
        assertThrows(IOException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .synchronise(plan, directory.resolve("missing"), codec()));
        verify(connection, never()).prepareStatement(contains("INSERT INTO"));
        verify(connection, never()).commit();
        verify(connection).rollback();
    }

    /**
     * Verifies the full synchronisation transaction commits missing defaults.
     *
     * @throws Exception on fixture or transaction failure
     */
    @Test
    void commitsSynchronisationPlan() throws Exception {
        var expected = mockCompleteApplication();
        var plan = ConfigurationSynchronisationPlanner.plan(expected);
        var codec = codec();
        var backup = codec.write(directory.resolve("sync-backup"), expected);
        when(connection.prepareStatement(contains("INSERT INTO core.application_property"))).thenReturn(insert);
        new JdbcConfigurationSnapshotStore(database).synchronise(plan, backup, codec);
        verify(insert).setString(1, "logging.append");
        verify(insert).setString(2, "true");
        verify(insert).executeBatch();
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    /**
     * Verifies the synchronisation transaction rolls back a failed insertion.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rollsBackFailedSynchronisation() throws Exception {
        var expected = mockCompleteApplication();
        var plan = ConfigurationSynchronisationPlanner.plan(expected);
        var codec = codec();
        var backup = codec.write(directory.resolve("sync-backup"), expected);
        when(connection.prepareStatement(contains("INSERT INTO core.application_property"))).thenReturn(insert);
        when(insert.executeBatch()).thenThrow(new SQLException("simulated failure"));
        assertThrows(DatabaseAccessException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .synchronise(plan, backup, codec));
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    /**
     * Verifies ordinary editing updates only the intended existing property.
     *
     * @throws Exception on fixture or transaction failure
     */
    @Test
    void commitsOrdinaryEdit() throws Exception {
        var expected = mockCompleteApplication();
        var codec = codec();
        var backup = codec.write(directory.resolve("edit-backup"), expected);
        when(connection.prepareStatement(contains("UPDATE core.application_property"))).thenReturn(insert);
        when(insert.executeUpdate()).thenReturn(1);
        new JdbcConfigurationSnapshotStore(database).applyEdits(expected, "application",
                Map.of("logging.file-count", "30"), backup, codec);
        verify(insert).setString(1, "30");
        verify(insert).setString(2, "logging.file-count");
        verify(insert).executeUpdate();
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    /**
     * Checks a failed ordinary edit rolls back all pending changes.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rollsBackOrdinaryEdit() throws Exception {
        var expected = mockCompleteApplication();
        var codec = codec();
        var backup = codec.write(directory.resolve("edit-backup"), expected);
        when(connection.prepareStatement(contains("UPDATE core.application_property"))).thenReturn(insert);
        when(insert.executeUpdate()).thenThrow(new SQLException("simulated failure"));
        assertThrows(DatabaseAccessException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .applyEdits(expected, "application", Map.of("logging.file-count", "30"), backup, codec));
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    /**
     * Checks a stale edit cannot write, even when a backup exists.
     *
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsStaleEdit() throws Exception {
        mockRead("30");
        var expected = snapshot("20");
        var codec = codec();
        var backup = codec.write(directory.resolve("edit-backup"), expected);
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .applyEdits(expected, "application", Map.of("logging.file-count", "40"), backup, codec));
        verify(connection, never()).prepareStatement(contains("UPDATE core.application_property"));
        verify(connection).rollback();
    }

    /**
     * Verifies reset commits an existing operational replacement under locks.
     * @throws Exception on fixture or transaction failure
     */
    @Test
    void commitsRecoveryReset() throws Exception {
        var expected = mockCompleteApplication();
        var plan = ConfigurationRecoveryPlanner.reset(expected);
        var codec = codec();
        var backup = codec.write(directory.resolve("reset-backup"), expected);
        mockRecoveryStatements();
        when(recoveryUpdate.executeUpdate()).thenReturn(1);
        new JdbcConfigurationSnapshotStore(database).recover(plan, backup, codec, new AesConfigurationPasswordCipher());
        verify(recoveryUpdate).setString(1, "10");
        verify(recoveryUpdate).setBoolean(2, false);
        verify(recoveryUpdate).setString(3, "logging.file-count");
        verify(recoveryUpdate).executeUpdate();
        verify(recoveryDelete, never()).executeUpdate();
        verify(recoveryInsert, never()).executeUpdate();
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    /**
     * Checks recovery rollback after an existing-row update fails.
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rollsBackRecovery() throws Exception {
        var expected = mockCompleteApplication();
        var plan = ConfigurationRecoveryPlanner.reset(expected);
        var codec = codec();
        var backup = codec.write(directory.resolve("reset-backup"), expected);
        mockRecoveryStatements();
        when(recoveryUpdate.executeUpdate()).thenThrow(new SQLException("simulated failure"));
        assertThrows(DatabaseAccessException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .recover(plan, backup, codec, new AesConfigurationPasswordCipher()));
        verify(recoveryDelete, never()).executeUpdate();
        verify(recoveryInsert, never()).executeUpdate();
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    /**
     * Checks recovery refuses a stale destination before any SQL updates.
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void refusesStaleRecovery() throws Exception {
        mockRead("30");
        var expected = snapshot("20");
        var plan = new ConfigurationRecoveryPlan(expected, snapshot("10"), "restore", java.util.List.of());
        var codec = codec();
        var backup = codec.write(directory.resolve("restore-backup"), expected);
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .recover(plan, backup, codec, new AesConfigurationPasswordCipher()));
        verify(connection, never()).prepareStatement(contains("UPDATE core.application_property"));
        verify(connection).rollback();
    }

    /**
     * Provides distinct statement mocks for the recovery transaction. All three
     * statements are prepared eagerly even when only updates are needed.
     *
     * @throws SQLException if statement preparation fails
     */
    private void mockRecoveryStatements() throws SQLException {
        // doReturn avoids evaluating other strict stubs for the same JDBC method.
        org.mockito.Mockito.doReturn(recoveryDelete).when(connection)
                .prepareStatement(contains("DELETE FROM core.application_property"));
        org.mockito.Mockito.doReturn(recoveryInsert).when(connection)
                .prepareStatement(contains("INSERT INTO core.application_property"));
        org.mockito.Mockito.doReturn(recoveryUpdate).when(connection)
                .prepareStatement(contains("UPDATE core.application_property"));
    }

    /**
     * Checks insert-only registration refuses a proposal that replaces a stored value.
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsRegistrationReplacement() throws Exception {
        mockRead("20");
        mockEmptyRegistry();
        var expected = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true,
                snapshot("20").application(), Map.of());
        var replacement = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true,
                snapshot("10").application(), Map.of());
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .registerNew(expected, replacement, java.util.Optional.empty(), codec()));
        verify(connection, never()).prepareStatement(contains("UPDATE core.application_property"));
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    /**
     * Checks registration cannot insert into an existing installation without
     * its matching encrypted pre-change backup.
     * @throws Exception on fixture failure
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void registrationRequiresPreChangeBackup() throws Exception {
        mockRead("20");
        mockEmptyRegistry();
        var expected = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true,
                snapshot("20").application(), Map.of());
        var values = new java.util.LinkedHashMap<>(expected.application());
        values.put("logging.append", new ConfigurationDatabaseSnapshot.StoredProperty("true", false));
        var proposed = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true, values, Map.of());
        assertThrows(ConfigurationException.class, () -> new JdbcConfigurationSnapshotStore(database)
                .registerNew(expected, proposed, java.util.Optional.empty(), codec()));
        verify(connection, never()).prepareStatement(contains("INSERT INTO core.application_property"));
        verify(connection).rollback();
    }

    /**
     * Checks a backed-up additive registration commits only the missing row.
     * @throws Exception on fixture or transaction failure
     */
    @Test
    void commitsBackedUpRegistration() throws Exception {
        mockRead("20");
        mockEmptyRegistry();
        var expected = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true,
                snapshot("20").application(), Map.of());
        var values = new java.util.LinkedHashMap<>(expected.application());
        values.put("logging.append", new ConfigurationDatabaseSnapshot.StoredProperty("true", false));
        var proposed = new ConfigurationDatabaseSnapshot("server", "OpenData", true, true, values, Map.of());
        var codec = codec();
        var backup = codec.write(directory.resolve("registration-before"), expected);
        mockRecoveryStatements();
        when(recoveryInsert.executeUpdate()).thenReturn(1);
        new JdbcConfigurationSnapshotStore(database).registerNew(expected, proposed,
                java.util.Optional.of(backup), codec);
        verify(recoveryInsert).setString(1, "logging.append");
        verify(recoveryInsert).setString(2, "true");
        verify(recoveryInsert).setBoolean(3, false);
        verify(recoveryDelete, never()).executeUpdate();
        verify(recoveryUpdate, never()).executeUpdate();
        verify(connection).commit();
    }

    /**
     * Mocks the locked registry lookup with no installed plugins.
     * @throws SQLException on mock setup failure
     */
    private void mockEmptyRegistry() throws SQLException {
        var registry = org.mockito.Mockito.mock(PreparedStatement.class);
        var rows = org.mockito.Mockito.mock(ResultSet.class);
        org.mockito.Mockito.doReturn(registry).when(connection)
                .prepareStatement(contains("plugin_registry WITH (UPDLOCK, HOLDLOCK)"));
        when(registry.executeQuery()).thenReturn(rows);
    }

    /**
     * Mocks a complete application snapshot missing just one release default.
     *
     * @return raw snapshot represented by the mock rows
     * @throws SQLException on mock setup failure
     */
    private ConfigurationDatabaseSnapshot mockCompleteApplication() throws SQLException {
        var values = new java.util.LinkedHashMap<>(new ConfigurationCatalogue().applicationDefaults());
        values.remove("logging.append");
        values.put("database.url", "jdbc:sqlserver://test-server;databaseName=OpenData");
        values.put("database.user", "test-user");
        values.put("database.password", "");
        values.put("logging.file-count", "20");
        var rows = values.entrySet().stream().toList();
        var cursor = new java.util.concurrent.atomic.AtomicInteger(-1);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement(contains("SERVERPROPERTY"))).thenReturn(identity);
        when(identity.executeQuery()).thenReturn(identityRows);
        when(identityRows.next()).thenReturn(true);
        when(identityRows.getString(1)).thenReturn("server");
        when(identityRows.getString(2)).thenReturn("OpenData");
        when(connection.prepareStatement(contains("application_property WITH (UPDLOCK, HOLDLOCK)"))).thenReturn(read);
        when(read.executeQuery()).thenReturn(propertyRows);
        when(propertyRows.next()).thenAnswer(invocation -> cursor.incrementAndGet() < rows.size());
        when(propertyRows.getString(1)).thenAnswer(invocation -> rows.get(cursor.get()).getKey());
        when(propertyRows.getString(2)).thenAnswer(invocation -> rows.get(cursor.get()).getValue());
        var stored = new java.util.LinkedHashMap<String, ConfigurationDatabaseSnapshot.StoredProperty>();
        values.forEach((key, value) -> stored.put(key, new ConfigurationDatabaseSnapshot.StoredProperty(value, false)));
        return new ConfigurationDatabaseSnapshot("server", "OpenData", true, false, stored, Map.of());
    }

    /**
     * Configures a locked application-only read.
     *
     * @param fileCount current installed file count
     * @throws SQLException on mock setup failure
     */
    private void mockRead(String fileCount) throws SQLException {
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement(contains("SERVERPROPERTY"))).thenReturn(identity);
        when(identity.executeQuery()).thenReturn(identityRows);
        when(identityRows.next()).thenReturn(true);
        when(identityRows.getString(1)).thenReturn("server");
        when(identityRows.getString(2)).thenReturn("OpenData");
        when(connection.prepareStatement(contains("application_property WITH (UPDLOCK, HOLDLOCK)"))).thenReturn(read);
        when(read.executeQuery()).thenReturn(propertyRows);
        when(propertyRows.next()).thenReturn(true, false);
        when(propertyRows.getString(1)).thenReturn("logging.file-count");
        when(propertyRows.getString(2)).thenReturn(fileCount);
    }

    /**
     * Creates a matching application-only snapshot.
     *
     * @param fileCount captured file count
     * @return captured state
     */
    private static ConfigurationDatabaseSnapshot snapshot(String fileCount) {
        return new ConfigurationDatabaseSnapshot("server", "OpenData", true, false,
                Map.of("logging.file-count", new ConfigurationDatabaseSnapshot.StoredProperty(fileCount, false)),
                Map.of());
    }

    /**
     * Supplies one absent release default.
     *
     * @return proposed addition
     */
    private static Map<String, String> additions() {
        return Map.of("logging.append", "true");
    }

    /**
     * Creates a codec backed by a temporary test key.
     *
     * @return authenticated backup codec
     * @throws IOException on fixture creation failure
     */
    private ConfigurationBackupFile codec() throws IOException {
        var key = Files.writeString(directory.resolve("key"),
                Base64.getEncoder().encodeToString(new byte[32]));
        return new ConfigurationBackupFile(new AesConfigurationPasswordCipher(key));
    }
}
