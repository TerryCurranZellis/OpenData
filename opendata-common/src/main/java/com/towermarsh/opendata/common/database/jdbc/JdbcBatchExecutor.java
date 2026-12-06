/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.database.jdbc;

import com.towermarsh.opendata.foundation.ValidationRules;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Executes typed prepared-statement batches with consistent result counting.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.5.0
 */
public final class JdbcBatchExecutor {

    /**
     * Creates a jdbc batch executor instance.
     */
    private JdbcBatchExecutor() {
        // Utility class.
    }

    /**
     * Binds and executes records in batches.
     *
     * @param connection open connection
     * @param sql parameterised SQL statement
     * @param records records to write (may contain subtypes of the binder
     * record type)
     * @param batchSize maximum records per execution
     * @param binder handler for the record type or one of its supertypes
     * @param <T> record type
     * @return affected-row count
     * @throws SQLException when statement execution fails
     */
    public static <T> int execute(
            Connection connection,
            String sql,
            Iterable<? extends T> records,
            int batchSize,
            JdbcStatementBinder<? super T> binder) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        ValidationRules.require(sql, value -> !value.isBlank(), "sql must not be blank");
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(binder, "binder");
        ValidationRules.require(batchSize, value -> value > 0, "batchSize must be positive");

        try (var statement = connection.prepareStatement(sql)) {
            var pending = 0;
            var affected = 0;
            for (var record : records) {
                binder.bind(statement, Objects.requireNonNull(record, "record"));
                statement.addBatch();
                pending++;
                if (pending == batchSize) {
                    affected = addCounts(affected, count(statement.executeBatch()));
                    pending = 0;
                }
            }
            if (pending > 0) {
                affected = addCounts(affected, count(statement.executeBatch()));
            }
            return affected;
        }
    }

    /**
     * Counts successful batch results, counting entries with unknown row counts
     * as one and rejecting failed, invalid or overflowing results.
     *
     * @param results JDBC update-count array
     * @return estimated affected-row count
     * @throws SQLException when JDBC reports an unsuccessful batch entry
     */
    private static int count(int[] results) throws SQLException {
        var affected = 0;
        for (var result : results) {
            if (result == Statement.EXECUTE_FAILED) {
                throw new SQLException("A JDBC batch entry failed");
            }
            if (result == Statement.SUCCESS_NO_INFO) {
                affected = addCounts(affected, 1);
            } else if (result < 0) {
                throw new SQLException("Unrecognised negative JDBC batch update count: " + result);
            } else {
                affected = addCounts(affected, result);
            }
        }
        return affected;
    }

    /**
     * Adds affected-row counts without silently wrapping the public int result.
     *
     * @param current accumulated row count
     * @param increment next successful row count
     * @return total affected rows
     * @throws SQLException if the count exceeds the supported int range
     */
    private static int addCounts(int current, int increment) throws SQLException {
        try {
            return Math.addExact(current, increment);
        } catch (ArithmeticException exception) {
            throw new SQLException("JDBC batch affected-row count exceeds Integer.MAX_VALUE.", exception);
        }
    }
}
