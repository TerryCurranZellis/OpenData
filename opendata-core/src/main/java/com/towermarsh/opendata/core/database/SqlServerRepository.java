/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.JdbcBatchExecutor;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.foundation.SqlNames;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * SQL Server implementation of the database repository.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class SqlServerRepository
        implements DatabaseRepository<Map<String, String>> {

    /**
     * Connection manager used to borrow connections for generic persistence.
     */
    private final DatabaseConnectionManager connectionManager;

    /**
     * Creates a SQL Server repository.
     *
     * @param connectionManager database connection manager
     */
    public SqlServerRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    /**
     * Insert data into the database table
     *
     * @param tableName database table name
     * @param records list of records to insert
     * @return number of records inserted
     * @throws ImportException if persistence fails
     */
    @Override
    public long insert(
            String tableName,
            List<? extends Map<String, String>> records) throws ImportException {
        Objects.requireNonNull(records, "records");
        if (records.isEmpty()) {
            return 0;
        }
        var first = Objects.requireNonNull(records.getFirst(), "first record");
        var columns = new ArrayList<>(first.keySet());
        if (columns.isEmpty()) {
            throw new ImportException("Cannot insert a record without columns");
        }
        var expectedColumns = Set.copyOf(columns);
        var sql = buildInsertStatement(tableName, columns);
        // Validate the complete input before a batch can write any records.
        for (var record : records) {
            Objects.requireNonNull(record, "record");
            if (!record.keySet().equals(expectedColumns)) {
                throw new ImportException("Records do not have the same set of columns");
            }
            for (var value : record.values()) {
                if (value != null) {
                    try {
                        UnicodeText.requireWellFormed(value, "database field");
                    } catch (IllegalArgumentException exception) {
                        throw new ImportException("Record contains malformed Unicode text", exception);
                    }
                }
            }
        }
        try (var connection = connectionManager.getConnection()) {
            return JdbcBatchExecutor.executeLong(connection, sql, records, records.size(), (statement, record) -> {
                var index = 1;
                for (var column : columns) {
                    statement.setString(index++, record.get(column));
                }
            });
        } catch (SQLException exception) {
            throw new ImportException("Database insert failed", exception);
        }
    }

    /**
     * Check if the database table exists
     *
     * @param tableName name of table
     * @return true or false
     * @throws ImportException if the operation fails
     */
    @Override
    public boolean tableExists(String tableName) throws ImportException {
        // Use the same identifier rules as insert: optionally schema-qualified.
        SqlNames.quoteQualifiedTable(tableName);
        var parts = tableName.split("\\.", -1);
        var table = parts[parts.length - 1];
        var schema = parts.length == 2 ? parts[0] : null;
        var sql = schema == null
                ? """
                  SELECT COUNT(*)
                  FROM INFORMATION_SCHEMA.TABLES
                  WHERE TABLE_NAME = ?
                  """
                : """
                  SELECT COUNT(*)
                  FROM INFORMATION_SCHEMA.TABLES
                  WHERE TABLE_NAME = ? AND TABLE_SCHEMA = ?
                  """;
        try (var connection = connectionManager.getConnection()) {
            return JdbcQueries.query(connection, sql, statement -> {
                statement.setString(1, table);
                if (schema != null) {
                    statement.setString(2, schema);
                }
            }, result -> result.next() && result.getInt(1) > 0);
        } catch (SQLException exception) {
            throw new ImportException("Unable to check table", exception);
        }
    }

    /**
     * Build the insert statement
     *
     * @param tableName name of table
     * @param columns ordered column identifiers
     * @return validated SQL INSERT statement
     */
    private String buildInsertStatement(String tableName, List<String> columns) {
        var qualifiedTable = SqlNames.quoteQualifiedTable(tableName);
        var quotedColumns = columns.stream()
                .map(column -> SqlNames.quote(column, "column"))
                .toList();
        var placeholders = columns.stream().map(column -> "?").toList();
        return "INSERT INTO " + qualifiedTable
                + " (" + String.join(",", quotedColumns) + ") VALUES ("
                + String.join(",", placeholders) + ")";
    }
}
