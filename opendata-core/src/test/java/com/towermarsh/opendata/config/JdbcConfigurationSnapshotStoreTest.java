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
 * Verifies the guarded additive persistence transaction without a live database.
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
