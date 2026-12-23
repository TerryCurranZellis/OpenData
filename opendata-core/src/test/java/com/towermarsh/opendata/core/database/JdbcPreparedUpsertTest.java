/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.JdbcUpsertExecutor;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifies prepared update-then-insert, transaction cleanup and dry-run
 * isolation.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.6.0
 */
class JdbcPreparedUpsertTest {

    /** Logger supplied to the prepared upsert test operations. */
    private static final Logger LOGGER = Logger.getLogger(JdbcPreparedUpsertTest.class.getName());

    /**
     * Confirms a dry run does not obtain a database connection.
     *
     * @throws SQLException on an unexpected database error
     */
    @Test
    void dryRunDoesNotBorrowConnection() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var metrics = run(database, true);
        assertEquals(new PluginMetrics(2, 0, 0, 2), metrics);
        verifyNoInteractions(database);
    }

    /**
     * Confirms the insert fallback and commit counts.
     *
     * @throws SQLException on an unexpected database error
     */
    @Test
    void updatesOrInsertsAndCommits() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var update = mock(PreparedStatement.class);
        var insert = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement("update")).thenReturn(update);
        when(connection.prepareStatement("insert")).thenReturn(insert);
        when(update.executeUpdate()).thenReturn(1, 0);
        assertEquals(new PluginMetrics(2, 1, 1, 0), run(database, false));
        verify(insert).setInt(1, 2);
        verify(insert).executeUpdate();
        var order = inOrder(insert, update, connection);
        order.verify(insert).close();
        order.verify(update).close();
        order.verify(connection).commit();
        order.verify(connection).setAutoCommit(true);
        order.verify(connection).close();
    }

    /**
     * Confirms rollback and auto-commit restoration when a write fails.
     *
     * @throws SQLException if test stubbing fails
     */
    @Test
    void rollsBackOnWriteFailure() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var update = mock(PreparedStatement.class);
        var insert = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement("update")).thenReturn(update);
        when(connection.prepareStatement("insert")).thenReturn(insert);
        when(update.executeUpdate()).thenThrow(new SQLException("test failure"));
        assertThrows(SQLException.class, () -> run(database, false));
        verify(connection).rollback();
        verify(connection).setAutoCommit(true);
        verify(connection).close();
    }

    /**
     * A failure closing a prepared statement must occur before commit.
     *
     * @throws SQLException if test stubbing fails
     */
    @Test
    void rollsBackWhenStatementCloseFails() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        var update = mock(PreparedStatement.class);
        var insert = mock(PreparedStatement.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement("update")).thenReturn(update);
        when(connection.prepareStatement("insert")).thenReturn(insert);
        when(update.executeUpdate()).thenReturn(1);
        doThrow(new SQLException("statement close failed")).when(insert).close();
        var failure = assertThrows(SQLException.class, () -> run(database, false));
        assertEquals("statement close failed", failure.getMessage());
        verify(connection, never()).commit();
        verify(connection).rollback();
        verify(connection).setAutoCommit(true);
        verify(connection).close();
    }

    /**
     * Confirms null measures remain SQL NULL rather than zero.
     *
     * @throws SQLException on an unexpected binding error
     */
    @Test
    void bindsNullableNumbers() throws SQLException {
        var statement = mock(PreparedStatement.class);
        JdbcUpsertExecutor.bindNullableExactDecimals(statement, 3,
                Arrays.asList(new BigDecimal("2"), null, new BigDecimal("4.5")), 18, 3);
        verify(statement).setBigDecimal(3, new BigDecimal("2.000"));
        verify(statement).setNull(4, Types.DECIMAL);
        verify(statement).setBigDecimal(5, new BigDecimal("4.500"));
    }

    /**
     * Runs two test records using a real run context and caller-provided
     * binders.
     *
     * @param database mock database resource manager
     * @param dryRun dry-run flag
     * @return observed load metrics
     * @throws SQLException when JDBC work fails
     */
    private static PluginMetrics run(DatabaseResourceManager database, boolean dryRun) throws SQLException {
        var descriptor = new PluginDescriptor("test", "Test", "", "example.Test", true, 1);
        var definition = new PluginDefinition("test", "Test", "", "example.Test", true, 1,
                "test", List.of(), Map.of(), Map.of());
        var context = new PluginExecutionContext(UUID.randomUUID(), descriptor, definition, database,
                Clock.systemUTC(), dryRun);
        return JdbcUpsertExecutor.executePrepared(List.of(1, 2), context, "update", "insert",
                (statement, value) -> statement.setInt(1, value),
                (statement, value) -> statement.setInt(1, value), LOGGER, "test");
    }
}
