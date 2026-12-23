/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import com.towermarsh.opendata.foundation.TextEncoding;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Loads strict UTF-8 SQL resources (optional initial UTF-8 BOM) and executes SQL Server GO-delimited batches. The
 * caller determines the connection and transaction policy.
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
public final class SqlScriptExecutor {

    /**
     * Creates a utility instance.
     */
    private SqlScriptExecutor() {
        // Utility class.
    }

    /**
     * Reads a SQL script using the resource owner's class loader.
     *
     * @param loader class loader holding the resource
     * @param resource classpath resource name, without a leading slash
     * @return UTF-8 script text
     * @throws FileNotFoundException if the resource is absent
     * @throws IOException if the resource cannot be read or closed
     * @since 4.5.1
     */
    public static String readResource(ClassLoader loader, String resource) throws IOException {
        Objects.requireNonNull(loader, "loader");
        Objects.requireNonNull(resource, "resource");
        try (var source = loader.getResourceAsStream(resource)) {
            if (source == null) {
                throw new FileNotFoundException("SQL script resource was not found: " + resource);
            }
            return TextEncoding.decodeUtf8(source.readAllBytes());
        }
    }

    /**
     * Loads a SQL resource and runs it on one borrowed connection. The resource
     * is read before borrowing the connection.
     *
     * @param database database resource manager
     * @param loader class loader holding the resource
     * @param resource classpath resource name, without a leading slash
     * @throws DatabaseAccessException if loading or execution fails
     */
    public static void executeResource(DatabaseResourceManager database, ClassLoader loader, String resource) {
        Objects.requireNonNull(database, "database");
        String script;
        try {
            script = readResource(loader, resource);
        } catch (FileNotFoundException exception) {
            throw new DatabaseAccessException("SQL script resource was not found: " + resource, exception);
        } catch (IOException exception) {
            throw new DatabaseAccessException("Unable to read SQL script resource: " + resource, exception);
        }
        try (var connection = database.getConnection()) {
            execute(connection, script, resource);
        } catch (SQLException exception) {
            throw new DatabaseAccessException(
                    "Unable to run SQL script " + resource + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * Executes non-empty SQL batches in source order on a caller-owned
     * connection. Each statement closes before the next batch. Failure stops
     * further execution; already executed work is governed by the caller's
     * transaction policy.
     *
     * @param connection open caller-owned connection
     * @param script SQL Server script text
     * @param name script name used in diagnostics
     * @throws SQLException on JDBC execution or statement closure failure
     * @since 4.5.1
     */
    public static void execute(Connection connection, String script, String name) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(name, "name");
        var number = 0;
        for (var batch : SqlBatchParser.batches(script)) {
            number++;
            try (var statement = connection.createStatement()) {
                statement.execute(batch);
            } catch (SQLException exception) {
                throw new SQLException(
                        "batch %d of %s failed: %s".formatted(number, name, exception.getMessage()),
                        exception.getSQLState(), exception.getErrorCode(), exception);
            }
        }
    }
}
