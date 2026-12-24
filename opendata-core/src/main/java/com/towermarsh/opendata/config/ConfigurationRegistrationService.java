/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.core.plugin.JdbcPluginRegistry;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared insert-only registration workflow for CLI, GUI and first-run setup.
 * Existing operational values, registry versions and enabled state are
 * retained.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class ConfigurationRegistrationService {

    /**
     * Class logger for configuration registration diagnostics.
     */
    private static final Logger LOGGER = Logger.getLogger(ConfigurationRegistrationService.class.getName());
    /**
     * Caller-owned resource manager for configuration database access.
     */
    private final DatabaseResourceManager database;
    /**
     * Loader for writable installation bootstrap settings.
     */
    private final ApplicationBootstrapPropertiesLoader bootstrapLoader;
    /**
     * Installation password cipher used during registration.
     */
    private final ConfigurationPasswordCipher cipher;

    /**
     * Creates the service with a caller-owned configuration database.
     *
     * @param database configuration resource manager
     * @param bootstrapLoader writable installation settings
     * @param cipher installation AES cipher
     */
    public ConfigurationRegistrationService(DatabaseResourceManager database,
            ApplicationBootstrapPropertiesLoader bootstrapLoader, ConfigurationPasswordCipher cipher) {
        this.database = Objects.requireNonNull(database, "database");
        this.bootstrapLoader = Objects.requireNonNull(bootstrapLoader, "bootstrapLoader");
        this.cipher = Objects.requireNonNull(cipher, "cipher");
    }

    /**
     * Registers new definitions using the application account for DDL. Existing
     * identifiers with matching implementations are a no-op. Synchronise, edit
     * or restore must be used for existing configuration.
     *
     * @param bootstrap resolved bootstrap connection
     * @param plugins validated definitions
     */
    public void register(ApplicationBootstrapProperties bootstrap, List<PluginRegistration> plugins) {
        if (bootstrapLoader.initialisationRequested()) {
            throw new ConfigurationException("Complete initial setup before registering plugins.");
        }
        try {
            var registry = new JdbcPluginRegistry(database);
            execute(bootstrap, plugins, false,
                    pending -> pending.forEach(plugin -> registry.installPluginSchema(plugin.descriptor())),
                    message -> LOGGER.log(Level.INFO, message));
            if (!bootstrap.useDatabaseProperties()) {
                bootstrapLoader.store(bootstrap.withUseDatabaseProperties(true));
            }
        } catch (IOException exception) {
            throw new ConfigurationException(
                    "Registration backup or configuration I/O failed; inspect the database before retrying.", exception);
        }
    }

    /**
     * Seeds first-run configuration and publishes the initial encrypted backup.
     * The caller must clear the bootstrap init flag only after this returns.
     *
     * @param bootstrap newly configured application connection
     * @param plugins validated definitions (new wizard registrations disabled)
     * @param installSchemas callback using temporary administrator privileges
     * @param progress safe status callback
     * @throws IOException if a backup or transaction fails
     */
    public void initialise(ApplicationBootstrapProperties bootstrap, List<PluginRegistration> plugins,
            Consumer<List<PluginRegistration>> installSchemas, Consumer<String> progress) throws IOException {
        execute(bootstrap, plugins, true, installSchemas, progress);
    }

    /**
     * Plans and installs only missing definitions, then commits all new
     * configuration rows together. DDL is deliberately outside that
     * transaction. A retry after backup or bootstrap failure never replaces
     * committed rows.
     *
     * @param bootstrap resolved connection
     * @param plugins requested definitions
     * @param setup whether first-run setup is active
     * @param installSchemas installer for new definitions only
     * @param progress safe status callback
     * @throws IOException on snapshot or backup I/O failure
     */
    private void execute(ApplicationBootstrapProperties bootstrap, List<PluginRegistration> plugins,
            boolean setup, Consumer<List<PluginRegistration>> installSchemas, Consumer<String> progress) throws IOException {
        Objects.requireNonNull(bootstrap, "bootstrap");
        Objects.requireNonNull(installSchemas, "installSchemas");
        Objects.requireNonNull(progress, "progress");
        var requested = List.copyOf(plugins);
        if (requested.isEmpty() && !setup) {
            throw new IllegalArgumentException("At least one plugin must be supplied for registration.");
        }
        var store = new JdbcConfigurationSnapshotStore(database);
        var before = store.capture(true, List.of(), true);
        var seed = setup || !bootstrap.useDatabaseProperties() || before.application().isEmpty();
        var after = ConfigurationRegistrationPlanner.plan(before, bootstrap, requested, cipher, seed);
        var pending = requested.stream().filter(plugin -> !before.plugins().containsKey(plugin.descriptor().id())).toList();
        requested.stream().filter(plugin -> before.plugins().containsKey(plugin.descriptor().id()))
                .forEach(plugin -> progress.accept("Retaining registered plugin " + plugin.descriptor().id()
                        + " unchanged. Use Synchronise for release changes."));
        var codec = new ConfigurationBackupFile(cipher);
        if (!before.equals(after)) {
            // A completely empty installation has no recoverable pre-change scope.
            var previous = ConfigurationRegistrationPlanner.backupScope(before);
            Optional<Path> backup = Optional.empty();
            if (previous.isPresent()) {
                backup = Optional.of(codec.write(backupTarget("registration-before"), previous.orElseThrow()));
                progress.accept("Verified pre-registration configuration backup: " + backup.orElseThrow());
            }
            if (!pending.isEmpty()) {
                installSchemas.accept(pending);
            }
            store.registerNew(before, after, backup, codec);
            progress.accept("Committed " + pending.size() + " new plugin registration(s) and any missing installation settings.");
        } else {
            progress.accept("Existing configuration retained; no registration changes required.");
        }
        // Setup and classpath-to-database transition require a verified committed
        // snapshot even on retries. Normal registration also saves the new state.
        if (setup || seed || !before.equals(after)) {
            var committed = store.capture(true, List.of(), true);
            if (!committed.equals(after)) {
                throw new ConfigurationException("Configuration changed during registration; inspect and retry.");
            }
            var backup = codec.write(backupTarget(setup ? "initial" : "registration"), committed);
            progress.accept((setup ? "Verified initial configuration backup: " : "Verified configuration backup: ") + backup);
        }
    }

    /**
     * Creates a unique destination under the existing backup convention.
     *
     * @param purpose backup operation label
     * @return new backup directory
     */
    private Path backupTarget(String purpose) {
        return ConfigurationMaintenance.backupTarget(bootstrapLoader.filePath(), purpose);
    }
}
