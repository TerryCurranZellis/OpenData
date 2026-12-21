/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.JdbcQueries;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import static org.mockito.Mockito.doThrow;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests shared JDBC query scope with Core's existing Mockito dependency.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
class JdbcQueriesTest {

    /**
     * Checks parameter binding, detached results and caller connection
     * ownership.
     */
    @Test
    void bindsAndClosesQueryResources() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var results = mock(ResultSet.class);
        when(connection.prepareStatement("SELECT ?")).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(results);
        when(results.next()).thenReturn(true);
        when(results.getString(1)).thenReturn("value");

        var actual = JdbcQueries.query(connection, "SELECT ?",
                prepared -> prepared.setString(1, "value"),
                rows -> rows.next() ? rows.getString(1) : null);

        assertEquals("value", actual);
        verify(statement).setString(1, "value");
        verify(results).close();
        verify(statement).close();
        verify(connection, never()).close();
    }

    /**
     * Checks closure and preservation of the original read failure.
     */
    @Test
    void closesResourcesWhenReadingFails() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var results = mock(ResultSet.class);
        when(connection.prepareStatement("SELECT 1")).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(results);
        var cause = new SQLException("read failure");

        var failure = assertThrows(SQLException.class, ()
                -> JdbcQueries.query(connection, "SELECT 1", rows -> {
                    throw cause;
                }));

        assertSame(cause, failure);
        verify(results).close();
        verify(statement).close();
        verify(connection, never()).close();
    }

    /**
     * Verifies single updates return the driver count without owning the
     * transaction.
     */
    @Test
    void returnsUpdateCountAndClosesStatement() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var sql = "UPDATE test SET value = ?";
        when(connection.prepareStatement(sql)).thenReturn(statement);
        when(statement.executeUpdate()).thenReturn(0);
        assertEquals(0, JdbcQueries.update(connection, sql, current -> current.setString(1, "value")));
        verify(statement).setString(1, "value");
        verify(statement).close();
        verify(connection, never()).close();
        verify(connection, never()).commit();
        verify(connection, never()).rollback();
    }

    /**
     * Verifies binder errors propagate without executing the update.
     */
    @Test
    void closesStatementWhenUpdateBindingFails() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var sql = "UPDATE test SET value = ?";
        when(connection.prepareStatement(sql)).thenReturn(statement);
        var cause = new SQLException("bind failed");
        doThrow(cause).when(statement).setString(1, "value");
        var failure = assertThrows(SQLException.class,
                () -> JdbcQueries.update(connection, sql, current -> current.setString(1, "value")));
        assertSame(cause, failure);
        verify(statement, never()).executeUpdate();
        verify(statement).close();
        verify(connection, never()).close();
    }

    /**
     * Verifies generated keys and caller-specific update validation.
     */
    @Test
    void readsGeneratedKeyAfterCountValidation() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var keys = mock(ResultSet.class);
        var sql = "INSERT INTO test(value) VALUES (?)";
        when(connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)).thenReturn(statement);
        when(statement.executeUpdate()).thenReturn(1);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getLong(1)).thenReturn(41L);
        assertEquals(41L, JdbcQueries.insertReturningKey(connection, sql,
                current -> current.setString(1, "value"), "test", count -> assertEquals(1, count)));
        verify(keys).close();
        verify(statement).close();
        verify(connection, never()).close();
        verify(connection, never()).commit();
    }

    /**
     * Verifies an unacceptable count prevents retrieval of generated keys.
     */
    @Test
    void rejectsCountBeforeReadingKey() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var sql = "INSERT INTO test(value) VALUES (?)";
        when(connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)).thenReturn(statement);
        when(statement.executeUpdate()).thenReturn(0);
        var cause = new IllegalStateException("no row inserted");
        var failure = assertThrows(IllegalStateException.class,
                () -> JdbcQueries.insertReturningKey(connection, sql,
                        current -> current.setString(1, "value"), "test", count -> {
                            throw cause;
                        }));
        assertSame(cause, failure);
        verify(statement, never()).getGeneratedKeys();
        verify(statement).close();
    }

    /**
     * Verifies missing and SQL-null generated keys fail and release both
     * resources.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMissingAndNullKeys() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var keys = mock(ResultSet.class);
        var sql = "INSERT INTO test(value) VALUES (?)";
        when(connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)).thenReturn(statement);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(false, true);
        when(keys.wasNull()).thenReturn(true);
        assertThrows(SQLException.class,
                () -> JdbcQueries.insertReturningKey(connection, sql, current -> {
                }, "test"));
        assertThrows(SQLException.class,
                () -> JdbcQueries.insertReturningKey(connection, sql, current -> {
                }, "test"));
        verify(keys, org.mockito.Mockito.times(2)).close();
        verify(statement, org.mockito.Mockito.times(2)).close();
        verify(connection, never()).close();
    }
}
