/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcBatchExecutor;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.database.JdbcTransactions;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Loads and stores configuration properties in SQL Server.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class JdbcConfigurationPropertiesSource
        implements ConfigurationPropertiesSource {

    /**
     * Reads application property values and encryption flags in key order.
     */
    private static final String SELECT_APPLICATION_SQL
            = """
            SELECT [property_key], [property_value], [is_encrypted]
              FROM [core].[application_property]
             ORDER BY [property_key]
            """;
    /**
     * Reads the selected plugin's property values in key order.
     */
    private static final String SELECT_PLUGIN_SQL
            = """
            SELECT [property_key], [property_value]
              FROM [core].[plugin_property]
             WHERE [plugin_id] = ?
             ORDER BY [property_key]
            """;
    /**
     * Inserts or updates an application property by its key, including
     * encryption metadata.
     */
    private static final String UPSERT_APPLICATION_SQL
            = """
            MERGE [core].[application_property] AS target
            USING (SELECT ? AS [property_key], ? AS [property_value], ? AS [is_encrypted], ? AS [updated_at]) AS source
               ON target.[property_key] = source.[property_key]
            WHEN MATCHED THEN
                UPDATE SET [property_value] = source.[property_value],
                           [is_encrypted] = source.[is_encrypted],
                           [updated_at] = source.[updated_at]
            WHEN NOT MATCHED THEN
                INSERT ([property_key], [property_value], [is_encrypted], [updated_at])
                VALUES (source.[property_key], source.[property_value], source.[is_encrypted], source.[updated_at]);
            """;
    /**
     * Inserts or updates a plugin property by plugin identifier and property
     * key.
     */
    private static final String UPSERT_PLUGIN_SQL
            = """
            MERGE [core].[plugin_property] AS target
            USING (SELECT ? AS [plugin_id], ? AS [property_key], ? AS [property_value], ? AS [updated_at]) AS source
               ON target.[plugin_id] = source.[plugin_id]
              AND target.[property_key] = source.[property_key]
            WHEN MATCHED THEN
                UPDATE SET [property_value] = source.[property_value],
                           [updated_at] = source.[updated_at]
            WHEN NOT MATCHED THEN
                INSERT ([plugin_id], [property_key], [property_value], [updated_at])
                VALUES (source.[plugin_id], source.[property_key], source.[property_value], source.[updated_at]);
            """;
    /**
     * Deletes properties belonging to the selected plugin.
     */
    private static final String DELETE_PLUGIN_SQL
            = """
            DELETE FROM [core].[plugin_property]
             WHERE [plugin_id] = ?
            """;

    /**
     * Commits a multi-statement configuration change atomically and restores
     * the connection's original auto-commit setting for pooled reuse.
     *
     * @param connection borrowed JDBC connection
     * @param work operations to execute in one transaction
     * @throws SQLException if the transaction fails
     */
    private static void inTransaction(Connection connection, SqlWork work)
            throws SQLException {
        try {
            JdbcTransactions.execute(connection, current -> {
                work.run();
                return null;
            });
        } catch (SQLException | RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new SQLException("Unexpected checked transaction failure", exception);
        }
    }

    /**
     * Resource manager supplying connections for configuration reads and
     * writes.
     */
    private final DatabaseResourceManager database;

    /**
     * Creates the source.
     *
     * @param database database resource manager
     */
    public JdbcConfigurationPropertiesSource(DatabaseResourceManager database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * {@inheritDoc}
     *
     * @return result of load application properties
     */
    @Override
    public Map<String, String> loadApplicationProperties() {
        return readApplicationProperties();
    }

    /**
     * {@inheritDoc}
     *
     * @param pluginId requested plugin id
     * @return result of load plugin properties
     */
    @Override
    public Map<String, String> loadPluginProperties(String pluginId) {
        var properties = readPluginProperties(pluginId);
        if (properties.isEmpty()) {
            throw new ConfigurationException("No database configuration exists for plugin: " + pluginId);
        }
        return properties;
    }

    /**
     * Upserts application properties.
     *
     * @param values property values
     * @param encryptedKeys keys whose values are encrypted
     */
    public void saveApplicationProperties(
            Map<String, String> values,
            List<String> encryptedKeys) {
        Objects.requireNonNull(values, "values");
        var encryptedLookup = List.copyOf(encryptedKeys);
        try (var connection = database.getConnection()) {
            inTransaction(connection, () -> {
                var updatedAt = LocalDateTime.now();
                JdbcBatchExecutor.executeLong(connection, UPSERT_APPLICATION_SQL, values.entrySet(),
                        Math.max(1, values.size()), (statement, entry) -> {
                    statement.setString(1, ConfigurationValidation.storedKey(entry.getKey()));
                    statement.setNString(2, ConfigurationPropertyReader.validateUnicode(entry.getValue()));
                    statement.setBoolean(3, encryptedLookup.contains(entry.getKey()));
                    statement.setObject(4, updatedAt);
                });
            });
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to store application properties.", exception);
        }
    }

    /**
     * Replaces all stored properties for one plugin.
     *
     * @param pluginId plugin identifier
     * @param values plugin properties
     */
    public void savePluginProperties(String pluginId, Map<String, String> values) {
        Objects.requireNonNull(pluginId, "pluginId");
        Objects.requireNonNull(values, "values");
        try (var connection = database.getConnection()) {
            inTransaction(connection, () -> {
                JdbcQueries.update(connection, DELETE_PLUGIN_SQL,
                        statement -> statement.setString(1, ConfigurationValidation.storedPluginId(pluginId)));
                var updatedAt = LocalDateTime.now();
                JdbcBatchExecutor.executeLong(connection, UPSERT_PLUGIN_SQL, values.entrySet(),
                        Math.max(1, values.size()), (statement, entry) -> {
                    statement.setString(1, ConfigurationValidation.storedPluginId(pluginId));
                    statement.setString(2, ConfigurationValidation.storedKey(entry.getKey()));
                    statement.setNString(3, ConfigurationPropertyReader.validateUnicode(entry.getValue()));
                    statement.setObject(4, updatedAt);
                });
            });
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to store properties for plugin: " + pluginId, exception);
        }
    }

    /**
     * Reads application properties.
     *
     * @return stored application properties
     */
    private Map<String, String> readApplicationProperties() {
        try (var connection = database.getConnection()) {
            return JdbcQueries.query(connection, SELECT_APPLICATION_SQL, resultSet -> {
                Map<String, String> values = new LinkedHashMap<>();
                while (resultSet.next()) {
                    var key = resultSet.getString(1);
                    var value = resultSet.getNString(2);
                    var encrypted = resultSet.getBoolean(3);
                    // Retain the self-describing cipher prefix. Legacy unprefixed
                    // database values must be re-registered, not guessed as AES.
                    if (encrypted && value != null
                            && !value.startsWith(AesConfigurationPasswordCipher.ENCRYPTED_PREFIX)
                            && !value.startsWith("{enc}")) {
                        throw new ConfigurationException(
                                "Encrypted database property has no supported cipher prefix: " + key
                                + ". Re-register application configuration.");
                    }
                    values.put(key, value);
                }
                return values;
            });
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to load application properties.", exception);
        }
    }

    /**
     * Reads plugin properties for one plugin.
     *
     * @param pluginId plugin identifier
     * @return stored plugin properties
     */
    private Map<String, String> readPluginProperties(String pluginId) {
        try (var connection = database.getConnection()) {
            return JdbcQueries.query(connection, SELECT_PLUGIN_SQL,
                    statement -> statement.setString(1, ConfigurationValidation.storedPluginId(pluginId)), resultSet -> {
                        Map<String, String> values = new LinkedHashMap<>();
                        while (resultSet.next()) {
                            values.put(resultSet.getString(1), resultSet.getNString(2));
                        }
                        return values;
                    });
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to load plugin properties for: " + pluginId, exception);
        }
    }

    /**
     * Transaction callback that can report a checked SQL failure.
     */
    @FunctionalInterface
    private interface SqlWork {

        /**
         * Run.
         *
         * @throws SQLException if run fails
         */
        void run() throws SQLException;
    }

}
