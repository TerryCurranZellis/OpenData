/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Decodes the authenticated format-one snapshot. Rejects missing, ambiguous or
 * unrecognised fields rather than silently restoring incomplete data.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class ConfigurationBackupDecoder {

    /**
     * Prevents instantiation.
     */
    private ConfigurationBackupDecoder() {
    }

    /**
     * Reconstructs a lossless snapshot and checks its canonical representation.
     *
     * @param payload authenticated snapshot properties without envelope
     * metadata
     * @return decoded snapshot
     */
    static ConfigurationDatabaseSnapshot decode(Map<String, String> payload) {
        try {
            var server = required(payload, "database.server");
            var database = required(payload, "database.name");
            var application = bool(payload, "scope.application");
            var all = bool(payload, "scope.all-plugins");
            var ids = required(payload, "scope.plugins");
            var settings = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.StoredProperty>();
            var plugins = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.PluginState>();
            for (var key : payload.keySet()) {
                if (key.startsWith("application.value.")) {
                    var name = key.substring("application.value.".length());
                    if (!application || name.isBlank()) {
                        throw invalid();
                    }
                    settings.put(name, new ConfigurationDatabaseSnapshot.StoredProperty(
                            required(payload, key), bool(payload, "application.encrypted." + name)));
                }
            }
            if (!ids.isEmpty()) {
                for (var id : ids.split(",", -1)) {
                    if (!id.matches("[a-z0-9][a-z0-9_-]*") || plugins.containsKey(id)) {
                        throw invalid();
                    }
                    var prefix = "plugin." + id + ".";
                    var version = Integer.parseInt(required(payload, prefix + "registry.configuration-version"));
                    if (version < 1) {
                        throw invalid();
                    }
                    var descriptor = new PluginDescriptor(id, required(payload, prefix + "registry.display-name"),
                            required(payload, prefix + "registry.description"),
                            required(payload, prefix + "registry.implementation-class"),
                            bool(payload, prefix + "registry.enabled"), version);
                    var properties = new LinkedHashMap<String, String>();
                    var propertyPrefix = prefix + "property.";
                    payload.forEach((key, value) -> {
                        if (key.startsWith(propertyPrefix)) {
                            var name = key.substring(propertyPrefix.length());
                            if (name.isBlank()) {
                                throw invalid();
                            }
                            properties.put(name, value);
                        }
                    });
                    if (properties.isEmpty()) {
                        throw invalid();
                    }
                    plugins.put(id, new ConfigurationDatabaseSnapshot.PluginState(descriptor, properties));
                }
            }
            var snapshot = new ConfigurationDatabaseSnapshot(server, database, application, all, settings, plugins);
            if (server.isBlank() || database.isBlank() || !snapshot.payload().equals(payload)
                    || (!application && plugins.isEmpty()) || (application && settings.isEmpty())) {
                throw invalid();
            }
            return snapshot;
        } catch (RuntimeException exception) {
            throw invalid();
        }
    }

    /**
     * Obtains a mandatory field, allowing an explicit empty value.
     *
     * @param payload authenticated properties
     * @param key required field
     * @return stored value
     */
    private static String required(Map<String, String> payload, String key) {
        var value = payload.get(key);
        if (value == null) {
            throw invalid();
        }
        return value;
    }

    /**
     * Decodes a canonical Boolean without treating malformed values as false.
     *
     * @param payload authenticated properties
     * @param key required Boolean field
     * @return decoded Boolean
     */
    private static boolean bool(Map<String, String> payload, String key) {
        return switch (required(payload, key)) {
            case "true" ->
                true;
            case "false" ->
                false;
            default ->
                throw invalid();
        };
    }

    /**
     * Creates a diagnostic for malformed or incomplete authenticated backups.
     *
     * @return safe format exception without payload contents
     */
    private static ConfigurationException invalid() {
        return new ConfigurationException("Invalid or incomplete authenticated configuration backup.");
    }
}
