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
 * Shared synchronisation workflow for CLI and GUI. Preview is read-only;
 * apply requires the exact previewed state and a verified encrypted backup.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationSynchronisationService {

    /**
     * Creates a validated preview for the selected installed scopes.
     *
     * @param application include application configuration
     * @param ids selected registered plugin identifiers
     * @param allPlugins include all registered plugins, even disabled
     * @return opaque validated plan
     * @throws IOException on transaction failure
     */
    public ConfigurationSynchronisationPlan preview(boolean application, List<String> ids,
            boolean allPlugins) throws IOException {
        if (!application && ids.isEmpty() && !allPlugins) {
            throw new ConfigurationException("Select configuration to synchronise.");
        }
        var bootstrap = bootstrap(new AesConfigurationPasswordCipher(), application);
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            var snapshot = new JdbcConfigurationSnapshotStore(database).capture(application, ids, allPlugins);
            return ConfigurationSynchronisationPlanner.plan(snapshot);
        }
    }

    /**
     * Applies a confirmed plan. A no-op does not create a backup or write
     * configuration. The locked store rejects any intervening changes.
     *
     * @param plan previously previewed plan
     * @return backup directory when changes were committed, otherwise empty
     * @throws IOException on backup or transaction failure
     */
    public Optional<Path> apply(ConfigurationSynchronisationPlan plan) throws IOException {
        if (!plan.hasChanges()) {
            return Optional.empty();
        }
        var cipher = new AesConfigurationPasswordCipher();
        var bootstrap = bootstrap(cipher, plan.expected().applicationIncluded());
        var codec = new ConfigurationBackupFile(cipher);
        var target = Path.of("config", "backups", "opendata-sync-"
                + Instant.now().toEpochMilli() + "-" + UUID.randomUUID());
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            var store = new JdbcConfigurationSnapshotStore(database);
            var backup = codec.write(target, plan.expected());
            store.synchronise(plan, backup, codec);
            return Optional.of(backup);
        }
    }

    /**
     * Resolves the installation bootstrap without starting setup or permitting
     * application synchronisation against a classpath-backed runtime.
     *
     * @param cipher existing installation cipher
     * @param application whether application scope is selected
     * @return resolved bootstrap
     */
    private static ApplicationBootstrapProperties bootstrap(ConfigurationPasswordCipher cipher,
            boolean application) {
        var loader = new ApplicationBootstrapPropertiesLoader(cipher);
        if (loader.initialisationRequested()) {
            throw new ConfigurationException("Complete initial setup before synchronising configuration.");
        }
        var bootstrap = loader.load(Map.of());
        if (application && !bootstrap.useDatabaseProperties()) {
            throw new ConfigurationException("Application synchronisation requires database-backed settings.");
        }
        return bootstrap;
    }
}
