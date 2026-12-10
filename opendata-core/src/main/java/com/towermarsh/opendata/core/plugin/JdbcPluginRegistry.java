/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Persistent SQL Server plugin registry and lifecycle administration service.
 * New registrations are persisted through the guarded configuration registration service.
 *
 * <p>Plugin metadata is stored in {@code core.plugin_registry}; complete
 * definition properties are stored in {@code core.plugin_property}.</p>
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.5.0
 */
public final class JdbcPluginRegistry implements PluginRegistry {

    private static final String SELECT_ALL_SQL = """
            SELECT [plugin_id], [display_name], [description],
                   [implementation_class], [is_enabled], [configuration_version]
              FROM [core].[plugin_registry]
             ORDER BY [plugin_id]
            """;
    private static final String SELECT_ONE_SQL = """
            SELECT [plugin_id], [display_name], [description],
                   [implementation_class], [is_enabled], [configuration_version]
              FROM [core].[plugin_registry]
             WHERE [plugin_id] = ?
            """;
    private static final String UPSERT_ENABLED_PROPERTY_SQL = """
            MERGE [core].[plugin_property] AS target
            USING (SELECT ? AS [plugin_id], 'plugin.enabled' AS [property_key],
                          ? AS [property_value], ? AS [updated_at]) AS source
               ON target.[plugin_id] = source.[plugin_id]
              AND target.[property_key] = source.[property_key]
            WHEN MATCHED THEN
                UPDATE SET [property_value] = source.[property_value],
                           [updated_at] = source.[updated_at]
            WHEN NOT MATCHED THEN
                INSERT ([plugin_id], [property_key], [property_value], [updated_at])
                VALUES (source.[plugin_id], source.[property_key],
                        source.[property_value], source.[updated_at]);
            """;
    private static final String DELETE_PROPERTIES_SQL = """
            DELETE FROM [core].[plugin_property] WHERE [plugin_id] = ?
            """;
    private static final String DELETE_REGISTRY_SQL = """
            DELETE FROM [core].[plugin_registry] WHERE [plugin_id] = ?
            """;
    private static final String UPDATE_ENABLED_SQL = """
            UPDATE [core].[plugin_registry]
               SET [is_enabled] = ?, [updated_at] = ?
             WHERE [plugin_id] = ?
            """;

    private final DatabaseResourceManager database;

