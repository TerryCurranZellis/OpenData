/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.DatabaseException;
import com.towermarsh.opendata.database.JdbcQueries;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Objects;

/**
 * Performs a lightweight SQL Server identity and database check.
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.4.0
 */
public final class DatabaseHealthCheck {

    /**
     * SQL to check is database is availale
     */
    private static final String SQL
            = """
            SELECT DB_NAME(), ORIGINAL_LOGIN(), USER_NAME()
            """;

    /**
     * database connection manager
     */
    private final DatabaseConnectionManager connectionManager;

    /**
     *
     * Creates a health check that uses the supplied connection manager.
     *
     * @param connectionManager connection manager used to query SQL Server
     *
     */
    public DatabaseHealthCheck(DatabaseConnectionManager connectionManager) {
        this.connectionManager = Objects.requireNonNull(
                connectionManager, "connectionManager");
    }

    /**
     * Executes a lightweight SQL Server health check query.
     *
     * @return database identity details captured during the check
     * @throws DatabaseException if the health check query cannot be completed
     * successfully
     */
    public Result check() throws DatabaseException {
        try (var connection = connectionManager.getConnection()) {
            return JdbcQueries.query(connection, SQL, resultSet -> {
                if (!resultSet.next()) {
                    throw new DatabaseException("SQL Server health check returned no row");
                }
                return new Result(
                        resultSet.getString(1),
                        resultSet.getString(2),
                        resultSet.getString(3),
                        Instant.now());
            });
        } catch (SQLException ex) {
            throw new DatabaseException("SQL Server health check returned no row");
        }
    }

    /**
     * Creates a result instance.
     *
     * @param databaseName requested database name
     * @param loginName requested login name
     * @param databaseUser input database user
     * @param checkedAt input checked at
     */
    public record Result(
            String databaseName,
            String loginName,
            String databaseUser,
            Instant checkedAt) {

    }
}
