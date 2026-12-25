/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.SqlBatchParser;
import com.towermarsh.opendata.database.SqlScriptExecutor;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies shared SQL script loading and JDBC execution.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class SqlScriptExecutorTest {

    /**
     * Retains the earlier Common parser regression test.
     */
    @Test
    void splitsOnGoAndDropsCommentOnlyBatches() {
        var batches = SqlBatchParser.batches("/* header */\nGO\nCREATE TABLE a (x int);\nGO\n-- note\nGO\nSELECT 1\nGO\n");
        assertEquals(2, batches.size());
        assertEquals("CREATE TABLE a (x int);", batches.get(0));
    }

    /**
     * Verifies execution order, statement closure and caller-owned connection
     * lifetime.
     */
    @Test
    void executesBatchesInOrderWithoutOwningTransaction() throws SQLException {
        var connection = mock(Connection.class);
        var first = mock(Statement.class);
        var second = mock(Statement.class);
        when(connection.createStatement()).thenReturn(first, second);

        SqlScriptExecutor.execute(connection, "-- header\nGO\nSELECT 1;\nGO\nSELECT 2;", "fixture.sql");

        var order = inOrder(connection, first, second);
        order.verify(connection).createStatement();
        order.verify(first).execute("SELECT 1;");
        order.verify(first).close();
        order.verify(connection).createStatement();
        order.verify(second).execute("SELECT 2;");
        order.verify(second).close();
        verify(connection, never()).close();
        verify(connection, never()).commit();
        verify(connection, never()).rollback();
        verify(connection, never()).setAutoCommit(org.mockito.ArgumentMatchers.anyBoolean());
    }

    /**
     * Verifies that an empty or comment-only script creates no statements.
     */
    @Test
    void skipsEmptyScript() throws SQLException {
        var connection = mock(Connection.class);
        SqlScriptExecutor.execute(connection, "-- comment\nGO\n/* another comment */", "empty.sql");
        verify(connection, never()).createStatement();
    }

    /**
     * Verifies fail-fast execution and original JDBC failure details.
     */
    @Test
    void stopsAtFailedBatchAndPreservesDiagnostics() throws SQLException {
        var connection = mock(Connection.class);
        var first = mock(Statement.class);
        var second = mock(Statement.class);
        var cause = new SQLException("driver failure", "42000", 50001);
        when(connection.createStatement()).thenReturn(first, second);
        when(second.execute("SELECT 2;")).thenThrow(cause);

        var failure = assertThrows(SQLException.class, () -> SqlScriptExecutor.execute(
                connection, "SELECT 1;\nGO\nSELECT 2;\nGO\nSELECT 3;", "fixture.sql"));

        assertEquals("batch 2 of fixture.sql failed: driver failure", failure.getMessage());
        assertEquals("42000", failure.getSQLState());
        assertEquals(50001, failure.getErrorCode());
        assertSame(cause, failure.getCause());
        verify(first).close();
        verify(second).close();
        verify(connection, times(2)).createStatement();
        verify(connection, never()).close();
        verify(connection, never()).rollback();
    }

    /**
     * Verifies UTF-8 decoding and resource closure before a connection is
     * borrowed.
     */
    @Test
    void readsResourceBeforeBorrowingConnection() throws SQLException {
        var closed = new AtomicBoolean();
        var source = new ByteArrayInputStream("SELECT N'café';\nGO\n".getBytes(StandardCharsets.UTF_8)) {
            /** {@inheritDoc} */
            @Override
            public void close() {
                closed.set(true);
            }
        };
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(Statement.class);
        when(database.getConnection()).thenAnswer(invocation -> {
            assertTrue(closed.get());
            return connection;
        });
        when(connection.createStatement()).thenReturn(statement);

        SqlScriptExecutor.executeResource(database, loader(source), "fixture.sql");

        verify(statement).execute("SELECT N'café';");
        verify(statement).close();
        verify(connection).close();
        verify(connection, never()).commit();
    }

    /**
     * Verifies missing resources fail before obtaining a database connection.
     */
    @Test
    void rejectsMissingResourceBeforeBorrowingConnection() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var failure = assertThrows(DatabaseAccessException.class,
                () -> SqlScriptExecutor.executeResource(database, loader(null), "missing.sql"));
        assertEquals("SQL script resource was not found: missing.sql", failure.getMessage());
        assertInstanceOf(FileNotFoundException.class, failure.getCause());
        verify(database, never()).getConnection();
    }

    /**
     * Verifies read errors close the input and do not borrow a connection.
     */
    @Test
    void closesResourceOnReadFailure() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var closed = new AtomicBoolean();
        var cause = new IOException("read failure");
        var source = new InputStream() {
            /** {@inheritDoc} */
            @Override
            public int read() throws IOException {
                throw cause;
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
                closed.set(true);
            }
        };

        var failure = assertThrows(DatabaseAccessException.class,
                () -> SqlScriptExecutor.executeResource(database, loader(source), "broken.sql"));

        assertSame(cause, failure.getCause());
        assertTrue(closed.get());
        verify(database, never()).getConnection();
    }

    /**
     * Verifies borrowed connections close even when a script batch fails.
     */
    @Test
    void closesBorrowedConnectionOnExecutionFailure() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var statement = mock(Statement.class);
        var cause = new SQLException("DDL failed", "42000", 50002);
        when(database.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute("SELECT 1;")).thenThrow(cause);

        var failure = assertThrows(DatabaseAccessException.class, () -> SqlScriptExecutor.executeResource(
                database, loader(new ByteArrayInputStream("SELECT 1;".getBytes(StandardCharsets.UTF_8))), "fixture.sql"));

        var sqlFailure = assertInstanceOf(SQLException.class, failure.getCause());
        assertSame(cause, sqlFailure.getCause());
        assertEquals("42000", sqlFailure.getSQLState());
        verify(statement).close();
        verify(connection).close();
    }

    /**
     * Supplies an isolated classpath resource fixture.
     *
     * @param source stream returned for the resource
     * @return fixture class loader
     */
    private static ClassLoader loader(InputStream source) {
        return new ClassLoader(null) {
            /** {@inheritDoc} */
            @Override
            public InputStream getResourceAsStream(String name) {
                return source;
            }
        };
    }

    /**
     * SQL resources accept an optional UTF-8 signature and reject malformed
     * bytes or a conflicting signature before borrowing any connection.
     *
     * @throws Exception if test resource loading or mocking fails
     */
    @Test
    void validatesUtf8ResourcesBeforeExecution() throws Exception {
        var valid = new ByteArrayInputStream("\uFEFFSELECT N'Llŷn 中文';".getBytes(StandardCharsets.UTF_8));
        assertEquals("SELECT N'Llŷn 中文';", SqlScriptExecutor.readResource(loader(valid), "unicode.sql"));
        var database = mock(DatabaseResourceManager.class);
        for (var hex : java.util.List.of("efbbbfff", "fffe6100", "e282")) {
            var invalid = new ByteArrayInputStream(java.util.HexFormat.of().parseHex(hex));
            assertThrows(DatabaseAccessException.class,
                    () -> SqlScriptExecutor.executeResource(database, loader(invalid), "invalid.sql"));
        }
        verify(database, never()).getConnection();
    }
}
