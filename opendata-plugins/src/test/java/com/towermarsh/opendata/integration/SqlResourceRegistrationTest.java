/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.integration;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.SqlResourcePluginRegistrar;
import com.towermarsh.opendata.database.SqlScriptExecutor;
import com.towermarsh.opendata.database.SqlBatchParser;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies all conventional registration hooks resolve and execute their own resources.
 * @author Terry Curran
 * @version 4.6.0
 */
class SqlResourceRegistrationTest {

    /** Tests all six built-in registration hooks using JDK-only JDBC test doubles. */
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

            var events = new ArrayList<String>();
            registrar.register(database(events));

            var expected = new ArrayList<String>();
            expected.add("borrow connection");
            for (var batch : batches) {
                expected.add("create statement");
                expected.add(batch);
                expected.add("close statement");
            }
            expected.add("close connection");
            assertEquals(expected, events, id);
        }
    }
    /**
     * Verifies that new and existing ordinary billing schemas permit tariff
     * periods outside the overall bill period while retaining date-order checks.
     *
     * @throws IOException if the SQL resource cannot be read
     */
    @Test
    void ordinaryOctopusSchemaRetainsIndependentPeriodChecks() throws IOException {
        var script = SqlScriptExecutor.readResource(
                SqlResourceRegistrationTest.class.getClassLoader(), "sql/plugins/octopus.sql");
        for (var fuel : List.of("electric", "gas")) {
            var prefix = "CK_octopus_" + fuel + "_data_";
            var obsolete = "[" + prefix + "tariff_within_bill]";
            assertFalse(script.contains("CONSTRAINT " + obsolete + "\n"));
            assertTrue(script.contains("DROP CONSTRAINT IF EXISTS " + obsolete + ";"));
            assertTrue(script.contains("CONSTRAINT [" + prefix + "bill_period]"));
            assertTrue(script.contains("CONSTRAINT [" + prefix + "tariff_period]"));
            assertTrue(script.contains("CONSTRAINT [" + prefix + "reading_period]"));
            assertTrue(script.contains("CONSTRAINT [" + prefix + "bill_date]"));
        }
    }

    /**
     * Creates a JDK-only database test double recording connection and statement ownership.
     * @param events ordered event log
     * @return resource manager for a single test
     */
    private static DatabaseResourceManager database(List<String> events) {
        var loader = SqlResourceRegistrationTest.class.getClassLoader();
        return new DatabaseResourceManager() {
            /** {@inheritDoc} */
            @Override
            public Connection getConnection() {
                events.add("borrow connection");
                return Connection.class.cast(Proxy.newProxyInstance(loader, new Class<?>[]{Connection.class},
                        (proxy, method, args) -> switch (method.getName()) {
                            case "createStatement" -> {
                                events.add("create statement");
                                yield statement(events);
                            }
                            case "close" -> {
                                events.add("close connection");
                                yield null;
                            }
                            default -> throw new AssertionError("Unexpected connection operation: " + method.getName());
                        }));
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
                throw new AssertionError("Registrar must not close the database resource manager");
            }
        };
    }

    /**
     * Creates a statement that records SQL and resource closure.
     * @param events ordered event log
     * @return JDBC statement test double
     */
    private static Statement statement(List<String> events) {
        return Statement.class.cast(Proxy.newProxyInstance(SqlResourceRegistrationTest.class.getClassLoader(),
                new Class<?>[]{Statement.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "execute" -> {
                        events.add(String.class.cast(args[0]));
                        yield false;
                    }
                    case "close" -> {
                        events.add("close statement");
                        yield null;
                    }
                    default -> throw new AssertionError("Unexpected statement operation: " + method.getName());
                }));
    }
}
