/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Verifies exact nullable decimal bindings without a database or mocking dependency.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class JdbcExactDecimalBindingTest {

    /**
     * Checks consecutive parameter positions, exact values, null and zero.
     *
     * @throws SQLException if binding fails
     */
    @Test
    void bindsExactDecimalsInOrder() throws SQLException {
        var calls = new ArrayList<List<Object>>();
        var statement = recordingStatement(calls);
        JdbcUpsertExecutor.bindNullableExactDecimals(statement, 3,
                Arrays.asList(new BigDecimal("999999999999999.999"), null, BigDecimal.ZERO,
                        new BigDecimal("-1.23000")), 18, 3);
        assertEquals(List.of(
                List.of("setBigDecimal", 3, new BigDecimal("999999999999999.999")),
                List.of("setNull", 4, Types.DECIMAL),
                List.of("setBigDecimal", 5, new BigDecimal("0.000")),
                List.of("setBigDecimal", 6, new BigDecimal("-1.230"))), calls);
    }

    /**
     * Confirms every value is checked before the first JDBC setter is invoked.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInexactValuesBeforeBinding() {
        var calls = new ArrayList<List<Object>>();
        var statement = recordingStatement(calls);
        var failure = assertThrows(IllegalArgumentException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, 3,
                        List.of(BigDecimal.ONE, new BigDecimal("1.2345")), 18, 3));
        assertEquals("JDBC parameter 4 exceeds DECIMAL(18,3) scale", failure.getMessage());
        assertTrue(calls.isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, 3,
                        List.of(BigDecimal.ONE, new BigDecimal("1000000000000000")), 18, 3));
        assertTrue(calls.isEmpty());
    }

    /**
     * Checks empty lists, parameter bounds and invalid decimal definitions.
     *
     * @throws SQLException if binding fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesBindingArguments() throws SQLException {
        var calls = new ArrayList<List<Object>>();
        var statement = recordingStatement(calls);
        JdbcUpsertExecutor.bindNullableExactDecimals(statement, 1, List.of(), 18, 3);
        assertThrows(IllegalArgumentException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, 0, List.of(), 18, 3));
        assertThrows(IllegalArgumentException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, Integer.MAX_VALUE,
                        List.of(BigDecimal.ONE, BigDecimal.ZERO), 18, 3));
        assertThrows(IllegalArgumentException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, 1, List.of(), 3, 4));
        assertThrows(NullPointerException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, 1, null, 18, 3));
        assertThrows(NullPointerException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(null, 1, List.of(), 18, 3));
        assertTrue(calls.isEmpty());
    }

    /**
     * Verifies binding boundaries for all six audited SQL decimal types.
     *
     * @throws SQLException if binding fails
     */
    @Test
    void bindsEveryAuditedDecimalType() throws SQLException {
        for (var definition : new int[][]{{18, 3}, {18, 6}, {19, 6}, {12, 6}, {6, 2}, {9, 6}}) {
            var precision = definition[0];
            var scale = definition[1];
            var maximum = new BigDecimal(new java.math.BigInteger("9".repeat(precision)), scale);
            var calls = new ArrayList<List<Object>>();
            var statement = recordingStatement(calls);
            JdbcUpsertExecutor.bindNullableExactDecimals(statement, 1,
                    Arrays.asList(maximum, maximum.negate(), null, BigDecimal.ZERO), precision, scale);
            assertEquals(List.of(
                    List.of("setBigDecimal", 1, maximum),
                    List.of("setBigDecimal", 2, maximum.negate()),
                    List.of("setNull", 3, Types.DECIMAL),
                    List.of("setBigDecimal", 4, BigDecimal.ZERO.setScale(scale))), calls);
        }
    }

    /**
     * Confirms JDBC exceptions are not swallowed or translated into success.
     */
    @Test
    void propagatesJdbcFailure() {
        var statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                (proxy, method, arguments) -> {
                    throw new SQLException("binding failed");
                });
        var failure = assertThrows(SQLException.class,
                () -> JdbcUpsertExecutor.bindNullableExactDecimals(statement, 1, List.of(BigDecimal.ONE), 18, 3));
        assertEquals("binding failed", failure.getMessage());
    }

    /**
     * Records JDBC setter calls using a JDK-only proxy.
     *
     * @param calls captured setter calls
     * @return recording prepared statement
     */
    private static PreparedStatement recordingStatement(List<List<Object>> calls) {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                (proxy, method, arguments) -> {
                    switch (method.getName()) {
                        case "setBigDecimal", "setNull" ->
                            calls.add(List.of(method.getName(), arguments[0], arguments[1]));
                        default -> throw new AssertionError("Unexpected JDBC call: " + method.getName());
                    }
                    return null;
                });
    }
}
