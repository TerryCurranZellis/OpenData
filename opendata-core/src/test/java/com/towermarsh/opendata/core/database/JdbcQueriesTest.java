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
 * @author Terry Curran
 * @version 4.5.0
 */
class JdbcQueriesTest {

    /** Checks parameter binding, detached results and caller connection ownership. */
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

    /** Checks closure and preservation of the original read failure. */
    @Test
    void closesResourcesWhenReadingFails() throws SQLException {
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var results = mock(ResultSet.class);
        when(connection.prepareStatement("SELECT 1")).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(results);
        var cause = new SQLException("read failure");

        var failure = assertThrows(SQLException.class, () ->
                JdbcQueries.query(connection, "SELECT 1", rows -> { throw cause; }));

        assertSame(cause, failure);
        verify(results).close();
        verify(statement).close();
        verify(connection, never()).close();
    }
}
