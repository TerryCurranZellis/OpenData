/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.exception.ImportException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies safe SQL construction and stable column binding without a live
 * database.
 *
 * @author Terry Curran
 * @since 4.3.0
 * @version 4.6.0
 */
class SqlServerRepositoryTest {

    /**
     * Verifies that the implementation quotes identifiers and binds fields in
     * first record order.
     *
     * @throws Exception if quotes identifiers and binds fields in first record
     * order fails
     */
    @Test
    void quotesIdentifiersAndBindsFieldsInFirstRecordOrder() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeBatch()).thenReturn(new int[]{1, Statement.SUCCESS_NO_INFO});

        var first = new LinkedHashMap<String, String>();
        first.put("id", "1");
        first.put("name", "Alpha");
        var second = new LinkedHashMap<String, String>();
        second.put("name", "Beta");
        second.put("id", "2");

        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertEquals(2L, repository.insert("dbo.readings", List.of(first, second)));

        verify(connection).prepareStatement(
                "INSERT INTO [dbo].[readings] ([id],[name]) VALUES (?,?)");
        verify(statement).setString(1, "2");
        verify(statement).setString(2, "Beta");
        verify(statement).executeBatch();
        verify(statement).close();
        verify(connection).close();
    }

    /**
     * Verifies that the implementation rejects records with inconsistent
     * columns.
     *
     * @throws Exception if rejects records with inconsistent columns fails
     */
    @Test
    void rejectsRecordsWithInconsistentColumns() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertThrows(ImportException.class, () -> repository.insert("dbo.readings",
                List.of(Map.of("id", "1"), Map.of("name", "Beta"))));
        verify(database, never()).getConnection();
    }

    /**
     * Verifies that the implementation rejects unvalidated sql table names.
     */
    @Test
    void rejectsUnvalidatedSqlTableNames() {
        var database = mock(DatabaseResourceManager.class);
        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertThrows(IllegalArgumentException.class, () -> repository.insert(
                "dbo.readings;DROP TABLE users", List.of(Map.of("id", "1"))));
    }

    /**
     * Verifies that the implementation supports schema qualified table
     * existence checks.
     *
     * @throws Exception if supports schema qualified table existence checks
     * fails
     */
    @Test
    void supportsSchemaQualifiedTableExistenceChecks() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var results = mock(ResultSet.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(results);
        when(results.next()).thenReturn(true);
        when(results.getInt(1)).thenReturn(1);

        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertEquals(true, repository.tableExists("dbo.readings"));
        verify(statement).setString(1, "readings");
        verify(statement).setString(2, "dbo");
    }

    /**
     * Verifies that the implementation rejects failed batch entry.
     *
     * @throws Exception if rejects failed batch entry fails
     */
    @Test
    void rejectsFailedBatchEntry() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeBatch()).thenReturn(new int[]{Statement.EXECUTE_FAILED});

        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertThrows(ImportException.class, () -> repository.insert(
                "readings", List.of(Map.of("id", "1"))));
    }

    /**
     * Verifies a large affected-row count is not narrowed to int.
     */
    @Test
    void preservesLongAffectedCount() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeBatch()).thenReturn(new int[]{Integer.MAX_VALUE, 1});
        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertEquals((long) Integer.MAX_VALUE + 1,
                repository.insert("readings", List.of(Map.of("id", "1"), Map.of("id", "2"))));
        verify(statement).executeBatch();
        verify(connection, never()).commit();
        verify(connection, never()).rollback();
    }

    /**
     * Rejects malformed UTF-16 in any record before acquiring a connection.
     *
     * @throws Exception if the mock connection contract fails
     */
    @Test
    void rejectsMalformedUnicodeBeforeWritingAnyRecords() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        for (var invalid : List.of("\uD800", "\uDC00")) {
            assertThrows(ImportException.class, () -> repository.insert("dbo.readings",
                    List.of(Map.of("name", "Llŷn 中文"), Map.of("name", invalid))));
        }
        verify(database, never()).getConnection();
    }

    /**
     * Preserves valid Unicode and SQL null without assuming destination types.
     *
     * @throws Exception if mocked persistence fails
     */
    @Test
    void preservesUnicodeAndNullBindings() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeBatch()).thenReturn(new int[]{1});
        var value = "Llŷn cafe\u0301 中文 \uD83D\uDE80 ";
        var record = new LinkedHashMap<String, String>();
        record.put("name", value);
        record.put("optional", null);
        var repository = new SqlServerRepository(new DatabaseConnectionManager(database));
        assertEquals(1L, repository.insert("dbo.readings", List.of(record)));
        verify(statement).setString(1, value);
        verify(statement).setString(2, null);
    }
}
