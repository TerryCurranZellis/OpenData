/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import com.towermarsh.opendata.foundation.DataValues;
import java.util.Objects;

/**
 * Provides consistent JDBC transaction, rollback, and pooled-session cleanup.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class JdbcTransactionTemplate {

    /** No-op cleanup for transactions without connection-scoped state. */
    private static final JdbcConnectionCleanup NO_CLEANUP = connection -> {
        // No connection-scoped state to remove.
    };

    /** Resource manager supplying connections for transactional work. */
    private final DatabaseResourceManager database;

    /**
     * Creates a transaction template.
     *
     * @param database database resource manager
     */
    public JdbcTransactionTemplate(DatabaseResourceManager database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * Executes work in one transaction.
     *
     * @param failureMessage message used when checked database work fails
     * @param transaction transactional work
     * @param <T> result type
     * @return transaction result
     */
    public <T> T execute(
            String failureMessage,
            JdbcTransaction<T> transaction) {
        return execute(failureMessage, transaction, NO_CLEANUP);
    }

    /**
     * Executes work in one transaction and removes connection-scoped state
     * before returning the connection to its pool.
     *
     * @param failureMessage message used when checked database work fails
     * @param transaction transactional work
     * @param cleanup pooled-session cleanup
     * @param <T> result type
     * @return transaction result
     */
    public <T> T execute(
            String failureMessage,
            JdbcTransaction<T> transaction,
            JdbcConnectionCleanup cleanup) {
        DataValues.require(failureMessage, value -> !value.isBlank(),
                "failureMessage must not be blank");
        Objects.requireNonNull(transaction, "transaction");
        Objects.requireNonNull(cleanup, "cleanup");
        try (var connection = database.getConnection()) {
            return JdbcTransactions.execute(connection, transaction, cleanup);
        } catch (RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new DatabaseAccessException(failureMessage, exception);
        }
    }

}
