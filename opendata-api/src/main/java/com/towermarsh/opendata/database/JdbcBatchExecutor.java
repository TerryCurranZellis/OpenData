/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import com.towermarsh.opendata.foundation.DataValues;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Executes typed prepared-statement batches and validates their update counts.
 * Owns the prepared statement, never the supplied connection or transaction.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class JdbcBatchExecutor {

    /** Prevents instantiation of this utility class. */
    private JdbcBatchExecutor() {
        // Utility class.
    }

    /**
     * Executes bounded batches with an int affected-row count.
     *
     * @param <T> record type
     * @param connection caller-owned connection
     * @param sql parameterised SQL
     * @param records records to bind
     * @param batchSize maximum records per execution
     * @param binder typed parameter binding
     * @return affected-row count, estimating unknown successes as one
     * @throws SQLException if binding, execution, counting or statement closure
     * fails
     */
    public static <T> int execute(Connection connection, String sql,
            Iterable<? extends T> records, int batchSize, JdbcStatementBinder<? super T> binder)
            throws SQLException {
        return Math.toIntExact(executeBatches(connection, sql, records, batchSize, binder, Integer.MAX_VALUE));
    }

    /**
     * Executes bounded batches with a long affected-row count.
     *
     * @param <T> record type
     * @param connection caller-owned connection
     * @param sql parameterised SQL
     * @param records records to bind
     * @param batchSize maximum records per execution
     * @param binder typed parameter binding
     * @return affected-row count, estimating unknown successes as one
     * @throws SQLException if binding, execution, counting or statement closure
     * fails
     * @since 4.5.1
     */
    public static <T> long executeLong(Connection connection, String sql,
            Iterable<? extends T> records, int batchSize, JdbcStatementBinder<? super T> binder)
            throws SQLException {
        return executeBatches(connection, sql, records, batchSize, binder, Long.MAX_VALUE);
    }

    /**
     * Executes the shared batch loop with the selected result-range limit.
     *
     * @param <T> record type
     * @param connection caller-owned connection
     * @param sql parameterised SQL
     * @param records records to bind
     * @param batchSize maximum records per execution
     * @param binder typed parameter binding
     * @param maximumCount maximum supported cumulative result
     * @return affected-row count
     * @throws SQLException if execution or count validation fails
     */
    private static <T> long executeBatches(Connection connection, String sql,
            Iterable<? extends T> records, int batchSize, JdbcStatementBinder<? super T> binder,
            long maximumCount) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        DataValues.require(sql, value -> !value.isBlank(), "sql must not be blank");
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(binder, "binder");
        DataValues.require(batchSize, value -> value > 0, "batchSize must be positive");

        try (var statement = connection.prepareStatement(sql)) {
            var pending = 0;
            var affected = 0L;
            for (var record : records) {
                binder.bind(statement, Objects.requireNonNull(record, "record"));
                statement.addBatch();
                pending++;
                if (pending == batchSize) {
                    affected = count(affected, statement.executeBatch(), pending, maximumCount);
                    pending = 0;
                }
            }
            if (pending > 0) {
                affected = count(affected, statement.executeBatch(), pending, maximumCount);
            }
            return affected;
        }
    }

    /**
     * Validates one result per submitted command and accumulates successful
     * counts.
     *
     * @param affected previously accumulated count
     * @param results returned update counts
     * @param pending submitted command count
     * @param maximumCount supported result limit
     * @return cumulative affected rows
     * @throws SQLException on failure, invalid counts or overflow
     */
    private static long count(long affected, int[] results, int pending, long maximumCount) throws SQLException {
        if (results == null || results.length != pending) {
            throw new SQLException("JDBC batch did not return one update count per submitted command");
        }
        var total = affected;
        for (var result : results) {
            if (result == Statement.EXECUTE_FAILED) {
                throw new SQLException("A JDBC batch entry failed");
            }
            if (result < 0 && result != Statement.SUCCESS_NO_INFO) {
                throw new SQLException("Unrecognised negative JDBC batch update count: " + result);
            }
            var increment = result == Statement.SUCCESS_NO_INFO ? 1L : result;
            if (increment > maximumCount - total) {
                throw new SQLException("JDBC batch affected-row count exceeds " + maximumCount);
            }
            total += increment;
        }
        return total;
    }
}
