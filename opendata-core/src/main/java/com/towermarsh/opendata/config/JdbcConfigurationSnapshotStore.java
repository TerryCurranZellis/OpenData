/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.database.DatabaseAccessException;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transaction-scoped reads and guarded synchronisation persistence for configuration
 * management. Existing registration paths remain separate until phase 3F.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class JdbcConfigurationSnapshotStore {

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
     * under the same locks as synchronisation. Rejects intervening changes
     * and any proposal that would modify an existing value or registration.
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
     * Inserts a previously absent registry row and its complete definition.
     *
     * @param connection locked transaction connection
     * @param state validated new registration
     * @throws SQLException if registry or property insertion fails
     */
    private static void insertRegistration(Connection connection,
            ConfigurationDatabaseSnapshot.PluginState state) throws SQLException {
        var descriptor = state.descriptor();
        try (var statement = connection.prepareStatement("""
                INSERT INTO core.plugin_registry
                    (plugin_id, display_name, description, implementation_class, is_enabled, configuration_version)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, descriptor.id());
            statement.setString(2, descriptor.displayName());
            statement.setString(3, descriptor.description());
            statement.setString(4, descriptor.implementationClass());
            statement.setBoolean(5, descriptor.enabled());
            statement.setInt(6, descriptor.configurationVersion());
            requireOne(statement.executeUpdate());
        }
        insertPlugins(connection, Map.of(descriptor.id(), state.properties()));
    }

    /**
     * Guarded persistence primitive for validated additions only. No existing
     * value, encryption flag, registry row or configuration version is changed.
     * The caller must supply a previously captured snapshot and its verified
     * backup. This narrower primitive is retained for compatibility with phase-3B tests; synchronise uses the validated migration transaction.
     *
     * @param expected captured pre-change state
     * @param applicationAdditions validated absent application keys
     * @param pluginAdditions validated absent plugin keys grouped by id
     * @param backup published backup directory
     * @param backupFile backup codec using the installation key
     * @throws IOException on backup verification or transaction failure
     */
    void insertMissing(ConfigurationDatabaseSnapshot expected, Map<String, String> applicationAdditions,
            Map<String, Map<String, String>> pluginAdditions, Path backup,
            ConfigurationBackupFile backupFile) throws IOException {
        transaction(connection -> {
            var current = read(connection, expected.applicationIncluded(),
                    expected.plugins().keySet().stream().sorted().toList(), expected.allPlugins());
            if (!expected.equals(current)) {
                throw new ConfigurationException("Configuration changed since it was captured; check and back up again.");
            }
            backupFile.verify(backup, current);
            validateAdditions(current, applicationAdditions, pluginAdditions);
            insertApplication(connection, applicationAdditions);
            insertPlugins(connection, pluginAdditions);
            return null;
        });
    }

    /**
     * Applies the exact previewed synchronisation plan in one transaction.
     * Replans the locked state and verifies the pre-change backup before
     * changing any rows. Unchanged properties and registry metadata remain intact.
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
                case "restore" -> ConfigurationRecoveryPlanner.restore(current, plan.after(), cipher);
                case "reset" -> ConfigurationRecoveryPlanner.reset(current);
                default -> throw new ConfigurationException("Unsupported recovery operation.");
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
                """);
                var insert = connection.prepareStatement("""
                INSERT INTO core.application_property (property_key, property_value, is_encrypted, updated_at)
                VALUES (?, ?, ?, SYSUTCDATETIME())
                """);
                var update = connection.prepareStatement("""
                UPDATE core.application_property SET property_value = ?, is_encrypted = ?, updated_at = SYSUTCDATETIME()
                WHERE property_key = ?
                """)) {
            for (var key : before.keySet().stream().sorted().toList()) {
                if (!after.containsKey(key)) {
                    remove.setString(1, key);
                    requireOne(remove.executeUpdate());
                }
            }
            for (var key : after.keySet().stream().sorted().toList()) {
                var value = after.get(key);
                if (!before.containsKey(key)) {
                    insert.setString(1, key);
                    insert.setString(2, value.value());
                    insert.setBoolean(3, value.encrypted());
                    requireOne(insert.executeUpdate());
                } else if (!Objects.equals(before.get(key), value)) {
                    update.setString(1, value.value());
                    update.setBoolean(2, value.encrypted());
                    update.setString(3, key);
                    requireOne(update.executeUpdate());
                }
            }
        }
    }

    /**
     * Restores saved registry presentation metadata and enabled state after
     * the property/version update. Implementation identity remains unchanged.
     *
     * @param connection locked transaction connection
     * @param descriptor validated saved registry metadata
     * @throws SQLException on SQL failure or missing registry entry
     */
    private static void recoverRegistry(Connection connection, PluginDescriptor descriptor) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE core.plugin_registry SET display_name = ?, description = ?, is_enabled = ?,
                    updated_at = SYSUTCDATETIME()
                WHERE plugin_id = ? AND configuration_version = ?
                """)) {
            statement.setString(1, descriptor.displayName());
            statement.setString(2, descriptor.description());
            statement.setBoolean(3, descriptor.enabled());
            statement.setString(4, descriptor.id());
            statement.setInt(5, descriptor.configurationVersion());
            requireOne(statement.executeUpdate());
        }
    }

    /**
     * Rejects unexpected affected row counts.
     * @param count affected rows
     * @throws SQLException unless exactly one row was affected
     */
    private static void requireOne(int count) throws SQLException {
        if (count != 1) {
            throw new SQLException("Expected configuration row was not changed.");
        }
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
                statement.setString(1, changes.get(key));
                statement.setString(2, key);
                if (!application) {
                    statement.setString(3, scope.substring(7));
                }
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Expected editable property was not updated.");
                }
            }
        }
    }

    /**
     * Applies only the validated key-level differences and version change.
     * Registry enabled status, display metadata and implementation are not updated.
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
                """);
                var update = connection.prepareStatement("""
                UPDATE core.plugin_property SET property_value = ?, updated_at = SYSUTCDATETIME()
                WHERE plugin_id = ? AND property_key = ?
                """)) {
            var additions = new LinkedHashMap<String, String>();
            for (var key : before.properties().keySet().stream().sorted().toList()) {
                if (!after.properties().containsKey(key)) {
                    remove.setString(1, id);
                    remove.setString(2, key);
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
                    update.setString(1, value);
                    update.setString(2, id);
                    update.setString(3, key);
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
        try (var statement = connection.prepareStatement("""
                UPDATE core.plugin_registry SET configuration_version = ?, updated_at = SYSUTCDATETIME()
                WHERE plugin_id = ? AND configuration_version = ?
                """)) {
            statement.setInt(1, after.descriptor().configurationVersion());
            statement.setString(2, id);
            statement.setInt(3, before.descriptor().configurationVersion());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Expected registry version was not updated.");
            }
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
        String server;
        String name;
        try (var statement = connection.prepareStatement(
                "SELECT CONVERT(nvarchar(128), SERVERPROPERTY('ServerName')), DB_NAME()");
                var rows = statement.executeQuery()) {
            if (!rows.next()) {
                throw new SQLException("Unable to resolve configuration database identity.");
            }
            server = rows.getString(1);
            name = rows.getString(2);
        }
        var settings = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.StoredProperty>();
        if (application) {
            try (var statement = connection.prepareStatement("""
                    SELECT property_key, property_value, is_encrypted
                    FROM core.application_property WITH (UPDLOCK, HOLDLOCK)
                    ORDER BY property_key
                    """); var rows = statement.executeQuery()) {
                while (rows.next()) {
                    settings.put(rows.getString(1),
                            new ConfigurationDatabaseSnapshot.StoredProperty(rows.getString(2), rows.getBoolean(3)));
                }
            }
        }
        var plugins = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.PluginState>();
        if (allPlugins || !ids.isEmpty()) {
            var descriptors = new java.util.ArrayList<PluginDescriptor>();
            try (var statement = connection.prepareStatement("""
                    SELECT plugin_id, display_name, description, implementation_class, is_enabled, configuration_version
                    FROM core.plugin_registry WITH (UPDLOCK, HOLDLOCK)
                    ORDER BY plugin_id
                    """); var rows = statement.executeQuery()) {
                while (rows.next()) {
                    if (allPlugins || ids.contains(rows.getString(1))) {
                        descriptors.add(new PluginDescriptor(rows.getString(1), rows.getString(2),
                                rows.getString(3), rows.getString(4), rows.getBoolean(5), rows.getInt(6)));
                    }
                }
            }
            for (var descriptor : descriptors) {
                var properties = new LinkedHashMap<String, String>();
                try (var statement = connection.prepareStatement("""
                        SELECT property_key, property_value
                        FROM core.plugin_property WITH (UPDLOCK, HOLDLOCK)
                        WHERE plugin_id = ? ORDER BY property_key
                        """)) {
                    statement.setString(1, descriptor.id());
                    try (var rows = statement.executeQuery()) {
                        while (rows.next()) {
                            properties.put(rows.getString(1), rows.getString(2));
                        }
                    }
                }
                plugins.put(descriptor.id(), new ConfigurationDatabaseSnapshot.PluginState(descriptor, properties));
            }
            if (!allPlugins && !plugins.keySet().containsAll(ids)) {
                throw new ConfigurationException("A selected plugin is not registered.");
            }
        }
        return new ConfigurationDatabaseSnapshot(server, name, application, allPlugins, settings, plugins);
    }

    /**
     * Validates scope, absence and catalogue ownership before inserting anything.
     * Plugin additions are restricted to typed property groups; identity,
     * credentials, endpoints and registry changes are outside this primitive.
     *
     * @param current locked current state
     * @param application application additions
     * @param plugins plugin additions
     */
    private static void validateAdditions(ConfigurationDatabaseSnapshot current, Map<String, String> application,
            Map<String, Map<String, String>> plugins) {
        var catalogue = new ConfigurationCatalogue();
        if (!application.isEmpty() && !current.applicationIncluded()) {
            throw new ConfigurationException("Application configuration is outside the captured scope.");
        }
        application.forEach((key, value) -> {
            if (current.application().containsKey(key)
                    || !Objects.equals(catalogue.applicationDefaults().get(key), value)) {
                throw new ConfigurationException("Only absent release application defaults may be inserted.");
            }
        });
        plugins.forEach((id, additions) -> {
            var state = current.plugins().get(id);
            if (state == null) {
                throw new ConfigurationException("Plugin is outside the captured scope.");
            }
            var release = catalogue.plugin(id).properties();
            var planned = ConfigurationMergePlanner.plugin(state.properties(), release);
            additions.forEach((key, value) -> {
                if (!key.startsWith("property.") || state.properties().containsKey(key)
                        || !Objects.equals(release.get(key), value) || !Objects.equals(planned.get(key), value)) {
                    throw new ConfigurationException("Only absent validated release plugin properties may be inserted.");
                }
            });
            var merged = new LinkedHashMap<>(state.properties());
            merged.putAll(additions);
            if (!merged.equals(planned)) {
                throw new ConfigurationException("Plugin requires a complete migration plan before persistence.");
            }
        });
    }

    /**
     * Inserts absent application keys without changing existing encryption flags.
     *
     * @param connection transaction connection
     * @param additions validated release defaults
     * @throws SQLException on insertion failure
     */
    private static void insertApplication(Connection connection, Map<String, String> additions) throws SQLException {
        if (additions.isEmpty()) {
            return;
        }
        try (var statement = connection.prepareStatement("""
                INSERT INTO core.application_property (property_key, property_value, is_encrypted)
                VALUES (?, ?, 0)
                """)) {
            for (var entry : additions.entrySet()) {
                statement.setString(1, entry.getKey());
                statement.setString(2, entry.getValue());
                statement.addBatch();
            }
            statement.executeBatch();
        }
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
        try (var statement = connection.prepareStatement("""
                INSERT INTO core.plugin_property (plugin_id, property_key, property_value)
                VALUES (?, ?, ?)
                """)) {
            for (var plugin : additions.entrySet()) {
                for (var property : plugin.getValue().entrySet()) {
                    statement.setString(1, plugin.getKey());
                    statement.setString(2, property.getKey());
                    statement.setString(3, property.getValue());
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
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
            if (!connection.getAutoCommit()) {
                throw new SQLException("Configuration transaction requires an auto-commit connection.");
            }
            connection.setAutoCommit(false);
            T result;
            try {
                result = work.run(connection);
                connection.commit();
            } catch (SQLException | IOException | RuntimeException exception) {
                try {
                    connection.rollback();
                    connection.setAutoCommit(true);
                } catch (SQLException rollback) {
                    exception.addSuppressed(rollback);
                    // Abort rather than return an unresolved transaction to the pool.
                    try {
                        connection.abort(Runnable::run);
                    } catch (SQLException abort) {
                        exception.addSuppressed(abort);
                    }
                }
                throw exception;
            }
            connection.setAutoCommit(true);
            return result;
        } catch (SQLException exception) {
            throw new DatabaseAccessException("Configuration snapshot transaction failed.", exception);
        }
    }

    /** Transaction callback allowing checked database and backup I/O failures. */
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
}
