/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.IntConsumer;
import java.util.Objects;

/**
 * Executes parameterised JDBC queries and updates within a caller-owned
 * connection scope. The caller retains transaction ownership and must return
 * detached results.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class JdbcQueries {

    /** Prevents instantiation of this utility class. */
    private JdbcQueries() {
        // Utility class.
    }

    /**
     * Executes a query without parameters.
     *
     * @param <T> detached result type
     * @param connection caller-owned connection
     * @param sql SQL query
     * @param reader result reader
     * @return detached query result
     * @throws SQLException when JDBC operations fail
     */
    public static <T> T query(Connection connection, String sql, ResultReader<T> reader)
            throws SQLException {
        return query(connection, sql, statement -> {
        }, reader);
    }

    /**
     * Binds parameters, executes a query and closes its statement and result
     * set.
     *
     * @param <T> detached result type
     * @param connection caller-owned connection
     * @param sql parameterised query
     * @param binder parameter binder
     * @param reader result reader
     * @return detached query result
     * @throws SQLException when JDBC operations fail
     */
    public static <T> T query(Connection connection, String sql, ParameterBinder binder,
            ResultReader<T> reader) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(binder, "binder");
        Objects.requireNonNull(reader, "reader");
        try (var statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (var results = statement.executeQuery()) {
                return reader.read(results);
            }
        }
    }

    /**
     * Executes a prepared update without parameters.
     *
     * @param connection caller-owned connection
     * @param sql SQL update
     * @return JDBC affected-row count
     * @throws SQLException if execution or statement closure fails
     * @since 4.5.1
     */
    public static int update(Connection connection, String sql) throws SQLException {
        return update(connection, sql, statement -> {
        });
    }

    /**
     * Binds parameters and executes a single prepared update. The caller
     * determines whether its affected-row count is acceptable.
     *
     * @param connection caller-owned connection
     * @param sql parameterised SQL
     * @param binder parameter binder
     * @return JDBC affected-row count
     * @throws SQLException if binding, execution or statement closure fails
     * @since 4.5.1
     */
    public static int update(Connection connection, String sql, ParameterBinder binder) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(binder, "binder");
        try (var statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return statement.executeUpdate();
        }
    }

    /**
     * Executes an insert and reads the first generated long key.
     *
     * @param connection caller-owned connection
     * @param sql parameterised insert
     * @param binder parameter binder
     * @param description key description for diagnostics
     * @return generated key
     * @throws SQLException if execution or key retrieval fails
     * @since 4.5.1
     */
    public static long insertReturningKey(Connection connection, String sql, ParameterBinder binder,
            String description) throws SQLException {
        return insertReturningKey(connection, sql, binder, description, count -> {
        });
    }

    /**
     * Executes an insert, validates its update count and reads its first
     * generated key.
     *
     * @param connection caller-owned connection
     * @param sql parameterised insert
     * @param binder parameter binder
     * @param description key description for diagnostics
     * @param validator caller-specific update-count check
     * @return generated key
     * @throws SQLException if execution or key retrieval fails
     * @since 4.5.1
     */
    public static long insertReturningKey(Connection connection, String sql, ParameterBinder binder,
            String description, IntConsumer validator) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(binder, "binder");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(validator, "validator");
        try (var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(statement);
            validator.accept(statement.executeUpdate());
            try (var keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated key returned for " + description);
                }
                var key = keys.getLong(1);
                if (keys.wasNull()) {
                    throw new SQLException("Null generated key returned for " + description);
                }
                return key;
            }
        }
    }

    /**
     * Binds parameters to a prepared statement.
     */
    @FunctionalInterface
    public interface ParameterBinder {

        /**
         * Binds query parameters.
         *
         * @param statement prepared statement
         * @throws SQLException when binding fails
         */
        void bind(PreparedStatement statement) throws SQLException;
    }

    /**
     * Reads a detached result while its result set remains open.
     *
     * @param <T> result type
     */
    @FunctionalInterface
    public interface ResultReader<T> {

        /**
         * Reads the query results.
         *
         * @param results open result set
         * @return detached result
         * @throws SQLException when reading fails
         */
        T read(ResultSet results) throws SQLException;
    }
}
