/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.database.jdbc;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.List;
import java.util.logging.Logger;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Runs the common record-by-record upsert control flow using a typed adapter.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.4.0
 */
public class JdbcUpsertExecutor {

    /**
     * Creates a jdbc upsert executor instance.
     */
    private JdbcUpsertExecutor() {
        // Utility class.
    }

    /**
     * Inserts or updates every supplied record.
     *
     * @param connection open transaction connection
     * @param records records to process, including subtypes of the adapter type
     * @param context operation context
     * @param adapter record-specific SQL adapter accepting these records
     * @param <T> record type
     * @param <C> context type
     * @return upsert counts
     * @throws SQLException when persistence fails
     */
    public static <T, C> JdbcUpsertResult execute(
            Connection connection,
            Iterable<? extends T> records,
            C context,
            JdbcUpsertAdapter<? super T, C> adapter) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(adapter, "adapter");

        var inserted = 0L;
        var updated = 0L;
        for (var record : records) {
            var requiredRecord = Objects.requireNonNull(record, "record");
            if (adapter.exists(connection, requiredRecord, context)) {
                adapter.update(connection, requiredRecord, context);
                updated++;
            } else {
                adapter.insert(connection, requiredRecord, context);
                inserted++;
            }
        }
        return new JdbcUpsertResult(inserted, updated);
    }

    /**
     * Updates each record, inserting it when the update affects no rows. A dry
     * run never borrows a connection. The entire input is one transaction.
     *
     * @param <T> record type
     * @param records records to persist
     * @param context run context
     * @param updateSql prepared update SQL
     * @param insertSql prepared insert SQL
     * @param updateBinder binds the update parameters
     * @param insertBinder binds the insert parameters
     * @param logger provider logger
     * @param pluginId provider identifier
     * @return read, inserted, updated and skipped metrics
     * @throws SQLException when persistence fails
     * @since 4.4.0
     */
    public static <T> PluginMetrics executePrepared(
            List<T> records,
            PluginExecutionContext context,
            String updateSql,
            String insertSql,
            JdbcStatementBinder<? super T> updateBinder,
            JdbcStatementBinder<? super T> insertBinder,
            Logger logger,
            String pluginId) throws SQLException {
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(context, "context");
        if (context.dryRun()) {
            logger.info(() -> pluginId + " load (dry run): records=" + records.size());
            return new PluginMetrics(records.size(), 0, 0, records.size());
        }
        var inserted = 0L;
        var updated = 0L;
        try (var connection = context.database().getConnection()) {
            var original = connection.getAutoCommit();
            connection.setAutoCommit(false);
            Throwable failure = null;
            try {
                // Close both statements before committing so that a close failure
                // cannot report a failed load after its data has been committed.
                try (var update
                        = connection.prepareStatement(updateSql); var insert
                        = connection.prepareStatement(insertSql)) {
                    for (var record : records) {
                        updateBinder.bind(update, record);
                        if (update.executeUpdate() > 0) {
                            updated++;
                        } else {
                            insertBinder.bind(insert, record);
                            insert.executeUpdate();
                            inserted++;
                        }
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException | Error exception) {
                failure = exception;
                try {
                    connection.rollback();
                } catch (SQLException | RuntimeException | Error rollbackFailure) {
                    if (rollbackFailure != exception) {
                        exception.addSuppressed(rollbackFailure);
                    }
                }
                throw exception;
            } finally {
                try {
                    connection.setAutoCommit(original);
                } catch (SQLException | RuntimeException | Error restoreFailure) {
                    if (failure == null) {
                        throw restoreFailure;
                    }
                    if (restoreFailure != failure) {
                        failure.addSuppressed(restoreFailure);
                    }
                }
            }
        }
        logger.info("%s load: read=%d, inserted=%d, updated=%d"
                .formatted(pluginId, records.size(), inserted, updated));
        return new PluginMetrics(records.size(), inserted, updated, 0);
    }

    /**
     * Binds nullable decimal measures at consecutive JDBC parameter positions.
     *
     * @param statement destination prepared statement
     * @param first one-based position of the first parameter
     * @param values nullable numeric measures
     * @throws SQLException when binding fails
     * @since 4.4.0
     */
    public static void bindNullableDecimals(
            PreparedStatement statement,
            int first,
            List<? extends Number> values) throws SQLException {
        for (var i = 0; i < values.size(); i++) {
            var value = values.get(i);
            if (value == null) {
                statement.setNull(first + i, Types.DECIMAL);
            } else {
                statement.setDouble(first + i, value.doubleValue());
            }
        }
    }
}
