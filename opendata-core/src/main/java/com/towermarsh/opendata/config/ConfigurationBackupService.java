/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.core.database.SQLServerResource;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Exports a consistent, encrypted backup of selected installed SQL scopes. Does
 * not modify the database, bootstrap file or key file.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationBackupService {

    /**
     * Creates the service for exporting authenticated configuration backups.
     */
    public ConfigurationBackupService() {
    }

    /**
     * Exports selected installed configuration, including disabled plugins.
     *
     * @param destination new backup directory
     * @param application include application scope
     * @param ids named registered plugins
     * @param allPlugins include all registered plugins
     * @return verified backup directory
     * @throws IOException on backup I/O failure
     */
    public Path export(Path destination, boolean application, List<String> ids,
            boolean allPlugins) throws IOException {
        if (!application && !allPlugins && ids.isEmpty()) {
            throw new ConfigurationException("No configuration scope selected for backup.");
        }
        var cipher = new AesConfigurationPasswordCipher();
        // Backups may include SQL application rows even for a classpath-backed runtime.
        var bootstrap = ConfigurationMaintenance.bootstrap(cipher, false);
        ConfigurationDatabaseSnapshot snapshot;
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            snapshot = new JdbcConfigurationSnapshotStore(database).capture(application, ids, allPlugins);
        }
        if (snapshot.applicationIncluded() && snapshot.application().isEmpty()) {
            throw new ConfigurationException("No stored application configuration exists; select plugins only.");
        }
        if (!snapshot.applicationIncluded() && snapshot.plugins().isEmpty()) {
            throw new ConfigurationException("No registered configuration selected for backup.");
        }
        return new ConfigurationBackupFile(cipher).write(destination, snapshot);
    }
}
