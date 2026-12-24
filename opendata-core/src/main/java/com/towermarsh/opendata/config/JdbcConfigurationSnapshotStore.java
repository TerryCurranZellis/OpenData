/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcBatchExecutor;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.database.JdbcTransactions;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transaction-scoped reads and guarded registration, synchronisation, editing
 * and recovery persistence.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class JdbcConfigurationSnapshotStore {

    /**
     * Inserts a previously absent registry row and its complete definition.
     *
     * @param connection locked transaction connection
     * @param state validated new registration
     * @throws SQLException if registry or property insertion fails
     */
    private static void insertRegistration(Connection connection,
            ConfigurationDatabaseSnapshot.PluginState state) throws SQLException {
        var descriptor = state.descriptor();
        var count = JdbcQueries.update(connection, """
                INSERT INTO core.plugin_registry
                    (plugin_id, display_name, description, implementation_class, is_enabled, configuration_version)
                VALUES (?, ?, ?, ?, ?, ?)
                """, statement -> {
            statement.setString(1, ConfigurationValidation.storedPluginId(descriptor.id()));
            statement.setNString(2, ConfigurationValidation.storedText(descriptor.displayName(), 200, "display name"));
            statement.setNString(3, ConfigurationValidation.storedText(descriptor.description(), 1000, "description"));
            statement.setString(4, ConfigurationValidation.storedCode(
                    descriptor.implementationClass(), 500, "implementation class"));
            statement.setBoolean(5, descriptor.enabled());
            statement.setInt(6, descriptor.configurationVersion());
        });
        requireOne(count);
        insertPlugins(connection, Map.of(descriptor.id(), state.properties()));
    }

    /**
     * Restores selected application values and original encryption flags.
     * Deletes only keys absent from the proposed snapshot.
     *
     * @param connection locked transaction connection
     * @param before captured properties
     * @param after validated replacement properties
     * @throws SQLException on SQL failure or unexpected row count
     */
    private static void recoverApplication(Connection connection,
            Map<String, ConfigurationDatabaseSnapshot.StoredProperty> before,
            Map<String, ConfigurationDatabaseSnapshot.StoredProperty> after) throws SQLException {
        if (before.equals(after)) {
            return;
        }
        try (var remove = connection.prepareStatement("""
                DELETE FROM core.application_property WHERE property_key = ?
                """); var insert = connection.prepareStatement("""
                INSERT INTO core.application_property (property_key, property_value, is_encrypted, updated_at)
                VALUES (?, ?, ?, SYSUTCDATETIME())
                """); var update = connection.prepareStatement("""
                UPDATE core.application_property SET property_value = ?, is_encrypted = ?, updated_at = SYSUTCDATETIME()
                WHERE property_key = ?
                """)) {
            for (var key : before.keySet().stream().sorted().toList()) {
                if (!after.containsKey(key)) {
                    remove.setString(1, ConfigurationValidation.storedKey(key));
                    requireOne(remove.executeUpdate());
                }
            }
            for (var key : after.keySet().stream().sorted().toList()) {
                var value = after.get(key);
                if (!before.containsKey(key)) {
                    insert.setString(1, ConfigurationValidation.storedKey(key));
                    insert.setNString(2, ConfigurationPropertyReader.validateUnicode(value.value()));
                    insert.setBoolean(3, value.encrypted());
                    requireOne(insert.executeUpdate());
                } else if (!Objects.equals(before.get(key), value)) {
                    update.setNString(1, ConfigurationPropertyReader.validateUnicode(value.value()));
                    update.setBoolean(2, value.encrypted());
                    update.setString(3, ConfigurationValidation.storedKey(key));
                    requireOne(update.executeUpdate());
                }
            }
        }
    }

    /**
     * Restores saved registry presentation metadata and enabled state after the
     * property/version update. Implementation identity remains unchanged.
     *
     * @param connection locked transaction connection
     * @param descriptor validated saved registry metadata
     * @throws SQLException on SQL failure or missing registry entry
     */
    private static void recoverRegistry(Connection connection, PluginDescriptor descriptor) throws SQLException {
        var count = JdbcQueries.update(connection, """
                UPDATE core.plugin_registry SET display_name = ?, description = ?, is_enabled = ?,
                    updated_at = SYSUTCDATETIME()
                WHERE plugin_id = ? AND configuration_version = ?
                """, statement -> {
            statement.setNString(1, ConfigurationValidation.storedText(descriptor.displayName(), 200, "display name"));
            statement.setNString(2, ConfigurationValidation.storedText(descriptor.description(), 1000, "description"));
            statement.setBoolean(3, descriptor.enabled());
            statement.setString(4, ConfigurationValidation.storedPluginId(descriptor.id()));
            statement.setInt(5, descriptor.configurationVersion());
        });
        requireOne(count);
    }

    /**
     * Rejects unexpected affected row counts.
     *
     * @param count affected rows
     * @throws SQLException unless exactly one row was affected
     */
    private static void requireOne(int count) throws SQLException {
        if (count != 1) {
            throw new SQLException("Expected configuration row was not changed.");
        }
    }

    /**
     * Updates existing property values only, preserving encryption flags,
     * registry metadata and configuration versions.
     *
     * @param connection locked transaction connection
     * @param scope application or plugin scope
     * @param changes validated replacements
     * @throws SQLException on SQL failure or missing row
     */
    private static void updateEditedValues(Connection connection, String scope,
            Map<String, String> changes) throws SQLException {
        var application = "application".equals(scope);
        var sql = application ? """
                UPDATE core.application_property SET property_value = ?, updated_at = SYSUTCDATETIME()
                WHERE property_key = ? AND is_encrypted = 0
                """ : """
                UPDATE core.plugin_property SET property_value = ?, updated_at = SYSUTCDATETIME()
                WHERE property_key = ? AND plugin_id = ?
                """;
        try (var statement = connection.prepareStatement(sql)) {
            for (var key : changes.keySet().stream().sorted().toList()) {
                statement.setNString(1, ConfigurationPropertyReader.validateUnicode(changes.get(key)));
                statement.setString(2, ConfigurationValidation.storedKey(key));
                if (!application) {
                    statement.setString(3, ConfigurationValidation.storedPluginId(scope.substring(7)));
                }
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Expected editable property was not updated.");
                }
            }
        }
    }

    /**
     * Applies only the validated key-level differences and version change.
     * Registry enabled status, display metadata and implementation are not
     * updated.
     *
     * @param connection locked transaction connection
     * @param before captured plugin state
     * @param after validated migrated plugin state
     * @throws SQLException on SQL failure
     */
    private static void updatePlugin(Connection connection, ConfigurationDatabaseSnapshot.PluginState before,
            ConfigurationDatabaseSnapshot.PluginState after) throws SQLException {
        var id = before.descriptor().id();
        try (var remove = connection.prepareStatement("""
                DELETE FROM core.plugin_property WHERE plugin_id = ? AND property_key = ?
                """); var update = connection.prepareStatement("""
                UPDATE core.plugin_property SET property_value = ?, updated_at = SYSUTCDATETIME()
                WHERE plugin_id = ? AND property_key = ?
                """)) {
            var additions = new LinkedHashMap<String, String>();
            for (var key : before.properties().keySet().stream().sorted().toList()) {
                if (!after.properties().containsKey(key)) {
                    remove.setString(1, ConfigurationValidation.storedPluginId(id));
                    remove.setString(2, ConfigurationValidation.storedKey(key));
                    if (remove.executeUpdate() != 1) {
                        throw new SQLException("Expected legacy configuration row was not removed.");
                    }
                }
            }
            for (var key : after.properties().keySet().stream().sorted().toList()) {
                var value = after.properties().get(key);
                if (!before.properties().containsKey(key)) {
                    additions.put(key, value);
                } else if (!Objects.equals(value, before.properties().get(key))) {
                    update.setNString(1, ConfigurationPropertyReader.validateUnicode(value));
                    update.setString(2, ConfigurationValidation.storedPluginId(id));
                    update.setString(3, ConfigurationValidation.storedKey(key));
                    if (update.executeUpdate() != 1) {
                        throw new SQLException("Expected configuration row was not updated.");
                    }
                }
            }
            if (!additions.isEmpty()) {
                insertPlugins(connection, Map.of(id, additions));
            }
        }
        if (before.descriptor().configurationVersion() == after.descriptor().configurationVersion()) {
            return;
        }
        var count = JdbcQueries.update(connection, """
                UPDATE core.plugin_registry SET configuration_version = ?, updated_at = SYSUTCDATETIME()
                WHERE plugin_id = ? AND configuration_version = ?
                """, statement -> {
            statement.setInt(1, after.descriptor().configurationVersion());
            statement.setString(2, ConfigurationValidation.storedPluginId(id));
            statement.setInt(3, before.descriptor().configurationVersion());
        });
        if (count != 1) {
            throw new SQLException("Expected registry version was not updated.");
        }
    }

    /**
     * Reads selected scopes under update/range locks held until transaction
     * completion. Registry reads precede plugin-property reads in id order.
     *
     * @param connection transaction connection
     * @param application include application settings
     * @param ids selected plugin ids
     * @param allPlugins whether to include all registry entries
     * @return consistent snapshot
     * @throws SQLException on database failure
     */
    private static ConfigurationDatabaseSnapshot read(Connection connection, boolean application,
            List<String> ids, boolean allPlugins) throws SQLException {
        var identity = JdbcQueries.query(connection,
                "SELECT CONVERT(nvarchar(128), SERVERPROPERTY('ServerName')), DB_NAME()", rows -> {
                    if (!rows.next()) {
                        throw new SQLException("Unable to resolve configuration database identity.");
                    }
                    return new DatabaseIdentity(rows.getNString(1), rows.getNString(2));
                });
        var settings = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.StoredProperty>();
        if (application) {
            JdbcQueries.query(connection, """
                    SELECT property_key, property_value, is_encrypted
                    FROM core.application_property WITH (UPDLOCK, HOLDLOCK)
                    ORDER BY property_key
                    """, rows -> {
                while (rows.next()) {
                    settings.put(rows.getString(1),
                            new ConfigurationDatabaseSnapshot.StoredProperty(rows.getNString(2), rows.getBoolean(3)));
                }
                return null;
            });
        }
        var plugins = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.PluginState>();
        if (allPlugins || !ids.isEmpty()) {
            List<PluginDescriptor> descriptors = JdbcQueries.query(connection, """
                    SELECT plugin_id, display_name, description, implementation_class, is_enabled, configuration_version
                    FROM core.plugin_registry WITH (UPDLOCK, HOLDLOCK)
                    ORDER BY plugin_id
                    """, rows -> {
                var found = new ArrayList<PluginDescriptor>();
                while (rows.next()) {
                    if (allPlugins || ids.contains(rows.getString(1))) {
                        found.add(new PluginDescriptor(rows.getString(1), rows.getNString(2),
                                rows.getNString(3), rows.getString(4), rows.getBoolean(5), rows.getInt(6)));
                    }
                }
                return found;
            });
            for (var descriptor : descriptors) {
                Map<String, String> properties = JdbcQueries.query(connection, """
                        SELECT property_key, property_value
                        FROM core.plugin_property WITH (UPDLOCK, HOLDLOCK)
                        WHERE plugin_id = ? ORDER BY property_key
                        """, statement -> statement.setString(1,
                        ConfigurationValidation.storedPluginId(descriptor.id())), rows -> {
                    var values = new LinkedHashMap<String, String>();
                    while (rows.next()) {
                        values.put(rows.getString(1), rows.getNString(2));
                    }
                    return values;
                });
                plugins.put(descriptor.id(), new ConfigurationDatabaseSnapshot.PluginState(descriptor, properties));
            }
            if (!allPlugins && !plugins.keySet().containsAll(ids)) {
                throw new ConfigurationException("A selected plugin is not registered.");
            }
        }
        return new ConfigurationDatabaseSnapshot(identity.server(), identity.name(), application, allPlugins, settings, plugins);
    }

    /**
     * Inserts absent application keys without changing existing encryption
     * flags.
     *
     * @param connection transaction connection
     * @param additions validated release defaults
     * @throws SQLException on insertion failure
     */
    private static void insertApplication(Connection connection, Map<String, String> additions) throws SQLException {
        if (additions.isEmpty()) {
            return;
        }
        var sql = """
                INSERT INTO core.application_property (property_key, property_value, is_encrypted)
                VALUES (?, ?, 0)
                """;
        JdbcBatchExecutor.executeLong(connection, sql, additions.entrySet(), additions.size(),
                (statement, entry) -> {
                    statement.setString(1, ConfigurationValidation.storedKey(entry.getKey()));
                    statement.setNString(2, ConfigurationPropertyReader.validateUnicode(entry.getValue()));
                });
    }

    /**
     * Inserts absent plugin keys; never replaces the complete property set.
     *
     * @param connection transaction connection
     * @param additions validated plugin defaults
     * @throws SQLException on insertion failure
     */
    private static void insertPlugins(Connection connection, Map<String, Map<String, String>> additions) throws SQLException {
        if (additions.isEmpty()) {
            return;
        }
        var sql = """
                INSERT INTO core.plugin_property (plugin_id, property_key, property_value)
                VALUES (?, ?, ?)
                """;
        var rows = new ArrayList<PluginPropertyInsert>();
        for (var plugin : additions.entrySet()) {
            for (var property : plugin.getValue().entrySet()) {
                rows.add(new PluginPropertyInsert(plugin.getKey(), property.getKey(), property.getValue()));
            }
        }
        JdbcBatchExecutor.executeLong(connection, sql, rows, Math.max(1, rows.size()),
                (statement, row) -> {
                    statement.setString(1, ConfigurationValidation.storedPluginId(row.pluginId()));
                    statement.setString(2, ConfigurationValidation.storedKey(row.key()));
                    statement.setNString(3, ConfigurationPropertyReader.validateUnicode(row.value()));
                });
    }
    /**
     * Resource manager supplying connections for transactional configuration
     * operations.
     */
    private final DatabaseResourceManager database;

    /**
     * Creates a store backed by the configuration connection pool.
     *
     * @param database database resource manager
     */
    JdbcConfigurationSnapshotStore(DatabaseResourceManager database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * Captures all selected scopes consistently in one transaction.
     *
     * @param application include application properties
     * @param ids named registered plugins
     * @param allPlugins include every registered plugin
     * @return consistent snapshot
     * @throws IOException if transaction work fails
     */
    ConfigurationDatabaseSnapshot capture(boolean application, List<String> ids,
            boolean allPlugins) throws IOException {
        return transaction(connection -> read(connection, application, ids, allPlugins));
    }

    /**
     * Inserts missing installation properties and new registry definitions
     * under the same locks as synchronisation. Rejects intervening changes and
     * any proposal that would modify an existing value or registration.
     *
     * @param expected original complete installation snapshot
     * @param proposed additive registration proposal
     * @param backup verified backup when existing configuration is present
     * @param codec authenticated backup codec
     * @throws IOException on backup verification or transaction failure
     */
    void registerNew(ConfigurationDatabaseSnapshot expected, ConfigurationDatabaseSnapshot proposed,
            java.util.Optional<Path> backup, ConfigurationBackupFile codec) throws IOException {
        transaction(connection -> {
            var current = read(connection, true, List.of(), true);
            if (!current.equals(expected)) {
                throw new ConfigurationException("Configuration changed during registration; retry.");
            }
            if (!proposed.applicationIncluded() || !proposed.allPlugins()
                    || !current.server().equals(proposed.server()) || !current.database().equals(proposed.database())
                    || !proposed.application().entrySet().containsAll(current.application().entrySet())
                    || !proposed.plugins().entrySet().containsAll(current.plugins().entrySet())) {
                throw new ConfigurationException("Registration must not replace existing configuration.");
            }
            var previous = ConfigurationRegistrationPlanner.backupScope(current);
            if (previous.isPresent()) {
                codec.verify(backup.orElseThrow(() -> new ConfigurationException(
                        "Existing configuration requires a verified pre-registration backup.")), previous.orElseThrow());
            }
            recoverApplication(connection, current.application(), proposed.application());
            for (var id : proposed.plugins().keySet().stream().sorted().toList()) {
                if (!current.plugins().containsKey(id)) {
                    insertRegistration(connection, proposed.plugins().get(id));
                }
            }
            return null;
        });
    }

    /**
     * Applies the exact previewed synchronisation plan in one transaction.
     * Replans the locked state and verifies the pre-change backup before
     * changing any rows. Unchanged properties and registry metadata remain
     * intact.
     *
     * @param plan confirmed plan
     * @param backup verified pre-change backup directory
     * @param backupFile backup codec
     * @throws IOException on backup or transaction failure
     */
    void synchronise(ConfigurationSynchronisationPlan plan, Path backup,
            ConfigurationBackupFile backupFile) throws IOException {
        transaction(connection -> {
            var expected = plan.expected();
            var current = read(connection, expected.applicationIncluded(),
                    expected.plugins().keySet().stream().sorted().toList(), expected.allPlugins());
            if (!expected.equals(current)) {
                throw new ConfigurationException("Configuration changed since preview; check and preview again.");
            }
            backupFile.verify(backup, current);
            var validated = ConfigurationSynchronisationPlanner.plan(current);
            if (!validated.applicationAdditions().equals(plan.applicationAdditions())
                    || !validated.plugins().equals(plan.plugins())) {
                throw new ConfigurationException("Release configuration changed since preview.");
            }
            insertApplication(connection, validated.applicationAdditions());
            for (var id : validated.plugins().keySet().stream().sorted().toList()) {
                updatePlugin(connection, current.plugins().get(id), validated.plugins().get(id));
            }
            return null;
        });
    }

    /**
     * Applies the confirmed recovery preview in one transaction. The source
     * snapshot is already authenticated and held immutably in the plan.
     * Revalidates it against the locked destination before performing writes.
     *
     * @param plan confirmed recovery plan
     * @param backup verified pre-change backup
     * @param codec backup container codec
     * @param cipher installation cipher
     * @throws IOException on backup or transaction failure
     */
    void recover(ConfigurationRecoveryPlan plan, Path backup, ConfigurationBackupFile codec,
            ConfigurationPasswordCipher cipher) throws IOException {
        transaction(connection -> {
            var expected = plan.before();
            var current = read(connection, expected.applicationIncluded(),
                    expected.plugins().keySet().stream().sorted().toList(), expected.allPlugins());
            if (!current.equals(expected)) {
                throw new ConfigurationException("Configuration changed since preview; check and preview again.");
            }
            codec.verify(backup, current);
            var validated = switch (plan.operation()) {
                case "restore" ->
                    ConfigurationRecoveryPlanner.restore(current, plan.after(), cipher);
                case "reset" ->
                    ConfigurationRecoveryPlanner.reset(current);
                default ->
                    throw new ConfigurationException("Unsupported recovery operation.");
            };
            if (!validated.after().equals(plan.after())) {
                throw new ConfigurationException("Recovery plan changed since preview.");
            }
            if (current.applicationIncluded()) {
                recoverApplication(connection, current.application(), validated.after().application());
            }
            for (var id : current.plugins().keySet().stream().sorted().toList()) {
                var before = current.plugins().get(id);
                var after = validated.after().plugins().get(id);
                if (!before.equals(after)) {
                    updatePlugin(connection, before, after);
                    if (!before.descriptor().equals(after.descriptor())) {
                        recoverRegistry(connection, after.descriptor());
                    }
                }
            }
            return null;
        });
    }

    /**
     * Applies ordinary operational edits under the same snapshot and backup
     * boundary as synchronisation. Revalidates the complete proposed scope.
     *
     * @param expected captured single-scope state
     * @param scope selected scope
     * @param changes changed existing values
     * @param backup published backup directory
     * @param codec authenticated backup codec
     * @throws IOException on backup or transaction failure
     */
    void applyEdits(ConfigurationDatabaseSnapshot expected, String scope, Map<String, String> changes,
            Path backup, ConfigurationBackupFile codec) throws IOException {
        transaction(connection -> {
            var current = read(connection, expected.applicationIncluded(),
                    expected.plugins().keySet().stream().sorted().toList(), expected.allPlugins());
            if (!expected.equals(current)) {
                throw new ConfigurationException("Configuration changed since Check; discard pending edits and reload.");
            }
            codec.verify(backup, current);
            var validated = ConfigurationEditService.validate(new ConfigurationEditSession(current), scope, changes);
            if (!validated.equals(changes)) {
                throw new ConfigurationException("Pending edits no longer match the validated values.");
            }
            updateEditedValues(connection, scope, validated);
            return null;
        });
    }

    /**
     * Executes a transaction on a freshly borrowed auto-commit connection.
     * Rolls back failures and does not reset auto-commit after failed rollback.
     *
     * @param <T> result type
     * @param work transaction work
     * @return committed result
     * @throws IOException on backup I/O failure
     */
    private <T> T transaction(TransactionWork<T> work) throws IOException {
        try (var connection = database.getConnection()) {
            return JdbcTransactions.executeFresh(connection, work::run);
        } catch (IOException | RuntimeException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new DatabaseAccessException("Configuration snapshot transaction failed.", exception);
        }
    }

    /**
     * Transaction callback allowing checked database and backup I/O failures.
     *
     * @param <T> transaction result type
     */
    @FunctionalInterface
    private interface TransactionWork<T> {

        /**
         * Runs work using the transaction connection.
         *
         * @param connection borrowed connection
         * @return transaction result
         * @throws SQLException on SQL failure
         * @throws IOException on backup failure
         */
        T run(Connection connection) throws SQLException, IOException;
    }

    /**
     * One validated plugin-property addition for the shared batch binder.
     *
     * @param pluginId registered plugin identifier
     * @param key property key
     * @param value property value
     */
    private record PluginPropertyInsert(String pluginId, String key, String value) {

    }

    /**
     * Detached database identity read before the locked property snapshot.
     *
     * @param server server name
     * @param name database name
     */
    private record DatabaseIdentity(String server, String name) {

    }
}
