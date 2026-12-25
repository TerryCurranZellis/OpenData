/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Internal consistent snapshot of selected SQL configuration scopes. Raw values
 * must never cross a presentation boundary.
 *
 * @param server SQL Server identity
 * @param database database name
 * @param applicationIncluded whether application properties were selected
 * @param allPlugins whether all registered plugins were selected
 * @param application application values and encryption flags
 * @param plugins registered descriptors and their complete property sets
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
record ConfigurationDatabaseSnapshot(
        String server,
        String database,
        boolean applicationIncluded,
        boolean allPlugins,
        Map<String, StoredProperty> application,
        Map<String, PluginState> plugins) {

    /**
     * Copies the selected scopes without altering stored values.
     */
    ConfigurationDatabaseSnapshot {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(database, "database");
        application = Map.copyOf(application);
        plugins = Map.copyOf(plugins);
    }

    /**
     * Encodes a lossless property representation for the encrypted backup
     * payload.
     *
     * @return snapshot metadata, values and encryption flags
     */
    Map<String, String> payload() {
        var values = new LinkedHashMap<String, String>();
        values.put("database.server", server);
        values.put("database.name", database);
        values.put("scope.application", Boolean.toString(applicationIncluded));
        values.put("scope.all-plugins", Boolean.toString(allPlugins));
        values.put("scope.plugins", String.join(",", plugins.keySet().stream().sorted().toList()));
        application.forEach((key, property) -> {
            values.put("application.value." + key, property.value());
            values.put("application.encrypted." + key, Boolean.toString(property.encrypted()));
        });
        plugins.forEach((id, state) -> {
            var prefix = "plugin." + id + ".";
            var descriptor = state.descriptor();
            values.put(prefix + "registry.display-name", descriptor.displayName());
            values.put(prefix + "registry.description", descriptor.description());
            values.put(prefix + "registry.implementation-class", descriptor.implementationClass());
            values.put(prefix + "registry.enabled", Boolean.toString(descriptor.enabled()));
            values.put(prefix + "registry.configuration-version", Integer.toString(descriptor.configurationVersion()));
            state.properties().forEach((key, value) -> values.put(prefix + "property." + key, value));
        });
        return Map.copyOf(values);
    }

    /**
     * Returns a diagnostic summary without exposing raw values.
     *
     * @return safe summary
     */
    @Override
    public String toString() {
        return "ConfigurationDatabaseSnapshot[application=" + applicationIncluded
                + ", plugins=" + plugins.size() + "]";
    }

    /**
     * Raw application property.
     *
     * @param value original stored value
     * @param encrypted original SQL encryption flag
     */
    record StoredProperty(
            String value,
            boolean encrypted) {

        /**
         * Returns a redacted diagnostic representation.
         */
        @Override
        public String toString() {
            return "StoredProperty[protected]";
        }
    }

    /**
     * Registered plugin and complete stored definition.
     *
     * @param descriptor registry metadata
     * @param properties raw flattened properties
     */
    record PluginState(
            PluginDescriptor descriptor,
            Map<String, String> properties) {

        /**
         * Copies the definition for stable comparison.
         */
        PluginState {
            Objects.requireNonNull(descriptor, "descriptor");
            properties = Map.copyOf(properties);
        }

        /**
         * Returns a diagnostic summary without values.
         */
        @Override
        public String toString() {
            return "PluginState[properties=" + properties.size() + "]";
        }
    }
}
