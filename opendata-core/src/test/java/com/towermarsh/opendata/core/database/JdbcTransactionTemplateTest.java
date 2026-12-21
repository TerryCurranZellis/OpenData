/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.JdbcTransactionTemplate;
import com.towermarsh.opendata.database.JdbcTransactions;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/**
 * Tests shared JDBC transaction handling.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.5.1
 */
class JdbcTransactionTemplateTest {

    /**
     * Verifies that the implementation commits successful work and restores
     * auto commit.
     *
     * @throws SQLException if commits successful work and restores auto commit
     * fails
     */
    @Test
    void commitsSuccessfulWorkAndRestoresAutoCommit() throws SQLException {
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);

        String result = new JdbcTransactionTemplate(database).execute(
                "Unable to save data",
                current -> "saved");

        assertEquals("saved", result);
        InOrder order = inOrder(connection);
        order.verify(connection).setAutoCommit(false);
        order.verify(connection).commit();
        order.verify(connection).setAutoCommit(true);
        order.verify(connection).close();
    }

    /**
     * Verifies that the implementation rolls back checked failure and wraps it.
     *
     * @throws SQLException if rolls back checked failure and wraps it fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rollsBackCheckedFailureAndWrapsIt() throws SQLException {
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);

        assertThrows(
                DatabaseAccessException.class,
                () -> new JdbcTransactionTemplate(database).execute(
                        "Unable to save data",
                        current -> {
                            throw new SQLException("failed");
                        }));

        verify(connection).rollback();
        verify(connection).setAutoCommit(true);
    }

    /**
     * A failed cleanup aborts the unsafe session after a successful commit. It
     * must not cause a second commit or a rollback of committed work.
     *
     * @throws SQLException if mock setup fails
     */
    @Test
    void abortsWhenCleanupThrowsUncheckedException() throws SQLException {
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        var cleanupFailure = new IllegalStateException("cleanup failed");

        var thrown = assertThrows(IllegalStateException.class,
                () -> new JdbcTransactionTemplate(database).execute(
                        "Unable to save data", current -> "saved",
                        current -> {
                            throw cleanupFailure;
                        }));

        assertSame(cleanupFailure, thrown);
        verify(connection).commit();
        verify(connection, never()).rollback();
        InOrder order = inOrder(connection);
        order.verify(connection).setAutoCommit(false);
        order.verify(connection).commit();
        order.verify(connection).abort(org.mockito.ArgumentMatchers.any());
        order.verify(connection).close();
        verify(connection, never()).setAutoCommit(true);
    }

    /**
     * A failed rollback prevents cleanup and auto-commit restoration.
     *
     * @throws SQLException if mock setup fails
     */
    @Test
    void skipsCleanupWhenRollbackFails() throws SQLException {
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        var original = new SQLException("insert failed");
        var cleanupCalled = new AtomicBoolean();
        var rollbackFailure = new SQLException("rollback failed");
        org.mockito.Mockito.doThrow(rollbackFailure).when(connection).rollback();

        var thrown = assertThrows(DatabaseAccessException.class,
                () -> new JdbcTransactionTemplate(database).execute(
                        "Unable to save data", current -> {
                            throw original;
                        }, current -> cleanupCalled.set(true)));

        org.junit.jupiter.api.Assertions.assertFalse(cleanupCalled.get());
        assertSame(original, thrown.getCause());
        assertEquals(1, original.getSuppressed().length);
        assertSame(rollbackFailure, original.getSuppressed()[0]);
        verify(connection).abort(org.mockito.ArgumentMatchers.any());
        verify(connection, never()).setAutoCommit(true);
        verify(connection).close();
    }

    /**
     * Fatal errors still trigger rollback and are never replaced by a secondary
     * failure during connection cleanup.
     *
     * @throws SQLException if mock setup fails
     */
    @Test
    void preservesOriginalErrorWhenCleanupFails() throws SQLException {
        DatabaseResourceManager database = mock(DatabaseResourceManager.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        var original = new AssertionError("fatal execution failure");
        var cleanupFailure = new SQLException("cleanup failed");

        var thrown = assertThrows(AssertionError.class,
                () -> new JdbcTransactionTemplate(database).execute(
                        "Unable to save data", current -> {
                            throw original;
                        }, current -> {
                            throw cleanupFailure;
                        }));

        assertSame(original, thrown);
        assertTrue(java.util.Arrays.asList(original.getSuppressed()).contains(cleanupFailure));
        verify(connection).rollback();
        verify(connection).abort(org.mockito.ArgumentMatchers.any());
        verify(connection, never()).setAutoCommit(true);
    }

    /**
     * Ensures rollback errors do not replace the original failure.
     */
    @Test
    void preservesPrimaryWhenRollbackThrowsUncheckedException() throws SQLException {
        var database = mock(DatabaseResourceManager.class);
        var connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        var original = new SQLException("write failed");
        var rollbackFailure = new IllegalStateException("rollback failed");
        org.mockito.Mockito.doThrow(rollbackFailure).when(connection).rollback();

        var thrown = assertThrows(DatabaseAccessException.class,
                () -> new JdbcTransactionTemplate(database).execute("Unable to save data",
                        current -> {
                            throw original;
                        }));

        assertSame(original, thrown.getCause());
        assertSame(rollbackFailure, original.getSuppressed()[0]);
        verify(connection).abort(org.mockito.ArgumentMatchers.any());
        verify(connection, never()).setAutoCommit(true);
        verify(connection).close();
    }

    /**
     * A caller-owned transaction retains manual-commit mode and does not close
     * its handle.
     */
    @Test
    void preservesManualCommitMode() throws Exception {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(false);
        assertEquals("saved", JdbcTransactions.execute(connection, current -> "saved"));
        verify(connection, times(2)).setAutoCommit(false);
        verify(connection).commit();
        verify(connection, never()).close();
        verify(connection, never()).setAutoCommit(true);
        verify(connection, never()).setTransactionIsolation(org.mockito.ArgumentMatchers.anyInt());
    }

    /**
     * The snapshot policy rejects a connection that already has auto-commit
     * disabled.
     */
    @Test
    void freshTransactionRejectsManualCommitConnection() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(false);
        var called = new AtomicBoolean();
        var failure = assertThrows(SQLException.class, () -> JdbcTransactions.executeFresh(connection, current -> {
            called.set(true);
            return null;
        }));
        assertEquals("Configuration transaction requires an auto-commit connection.", failure.getMessage());
        org.junit.jupiter.api.Assertions.assertFalse(called.get());
        verify(connection, never()).setAutoCommit(false);
        verify(connection, never()).commit();
        verify(connection, never()).rollback();
    }

    /**
     * A backup I/O failure remains the original checked exception.
     */
    @Test
    void preservesCheckedBackupFailure() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(true);
        var cause = new IOException("backup failed");
        var failure = assertThrows(IOException.class, () -> JdbcTransactions.executeFresh(connection, current -> {
            throw cause;
        }));
        assertSame(cause, failure);
        verify(connection).rollback();
        verify(connection).setAutoCommit(true);
        verify(connection, never()).close();
    }

    /**
     * A commit failure is rolled back before restoration.
     */
    @Test
    void rollsBackCommitFailure() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(true);
        var cause = new SQLException("commit failed");
        doThrow(cause).when(connection).commit();
        var failure = assertThrows(SQLException.class, () -> JdbcTransactions.execute(connection, current -> "saved"));
        assertSame(cause, failure);
        var order = inOrder(connection);
        order.verify(connection).commit();
        order.verify(connection).rollback();
        order.verify(connection).setAutoCommit(true);
        verify(connection, never()).abort(org.mockito.ArgumentMatchers.any());
    }

    /**
     * A failed begin prevents work and requests connection termination.
     */
    @Test
    void abortsWhenBeginFails() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(true);
        var cause = new SQLException("begin failed");
        doThrow(cause).when(connection).setAutoCommit(false);
        var called = new AtomicBoolean();
        var failure = assertThrows(SQLException.class, () -> JdbcTransactions.execute(connection, current -> {
            called.set(true);
            return null;
        }));
        assertSame(cause, failure);
        org.junit.jupiter.api.Assertions.assertFalse(called.get());
        verify(connection).abort(org.mockito.ArgumentMatchers.any());
        verify(connection, never()).commit();
        verify(connection, never()).setAutoCommit(true);
    }

    /**
     * A restoration failure after commit must not roll back committed work.
     */
    @Test
    void abortsWhenRestorationFailsAfterCommit() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(true);
        var cause = new SQLException("restore failed");
        doThrow(cause).when(connection).setAutoCommit(true);
        var failure = assertThrows(SQLException.class, () -> JdbcTransactions.execute(connection, current -> "saved"));
        assertSame(cause, failure);
        verify(connection).commit();
        verify(connection).abort(org.mockito.ArgumentMatchers.any());
        verify(connection, never()).rollback();
    }

    /**
     * Failed rollback and failed termination are both retained without
     * resetting auto-commit.
     */
    @Test
    void preservesAbortFailureAsSuppressed() throws SQLException {
        var connection = mock(Connection.class);
        when(connection.getAutoCommit()).thenReturn(true);
        var cause = new SQLException("write failed");
        var rollback = new SQLException("rollback failed");
        var abort = new SQLException("abort failed");
        doThrow(rollback).when(connection).rollback();
        doThrow(abort).when(connection).abort(org.mockito.ArgumentMatchers.any());
        var failure = assertThrows(SQLException.class, () -> JdbcTransactions.execute(connection, current -> {
            throw cause;
        }));
        assertSame(cause, failure);
        assertEquals(java.util.List.of(rollback, abort), java.util.List.of(failure.getSuppressed()));
        verify(connection, never()).setAutoCommit(true);
    }
}
