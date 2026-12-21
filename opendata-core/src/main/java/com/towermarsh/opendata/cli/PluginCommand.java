/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.cli;

/**
 * Operation requested for the selected plugins.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public enum PluginCommand {
    /**
     * Execute the selected enabled plugins.
     */
    RUN("run"),
    /**
     * Register or replace the selected plugin definitions.
     */
    REGISTER("register"),
    /**
     * Remove the selected plugins from the persistent registry.
     */
    UNREGISTER("unregister"),
    /**
     * Mark the selected registered plugins as enabled.
     */
    ENABLE("enable"),
    /**
     * Mark the selected registered plugins as disabled.
     */
    DISABLE("disable"),
    /**
     * Display the stored configuration for one selected registered plugin.
     */
    DETAIL("detail"),
    /**
     * Export release configuration defaults.
     */
    EXPORT_DEFAULTS("export-defaults"),
    /**
     * Export the selected installed configuration as a backup.
     */
    EXPORT_CONFIG("export-config"),
    /**
     * Restore selected configuration from a backup.
     */
    IMPORT_CONFIG("import-config"),
    /**
     * Compare installed configuration against the release catalogue.
     */
    CHECK_CONFIG("check-config"),
    /**
     * Migrate and add missing configuration while retaining local values.
     */
    SYNC_CONFIG("sync-config"),
    /**
     * Explicitly replace selected settings with release defaults.
     */
    RESET_CONFIG("reset-config");

    /**
     * Identifies configuration management commands, separate from ETL and
     * registration.
     *
     * @return true for an ADR-0070 command
     */
    public boolean configurationManagement() {
        return switch (this) {
            case EXPORT_DEFAULTS, EXPORT_CONFIG, IMPORT_CONFIG, CHECK_CONFIG, SYNC_CONFIG, RESET_CONFIG ->
                true;
            default ->
                false;
        };
    }

    /**
     * Indicates whether the operation supports a no-write preview.
     *
     * @return true for configuration mutation operations
     */
    public boolean configurationPreviewSupported() {
        return this == SYNC_CONFIG || this == IMPORT_CONFIG || this == RESET_CONFIG;
    }

    /**
     * friendly status name
     */
    private final String displayName;

    /**
     * Creates a plugin command instance.
     *
     * @param displayName display name
     */
    PluginCommand(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the human-readable status description.
     *
     * @return display name
     */
    public String displayName() {
        return displayName;
    }
}
