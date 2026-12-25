/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.List;
import java.util.Map;

/**
 * Opaque, immutable preview of synchronisation. Only key-level report and
 * change status are public; raw snapshots never leave Core configuration.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationSynchronisationPlan {

    /**
     * Captured original snapshot for locked conflict checking.
     */
    private final ConfigurationDatabaseSnapshot expected;
    /**
     * Immutable map of application defaults absent from the installation.
     */
    private final Map<String, String> applicationAdditions;
    /**
     * Immutable map of changed plugin states only.
     */
    private final Map<String, ConfigurationDatabaseSnapshot.PluginState> plugins;
    /**
     * Immutable key-level preview without raw property values.
     */
    private final List<String> report;

    /**
     * Creates an internally validated plan bound to the captured database
     * state.
     *
     * @param expected original snapshot
     * @param applicationAdditions absent application defaults
     * @param plugins changed plugin states only
     * @param report safe report lines
     */
    ConfigurationSynchronisationPlan(ConfigurationDatabaseSnapshot expected,
            Map<String, String> applicationAdditions,
            Map<String, ConfigurationDatabaseSnapshot.PluginState> plugins, List<String> report) {
        this.expected = expected;
        this.applicationAdditions = Map.copyOf(applicationAdditions);
        this.plugins = Map.copyOf(plugins);
        this.report = List.copyOf(report);
    }

    /**
     * Returns the safe key-only preview.
     *
     * @return report lines
     */
    public List<String> report() {
        return report;
    }

    /**
     * Determines whether any selected configuration requires persistence.
     *
     * @return true when changes are proposed
     */
    public boolean hasChanges() {
        return !applicationAdditions.isEmpty() || !plugins.isEmpty();
    }

    /**
     * Supplies the original snapshot for locked conflict checking.
     *
     * @return captured state
     */
    ConfigurationDatabaseSnapshot expected() {
        return expected;
    }

    /**
     * Supplies validated missing application defaults.
     *
     * @return additions
     */
    Map<String, String> applicationAdditions() {
        return applicationAdditions;
    }

    /**
     * Supplies validated changed plugin states.
     *
     * @return changed states by id
     */
    Map<String, ConfigurationDatabaseSnapshot.PluginState> plugins() {
        return plugins;
    }
}
