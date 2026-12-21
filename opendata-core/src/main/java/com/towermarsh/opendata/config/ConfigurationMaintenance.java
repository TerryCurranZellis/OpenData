/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Shared installation guard and automatic backup destination convention.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationMaintenance {

    /**
     * Prevents instantiation of the static utility.
     */
    private ConfigurationMaintenance() {
    }

    /**
     * Resolves an installed configuration connection without launching setup.
     *
     * @param cipher installation cipher
     * @param application whether SQL-backed application settings are required
     * @return resolved bootstrap connection
     */
    static ApplicationBootstrapProperties bootstrap(ConfigurationPasswordCipher cipher, boolean application) {
        var loader = new ApplicationBootstrapPropertiesLoader(cipher);
        if (loader.initialisationRequested()) {
            throw new ConfigurationException("Complete initial setup before managing installed configuration.");
        }
        var bootstrap = loader.load(Map.of());
        if (application && !bootstrap.useDatabaseProperties()) {
            throw new ConfigurationException("This operation requires database-backed application settings.");
        }
        return bootstrap;
    }

    /**
     * Returns a unique automatic backup destination beside the deployment
     * bootstrap.
     *
     * @param bootstrapFile deployment bootstrap path
     * @param purpose internal operation label
     * @return new absolute backup directory
     */
    static Path backupTarget(Path bootstrapFile, String purpose) {
        if (!purpose.matches("[a-z]+(?:-[a-z]+)*")) {
            throw new IllegalArgumentException("Invalid backup purpose.");
        }
        var directory = Objects.requireNonNull(bootstrapFile.toAbsolutePath().normalize().getParent(),
                "configuration directory");
        return directory.resolve("backups").resolve("opendata-" + purpose + "-"
                + Instant.now().toEpochMilli() + "-" + UUID.randomUUID());
    }
}
