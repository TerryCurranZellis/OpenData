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
import java.util.Objects;

/**
 * Executes parameterised JDBC queries within a caller-owned connection scope.
 * The caller retains transaction ownership and must return detached results.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class JdbcQueries {

    private JdbcQueries() {
        // Utility class.
    }

    /**
     * Executes a query without parameters.
     * @param <T> detached result type
     * @param connection caller-owned connection
     * @param sql SQL query
     * @param reader result reader
     * @return detached query result
     * @throws SQLException when JDBC operations fail
     */
    public static <T> T query(Connection connection, String sql, ResultReader<T> reader)
            throws SQLException {
        return query(connection, sql, statement -> { }, reader);
    }

    /**
     * Binds parameters, executes a query and closes its statement and result set.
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

    /** Binds parameters to a prepared query. */
    @FunctionalInterface
    public interface ParameterBinder {

        /**
         * Binds query parameters.
         * @param statement prepared statement
         * @throws SQLException when binding fails
         */
        void bind(PreparedStatement statement) throws SQLException;
    }

    /**
     * Reads a detached result while its result set remains open.
     * @param <T> result type
     */
    @FunctionalInterface
    public interface ResultReader<T> {

        /**
         * Reads the query results.
         * @param results open result set
         * @return detached result
         * @throws SQLException when reading fails
         */
        T read(ResultSet results) throws SQLException;
    }
}
