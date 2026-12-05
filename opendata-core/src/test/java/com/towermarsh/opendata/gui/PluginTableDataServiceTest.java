/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import com.towermarsh.opendata.core.plugin.PluginRegistry;
import com.towermarsh.opendata.core.plugin.PluginRunStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests the read-only registry/run-audit composition used by the GUI table.
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.4.0
 */
class PluginTableDataServiceTest {

    /**
     * Verifies that the implementation combines registry rows with latest run and leaves never run plugin blank.
     *
     * @throws Exception if combines registry rows with latest run and leaves never run plugin blank fails
     */
    @Test
    void combinesRegistryRowsWithLatestRunAndLeavesNeverRunPluginBlank() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var registry = mock(PluginRegistry.class);
        var connection = mock(Connection.class);
        var statement = mock(PreparedStatement.class);
        var resultSet = mock(ResultSet.class);

        when(registry.list()).thenReturn(List.of(
                descriptor("ofgem", "Ofgem Energy Price Cap", true),
                descriptor("octopus", "Octopus Energy Statements", false)));
        when(database.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getString("PluginId")).thenReturn("OfGem");
        when(resultSet.getString("Status")).thenReturn("SUCCESS");
        var startedAt = LocalDateTime.of(2026, 8, 13, 18, 45);
        when(resultSet.getObject("StartedAt", LocalDateTime.class)).thenReturn(startedAt);

        var rows = new PluginTableDataService(database, registry).load();

        assertEquals(2, rows.size());
        assertEquals("ofgem", rows.get(0).pluginId());
        assertEquals(PluginRunStatus.SUCCESS, rows.get(0).lastRunStatus().orElseThrow());
        assertEquals(startedAt, rows.get(0).lastRunStartedAtUtc().orElseThrow());
        assertEquals("octopus", rows.get(1).pluginId());
        assertEquals(false, rows.get(1).enabled());
        assertEquals(true, rows.get(1).lastRunStatus().isEmpty());
        assertEquals(true, rows.get(1).lastRunStartedAtUtc().isEmpty());
    }

    /**
     * Verifies that the implementation translates latest run query failure.
     *
     * @throws Exception if translates latest run query failure fails
     */
    @Test
    void translatesLatestRunQueryFailure() throws Exception {
        var database = mock(DatabaseResourceManager.class);
        var registry = mock(PluginRegistry.class);
        when(database.getConnection()).thenThrow(new SQLException("database unavailable"));

        assertThrows(DatabaseAccessException.class,
                () -> new PluginTableDataService(database, registry).load());
    }

    /**
     * Descriptor.
     *
     * @param id id
     * @param description description
     * @param enabled enabled
     * @return result of descriptor
     */
    private static PluginDescriptor descriptor(
            final String id,
            final String description,
            final boolean enabled) {
        return new PluginDescriptor(
                id,
                id,
                description,
                "example." + id,
                enabled,
                1);
    }
}
