/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import com.towermarsh.opendata.plugin.PluginRegistrar;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Registration contract for plugins that install an idempotent classpath SQL
 * script. Implementations supply their plugin identifier and resource name; the
 * shared default method owns the execution and exception translation.
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
public interface SqlResourcePluginRegistrar extends PluginRegistrar {

    /**
     * Identifies the SQL resource in the implementing plugin's class loader.
     *
     * @return classpath SQL resource name without a leading slash
     * @since 4.5.1
     */
    String scriptResource();

    /**
     * {@inheritDoc}
     */
    @Override
    default void register(DatabaseResourceManager database) {
        var id = Objects.requireNonNull(pluginId(), "pluginId");
        var resource = Objects.requireNonNull(scriptResource(), "scriptResource");
        Logger.getLogger(SqlResourcePluginRegistrar.class.getName())
                .log(Level.INFO, "Creating database objects for plugin {0} from {1}",
                        new Object[]{id, resource});
        try {
            SqlScriptExecutor.executeResource(database, getClass().getClassLoader(), resource);
        } catch (DatabaseAccessException exception) {
            throw new DatabaseAccessException(
                    "Plugin %s could not create its database objects: %s"
                            .formatted(id, exception.getMessage()), exception);
        }
    }
}
