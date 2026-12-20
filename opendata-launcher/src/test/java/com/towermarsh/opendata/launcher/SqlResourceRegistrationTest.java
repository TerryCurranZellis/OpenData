/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.launcher;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.SqlResourcePluginRegistrar;
import com.towermarsh.opendata.database.SqlScriptExecutor;
import com.towermarsh.opendata.database.SqlBatchParser;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies all conventional registration hooks resolve and execute their own resources.
 * @author Terry Curran
 * @version 4.5.1
 */
class SqlResourceRegistrationTest {

    /** Tests all six built-in registration hooks using mocked JDBC connections. */
    @Test
    void registersEveryBuiltInPlugin() throws Exception {
        var ids = List.of("electric-demand", "electric-supply", "octopus",
                "octopus-adjustment", "ofgem", "openmeteo");
        for (var id : ids) {
            var packageName = id.replace("-", "");
            var type = Class.forName("com.towermarsh.opendata.plugin." + packageName + ".RegisterPlugin");
            var registrar = assertInstanceOf(SqlResourcePluginRegistrar.class, type.getDeclaredConstructor().newInstance());
            assertEquals(id, registrar.pluginId());
            assertEquals("sql/plugins/" + id + ".sql", registrar.scriptResource());
            var script = SqlScriptExecutor.readResource(type.getClassLoader(), registrar.scriptResource());
            var batches = SqlBatchParser.batches(script);
            assertFalse(batches.isEmpty(), id);

            var database = mock(DatabaseResourceManager.class);
            var connection = mock(Connection.class);
            var statement = mock(Statement.class);
            when(database.getConnection()).thenReturn(connection);
            when(connection.createStatement()).thenReturn(statement);

            registrar.register(database);

            verify(connection, times(batches.size())).createStatement();
            verify(statement, times(batches.size())).close();
            verify(connection).close();
        }
    }
}
