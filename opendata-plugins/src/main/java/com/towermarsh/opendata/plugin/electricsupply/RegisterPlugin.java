/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply;

import com.towermarsh.opendata.database.SqlResourcePluginRegistrar;

/**
 * Registration hook for the {@code electric-supply} plugin. Creates the
 * plugin's database schema and tables from
 * {@code sql/plugins/electric-supply.sql} when the plugin is registered.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
public class RegisterPlugin implements SqlResourcePluginRegistrar {

    /**
     * Creates the registrar.
     */
    public RegisterPlugin() {
        // Required public no-argument registration hook.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String pluginId() {
        return ElectricSupplyPlugin.PLUGIN_ID;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String scriptResource() {
        return "sql/plugins/electric-supply.sql";
    }
}