    /**
     * Creates a database-backed registry.
     *
     * @param database database resource manager
     */
    public JdbcPluginRegistry(DatabaseResourceManager database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * {@inheritDoc}
     *
     * @return result of list
     */
    @Override
    public List<PluginDescriptor> list() {
        try (var connection = database.getConnection();
                var statement = connection.prepareStatement(SELECT_ALL_SQL);
                var resultSet = statement.executeQuery()) {
            List<PluginDescriptor> plugins = new ArrayList<>();
            while (resultSet.next()) {
                plugins.add(readDescriptor(resultSet));
            }
            return List.copyOf(plugins);
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to list registered plugins.", exception);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @param pluginId requested plugin id
     * @return result of find
     */
    @Override
    public Optional<PluginDescriptor> find(String pluginId) {
        var id = normaliseId(pluginId);
        try (var connection = database.getConnection();
                var statement = connection.prepareStatement(SELECT_ONE_SQL)) {
            statement.setString(1, id);
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(readDescriptor(resultSet))
                        : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to find registered plugin: " + id, exception);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @param pluginId requested plugin id
     * @return result of require enabled
     */
    @Override
    public PluginDescriptor requireEnabled(String pluginId) {
        var descriptor = find(pluginId)
                .orElseThrow(() -> new PluginRegistryException(
                        "Plugin is not registered: " + normaliseId(pluginId)));
        if (!descriptor.enabled()) {
            throw new PluginRegistryException(
                    "Plugin is registered but disabled: " + descriptor.id());
        }
        return descriptor;
    }

    /**
     * Runs the plugin's own {@code RegisterPlugin} hook so that its database
     * schema and tables exist before the plugin is recorded as registered.
     *
     * @param descriptor plugin metadata
     */
    public void installPluginSchema(PluginDescriptor descriptor) {
        new PluginRegistrarLocator().install(descriptor, database);
    }

    /**
     * Removes one plugin and its stored configuration.
     *
     * @param pluginId registered plugin id
     */
    public void unregister(String pluginId) {
        var id = normaliseId(pluginId);
        try (var connection = database.getConnection()) {
            inTransaction(connection, () -> {
                try (var properties = connection.prepareStatement(DELETE_PROPERTIES_SQL)) {
                    properties.setString(1, id);
                    properties.executeUpdate();
                }
                try (var registry = connection.prepareStatement(DELETE_REGISTRY_SQL)) {
                    registry.setString(1, id);
                    if (registry.executeUpdate() == 0) {
                        throw new PluginRegistryException("Plugin is not registered: " + id);
                    }
                }
            });
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Unable to unregister plugin: " + id, exception);
        }
    }

    /**
     * Changes one registered plugin's enabled status.
     *
     * @param pluginId registered plugin id
     * @param enabled new enabled status
     */
    public void setEnabled(String pluginId,boolean enabled) {
        var id = normaliseId(pluginId);
        try (var connection = database.getConnection()) {
            inTransaction(connection, () -> {
                var updatedAt = LocalDateTime.now();
                try (var statement = connection.prepareStatement(UPDATE_ENABLED_SQL)) {
                    statement.setBoolean(1, enabled);
                    statement.setObject(2, updatedAt);
                    statement.setString(3, id);
                    if (statement.executeUpdate() == 0) {
                        throw new PluginRegistryException("Plugin is not registered: " + id);
                    }
                }
                upsertEnabledProperty(connection, id, enabled, updatedAt);
            });
        } catch (SQLException exception) {
            throw new DatabaseAccessException(
                    "Unable to %s plugin: %s".formatted(enabled ? "enable" : "disable", id),
                    exception);
        }
    }

    /**
     * Maps a registry result row to its immutable descriptor.
     *
     * @param resultSet current registry result row
     * @return registered plugin descriptor
     * @throws SQLException if the registry row cannot be read
     */
    private static PluginDescriptor readDescriptor(ResultSet resultSet)
            throws SQLException {
        return new PluginDescriptor(
                resultSet.getString("plugin_id"),
                resultSet.getString("display_name"),
                resultSet.getString("description"),
                resultSet.getString("implementation_class"),
                resultSet.getBoolean("is_enabled"),
                resultSet.getInt("configuration_version"));
    }

    /**
     * Keeps the stored enabled property consistent with the registry flag.
     *
     * @param connection transaction connection
     * @param pluginId requested plugin id
     * @param enabled requested enabled flag
     * @param updatedAt modification timestamp
     * @throws SQLException if the property cannot be persisted
     */
    private static void upsertEnabledProperty(
            Connection connection,
            String pluginId,
            boolean enabled,
            LocalDateTime updatedAt) throws SQLException {
        try (var statement = connection.prepareStatement(UPSERT_ENABLED_PROPERTY_SQL)) {
            statement.setString(1, pluginId);
            statement.setString(2, Boolean.toString(enabled));
            statement.setObject(3, updatedAt);
            statement.executeUpdate();
        }
    }

    /**
     * Executes a registry lifecycle operation within a JDBC transaction.
     *
     * @param connection input connection
     * @param work operation to execute
     * @throws SQLException if the database operation fails
     */
    private static void inTransaction(
            Connection connection,
            SqlWork work) throws SQLException {
        var originalAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            work.run();
            connection.commit();
        } catch (SQLException | RuntimeException exception) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    /**
     * Normalises a requested plugin identifier for registry lookup.
     *
     * @param pluginId requested plugin id
     * @return lowercase, trimmed identifier
     */
    private static String normaliseId(String pluginId) {
        var result = Objects.requireNonNull(pluginId, "pluginId")
                .trim().toLowerCase(Locale.ROOT);
        if (result.isBlank()) {
            throw new IllegalArgumentException("pluginId must not be blank.");
        }
        return result;
    }

    @FunctionalInterface
    private interface SqlWork {
        /**
         * Executes the registry transaction work.
         *
         * @throws SQLException if the operation fails
         */
        void run() throws SQLException;
    }
}
