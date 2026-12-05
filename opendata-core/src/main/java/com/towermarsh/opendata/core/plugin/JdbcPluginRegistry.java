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
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Persistent SQL Server plugin registry and administration service.
 *
 * <p>Plugin metadata is stored in {@code core.plugin_registry}; complete
 * definition properties are stored in {@code core.plugin_property}.</p>
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.4.0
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
    private static final String SELECT_ENABLED_SQL = """
            SELECT [is_enabled]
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
    private static final String UPSERT_REGISTRY_SQL = """
            MERGE [core].[plugin_registry] AS target
            USING (SELECT ? AS [plugin_id], ? AS [display_name], ? AS [description],
                          ? AS [implementation_class], ? AS [is_enabled],
                          ? AS [configuration_version], ? AS [updated_at]) AS source
               ON target.[plugin_id] = source.[plugin_id]
            WHEN MATCHED THEN
                UPDATE SET [display_name] = source.[display_name],
                           [description] = source.[description],
                           [implementation_class] = source.[implementation_class],
                           [configuration_version] = source.[configuration_version],
                           [updated_at] = source.[updated_at]
            WHEN NOT MATCHED THEN
                INSERT ([plugin_id], [display_name], [description],
                        [implementation_class], [is_enabled],
                        [configuration_version], [registered_at], [updated_at])
                VALUES (source.[plugin_id], source.[display_name], source.[description],
                        source.[implementation_class], source.[is_enabled],
                        source.[configuration_version], source.[updated_at], source.[updated_at]);
            """;
    private static final String DELETE_PROPERTIES_SQL = """
            DELETE FROM [core].[plugin_property] WHERE [plugin_id] = ?
            """;
    private static final String INSERT_PROPERTY_SQL = """
            INSERT INTO [core].[plugin_property]
                   ([plugin_id], [property_key], [property_value], [updated_at])
            VALUES (?, ?, ?, ?)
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
    public JdbcPluginRegistry(final DatabaseResourceManager database) {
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
    public Optional<PluginDescriptor> find(final String pluginId) {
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
    public PluginDescriptor requireEnabled(final String pluginId) {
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
     * Registers or replaces one plugin and its complete property set.
     *
     * @param descriptor plugin metadata
     * @param properties complete plugin definition properties
     */
    public void register(
            final PluginDescriptor descriptor,
            final Map<String, String> properties) {
        Objects.requireNonNull(descriptor, "descriptor");
        Objects.requireNonNull(properties, "properties");
        try (var connection = database.getConnection()) {
            inTransaction(connection, () -> {
                upsertDescriptor(connection, descriptor);
                var persistedEnabled = readEnabled(connection, descriptor.id());
                Map<String, String> persistedProperties = new LinkedHashMap<>(properties);
                persistedProperties.put("plugin.enabled", Boolean.toString(persistedEnabled));
                replaceProperties(connection, descriptor.id(), persistedProperties);
            });
        } catch (SQLException exception) {
            throw new DatabaseAccessException(
                    "Unable to register plugin: " + descriptor.id(), exception);
        }
    }

    /**
     * Runs the plugin's own {@code RegisterPlugin} hook so that its database
     * schema and tables exist before the plugin is recorded as registered.
     *
     * @param descriptor plugin metadata
     */
    public void installPluginSchema(final PluginDescriptor descriptor) {
        new PluginRegistrarLocator().install(descriptor, database);
    }

    /**
     * Removes one plugin and its stored configuration.
     *
     * @param pluginId registered plugin id
     */
    public void unregister(final String pluginId) {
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
    public void setEnabled(final String pluginId, final boolean enabled) {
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
     * Returns read descriptor.
     *
     * @param resultSet input result set
     * @return result of read descriptor
     * @throws SQLException if read descriptor fails
     */
    private static PluginDescriptor readDescriptor(final java.sql.ResultSet resultSet)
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
     * Returns read enabled.
     *
     * @param connection input connection
     * @param pluginId requested plugin id
     * @return result of read enabled
     * @throws SQLException if read enabled fails
     */
    private static boolean readEnabled(
            final Connection connection,
            final String pluginId) throws SQLException {
        try (var statement = connection.prepareStatement(SELECT_ENABLED_SQL)) {
            statement.setString(1, pluginId);
            try (var resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new PluginRegistryException(
                            "Registered plugin could not be read back: " + pluginId);
                }
                return resultSet.getBoolean(1);
            }
        }
    }

    /**
     * Upsert enabled property.
     *
     * @param connection input connection
     * @param pluginId requested plugin id
     * @param enabled input enabled
     * @param updatedAt input updated at
     * @throws SQLException if upsert enabled property fails
     */
    private static void upsertEnabledProperty(
            final Connection connection,
            final String pluginId,
            final boolean enabled,
            final LocalDateTime updatedAt) throws SQLException {
        try (var statement = connection.prepareStatement(UPSERT_ENABLED_PROPERTY_SQL)) {
            statement.setString(1, pluginId);
            statement.setString(2, Boolean.toString(enabled));
            statement.setObject(3, updatedAt);
            statement.executeUpdate();
        }
    }

    /**
     * Upsert descriptor.
     *
     * @param connection input connection
     * @param descriptor input descriptor
     * @throws SQLException if upsert descriptor fails
     */
    private static void upsertDescriptor(
            final Connection connection,
            final PluginDescriptor descriptor) throws SQLException {
        try (var statement = connection.prepareStatement(UPSERT_REGISTRY_SQL)) {
            var updatedAt = LocalDateTime.now();
            statement.setString(1, descriptor.id());
            statement.setString(2, descriptor.displayName());
            statement.setString(3, descriptor.description());
            statement.setString(4, descriptor.implementationClass());
            statement.setBoolean(5, descriptor.enabled());
            statement.setInt(6, descriptor.configurationVersion());
            statement.setObject(7, updatedAt);
            statement.executeUpdate();
        }
    }

    /**
     * Replace properties.
     *
     * @param connection input connection
     * @param pluginId requested plugin id
     * @param properties input properties
     * @throws SQLException if replace properties fails
     */
    private static void replaceProperties(
            final Connection connection,
            final String pluginId,
            final Map<String, String> properties) throws SQLException {
        try (var delete = connection.prepareStatement(DELETE_PROPERTIES_SQL)) {
            delete.setString(1, pluginId);
            delete.executeUpdate();
        }
        try (var insert = connection.prepareStatement(INSERT_PROPERTY_SQL)) {
            var updatedAt = LocalDateTime.now();
            for (var entry : properties.entrySet()) {
                insert.setString(1, pluginId);
                insert.setString(2, entry.getKey());
                insert.setString(3, entry.getValue());
                insert.setObject(4, updatedAt);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    /**
     * In transaction.
     *
     * @param connection input connection
     * @param work input work
     * @throws SQLException if in transaction fails
     */
    private static void inTransaction(
            final Connection connection,
            final SqlWork work) throws SQLException {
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
     * Normalise id.
     *
     * @param pluginId requested plugin id
     * @return result of normalise id
     */
    private static String normaliseId(final String pluginId) {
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
         * Run.
         *
         * @throws SQLException if run fails
         */
        void run() throws SQLException;
    }
}
