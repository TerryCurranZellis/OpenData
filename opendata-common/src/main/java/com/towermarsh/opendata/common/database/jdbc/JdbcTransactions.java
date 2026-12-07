/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.database.jdbc;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Shared transaction lifecycle for a connection owned by the caller.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class JdbcTransactions {

    private JdbcTransactions() {
        // Utility class.
    }

    /**
     * Executes and commits work, rolls back failures and restores connection state.
     *
     * @param <T> result type
     * @param connection borrowed connection
     * @param transaction work to execute
     * @param cleanup connection-scoped cleanup
     * @return result of the transaction
     * @throws Exception if work or cleanup fails
     */
    @SuppressWarnings("ThrowFromFinallyBlock")
    static <T> T execute(Connection connection, JdbcTransaction<T> transaction,
            JdbcConnectionCleanup cleanup) throws Exception {
        var originalAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        Throwable primary = null;
        try {
            var result = transaction.execute(connection);
            connection.commit();
            return result;
        } catch (Exception | Error failure) {
            primary = failure;
            try {
                connection.rollback();
            } catch (SQLException | RuntimeException | Error rollbackFailure) {
                suppress(failure, rollbackFailure);
            }
            throw failure;
        } finally {
            var failure = restore(connection, cleanup, originalAutoCommit);
            if (failure != null) {
                if (primary != null) {
                    suppress(primary, failure);
                } else if (failure instanceof Error error) {
                    throw error;
                } else if (failure instanceof Exception exception) {
                    throw exception;
                }
            }
        }
    }

    /**
     * Attempts both cleanup actions even if the first fails.
     *
     * @param connection borrowed connection
     * @param cleanup connection-scoped cleanup
     * @param originalAutoCommit previous auto-commit state
     * @return first failure with any secondary failure suppressed, or null
     */
    private static Throwable restore(Connection connection, JdbcConnectionCleanup cleanup,
            boolean originalAutoCommit) {
        Throwable failure = null;
        try {
            cleanup.cleanup(connection);
        } catch (SQLException | RuntimeException | Error exception) {
            failure = exception;
        }
        try {
            connection.setAutoCommit(originalAutoCommit);
        } catch (SQLException | RuntimeException | Error exception) {
            if (failure == null) {
                failure = exception;
            } else {
                suppress(failure, exception);
            }
        }
        return failure;
    }

    /**
     * Attaches a secondary failure without attempting self-suppression.
     *
     * @param primary original failure
     * @param secondary additional failure
     */
    private static void suppress(Throwable primary, Throwable secondary) {
        if (primary != secondary) {
            primary.addSuppressed(secondary);
        }
    }
}
