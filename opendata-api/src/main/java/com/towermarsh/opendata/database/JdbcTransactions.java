/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Shared transaction lifecycle for a caller-owned connection. An unresolved
 * transaction must never be implicitly committed by resetting auto-commit.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class JdbcTransactions {

    /** No-op callback used when no connection-scoped cleanup is required. */
    private static final JdbcConnectionCleanup NO_CLEANUP = connection -> {
    };

    /**
     * Creates a utility instance.
     */
    private JdbcTransactions() {
        // Utility class.
    }

    /**
     * Executes and commits work on a caller-owned connection without session
     * cleanup.
     *
     * @param <T> result type
     * @param connection caller-owned connection
     * @param transaction transactional work
     * @return committed result
     * @throws Exception if work, commit or restoration fails
     * @since 4.5.1
     */
    public static <T> T execute(Connection connection, JdbcTransaction<T> transaction) throws Exception {
        return execute(connection, transaction, NO_CLEANUP);
    }

    /**
     * Executes work and cleans up a resolved transaction before restoring
     * auto-commit. The caller must own the transaction; this method does not
     * support nesting. Transaction isolation is not changed. A manual-commit
     * connection must not contain unrelated pending work.
     *
     * @param <T> result type
     * @param connection caller-owned connection
     * @param transaction transactional work
     * @param cleanup connection-scoped cleanup
     * @return committed result
     * @throws Exception if work, commit or restoration fails
     */
    public static <T> T execute(Connection connection, JdbcTransaction<T> transaction,
            JdbcConnectionCleanup cleanup) throws Exception {
        return execute(connection, transaction, cleanup, false);
    }

    /**
     * Executes work only on an initially auto-commit connection.
     *
     * @param <T> result type
     * @param connection caller-owned connection
     * @param transaction transactional work
     * @return committed result
     * @throws Exception if connection state, work, commit or restoration fails
     * @since 4.5.1
     */
    public static <T> T executeFresh(Connection connection, JdbcTransaction<T> transaction) throws Exception {
        return execute(connection, transaction, NO_CLEANUP, true);
    }

    /**
     * Implements the shared lifecycle, optionally rejecting an existing
     * manual-commit connection.
     *
     * @param <T> result type
     * @param connection caller-owned connection
     * @param transaction transactional work
     * @param cleanup connection-scoped cleanup
     * @param requireAutoCommit whether the initial connection must be in
     * auto-commit mode
     * @return committed result
     * @throws Exception if transaction processing fails
     */
    private static <T> T execute(Connection connection, JdbcTransaction<T> transaction,
            JdbcConnectionCleanup cleanup, boolean requireAutoCommit) throws Exception {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(transaction, "transaction");
        Objects.requireNonNull(cleanup, "cleanup");
        boolean originalAutoCommit;
        try {
            originalAutoCommit = connection.getAutoCommit();
        } catch (SQLException | RuntimeException | Error failure) {
            abort(connection, failure);
            throw failure;
        }
        if (requireAutoCommit && !originalAutoCommit) {
            throw new SQLException("Configuration transaction requires an auto-commit connection.");
        }
        try {
            connection.setAutoCommit(false);
        } catch (SQLException | RuntimeException | Error failure) {
            abort(connection, failure);
            throw failure;
        }
        T result;
        try {
            result = transaction.execute(connection);
            connection.commit();
        } catch (Exception | Error failure) {
            if (rollback(connection, failure)) {
                try {
                    restore(connection, cleanup, originalAutoCommit);
                } catch (SQLException | RuntimeException | Error restoreFailure) {
                    suppress(failure, restoreFailure);
                }
            }
            throw failure;
        }
        // A failure here is post-commit: never imply that committed work was rolled back.
        restore(connection, cleanup, originalAutoCommit);
        return result;
    }

    /**
     * Attempts rollback and aborts an unresolved connection on failure.
     *
     * @param connection transaction connection
     * @param primary original transaction failure
     * @return true if rollback succeeded
     */
    private static boolean rollback(Connection connection, Throwable primary) {
        try {
            connection.rollback();
            return true;
        } catch (SQLException | RuntimeException | Error failure) {
            suppress(primary, failure);
            abort(connection, primary);
            return false;
        }
    }

    /**
     * Cleans up resolved work and restores original auto-commit mode. A failed
     * cleanup or restoration leaves the session unsafe for reuse.
     *
     * @param connection resolved transaction connection
     * @param cleanup connection-scoped cleanup
     * @param originalAutoCommit initial auto-commit mode
     * @throws SQLException if cleanup or restoration fails
     */
    private static void restore(Connection connection, JdbcConnectionCleanup cleanup,
            boolean originalAutoCommit) throws SQLException {
        try {
            cleanup.cleanup(connection);
            connection.setAutoCommit(originalAutoCommit);
        } catch (SQLException | RuntimeException | Error failure) {
            abort(connection, failure);
            throw failure;
        }
    }

    /**
     * Requests physical connection termination without masking the original
     * error. The connection owner must still close the borrowed handle.
     *
     * @param connection unsafe connection
     * @param primary original failure
     */
    private static void abort(Connection connection, Throwable primary) {
        try {
            connection.abort(Runnable::run);
        } catch (SQLException | RuntimeException | Error failure) {
            suppress(primary, failure);
        }
    }

    /**
     * Attaches secondary failure details without self-suppression.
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
