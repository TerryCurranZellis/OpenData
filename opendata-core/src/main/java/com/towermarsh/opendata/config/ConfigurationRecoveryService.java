/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.core.database.SQLServerResource;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Shared CLI and GUI recovery operations. Preview is read-only; application
 * requires a new verified pre-change backup and exact locked-state comparison.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationRecoveryService {

    /**
     * Authenticates a backup and previews restoration of selected scopes.
     *
     * @param directory backup directory
     * @param application include application settings
     * @param ids named registered plugins
     * @param allPlugins include all registered plugins
     * @return opaque recovery preview
     * @throws IOException on backup read or database failure
     */
    public ConfigurationRecoveryPlan previewRestore(Path directory, boolean application,
            List<String> ids, boolean allPlugins) throws IOException {
        var cipher = new AesConfigurationPasswordCipher();
        var saved = new ConfigurationBackupFile(cipher).read(directory);
        var plan = ConfigurationRecoveryPlanner.restore(capture(cipher, application, ids, allPlugins), saved.snapshot(), cipher);
        var report = new java.util.ArrayList<String>();
        report.add("Backup application version: " + saved.version());
        report.add("Backup created (UTC): " + saved.createdAt());
        report.addAll(plan.report());
        return new ConfigurationRecoveryPlan(plan.before(), plan.after(), plan.operation(), report);
    }

    /**
     * Previews conservative operational default replacement.
     *
     * @param application include application settings
     * @param ids named registered plugins
     * @param allPlugins include all registered plugins
     * @return opaque reset preview
     * @throws IOException on database failure
     */
    public ConfigurationRecoveryPlan previewReset(boolean application, List<String> ids,
            boolean allPlugins) throws IOException {
        return ConfigurationRecoveryPlanner.reset(capture(new AesConfigurationPasswordCipher(),
                application, ids, allPlugins));
    }

    /**
     * Commits the exact confirmed recovery preview. The source backup is never
     * overwritten; a separate backup of the destination is retained.
     *
     * @param plan confirmed preview
     * @return pre-change backup directory or empty for a no-op
     * @throws IOException on backup or transaction failure
     */
    public Optional<Path> apply(ConfigurationRecoveryPlan plan) throws IOException {
        if (!plan.hasChanges()) {
            return Optional.empty();
        }
        var cipher = new AesConfigurationPasswordCipher();
        var bootstrap = bootstrap(cipher, plan.before().applicationIncluded());
        var codec = new ConfigurationBackupFile(cipher);
        var target = Path.of("config", "backups", "opendata-" + plan.operation() + "-"
                + Instant.now().toEpochMilli() + "-" + UUID.randomUUID());
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            var backup = codec.write(target, plan.before());
            new JdbcConfigurationSnapshotStore(database).recover(plan, backup, codec, cipher);
            return Optional.of(backup);
        }
    }

    /**
     * Reads an explicit selection without triggering setup.
     *
     * @param cipher installation cipher
     * @param application include application scope
     * @param ids named registered plugins
     * @param allPlugins include all registered plugins
     * @return consistent destination snapshot
     * @throws IOException on transaction failure
     */
    private static ConfigurationDatabaseSnapshot capture(ConfigurationPasswordCipher cipher,
            boolean application, List<String> ids, boolean allPlugins) throws IOException {
        if (!application && !allPlugins && ids.isEmpty()) {
            throw new ConfigurationException("Select configuration to recover.");
        }
        var bootstrap = bootstrap(cipher, application);
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            var snapshot = new JdbcConfigurationSnapshotStore(database).capture(application, ids, allPlugins);
            if (!application && snapshot.plugins().isEmpty()) {
                throw new ConfigurationException("No registered plugins selected for recovery.");
            }
            return snapshot;
        }
    }

    /**
     * Resolves the installed database without permitting bootstrap changes.
     *
     * @param cipher installation cipher
     * @param application include application scope
     * @return resolved bootstrap
     */
    private static ApplicationBootstrapProperties bootstrap(ConfigurationPasswordCipher cipher, boolean application) {
        var loader = new ApplicationBootstrapPropertiesLoader(cipher);
        if (loader.initialisationRequested()) {
            throw new ConfigurationException("Complete initial setup before recovery.");
        }
        var bootstrap = loader.load(Map.of());
        if (application && !bootstrap.useDatabaseProperties()) {
            throw new ConfigurationException("Application recovery requires database-backed settings.");
        }
        return bootstrap;
    }
}
