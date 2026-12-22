/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Runs the common record-by-record upsert control flow using a typed adapter.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class JdbcUpsertExecutor {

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
            logger.log(Level.INFO, () -> pluginId + " load (dry run): records=" + formatInteger(records.size()));
            return new PluginMetrics(records.size(), 0, 0, records.size());
        }
        JdbcUpsertResult result;
        try (var connection = context.database().getConnection()) {
            result = JdbcTransactions.execute(connection,
                    current -> executeStatements(current, records, updateSql, insertSql,
                            updateBinder, insertBinder),
                    current -> {
                        // No connection-scoped state to remove.
                    });
        } catch (SQLException | RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new SQLException("Unable to execute prepared upsert", exception);
        }
        logger.log(Level.INFO, "{0} load: read={1}, inserted={2}, updated={3}",
                new Object[]{pluginId, formatInteger(records.size()), formatInteger(result.inserted()),
                    formatInteger(result.updated())});
        return new PluginMetrics(records.size(), result.inserted(), result.updated(), 0);
    }

    /**
     * Executes update/insert statements without owning the transaction.
     *
     * @param <T> record type
     * @param connection transaction connection
     * @param records records to persist
     * @param updateSql prepared update SQL
     * @param insertSql prepared insert SQL
     * @param updateBinder update parameter binding
     * @param insertBinder insert parameter binding
     * @return counts
     * @throws SQLException if binding, execution or statement closure fails
     */
    private static <T> JdbcUpsertResult executeStatements(Connection connection,
            Iterable<? extends T> records, String updateSql, String insertSql,
            JdbcStatementBinder<? super T> updateBinder,
            JdbcStatementBinder<? super T> insertBinder) throws SQLException {
        var inserted = 0L;
        var updated = 0L;
        // Both statements are closed before transaction commit.
        try (var update = connection.prepareStatement(updateSql); var insert = connection.prepareStatement(insertSql)) {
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
        return new JdbcUpsertResult(inserted, updated);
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
