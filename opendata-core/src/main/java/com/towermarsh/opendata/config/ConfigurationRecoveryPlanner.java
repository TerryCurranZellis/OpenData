/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

/**
 * Pure recovery planning: same-database authenticated restoration and
 * conservative reset of supported operational values.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationRecoveryPlanner {

    /**
     * Prevents instantiation.
     */
    private ConfigurationRecoveryPlanner() {
    }

    /**
     * Restores exact selected values and registry metadata from a verified
     * backup. No registration or schema creation is performed.
     *
     * @param current selected destination snapshot
     * @param saved authenticated source snapshot
     * @param cipher installation cipher for validating nested encrypted values
     * @return validated restoration plan
     */
    static ConfigurationRecoveryPlan restore(ConfigurationDatabaseSnapshot current,
            ConfigurationDatabaseSnapshot saved, ConfigurationPasswordCipher cipher) {
        if (!current.server().equals(saved.server()) || !current.database().equals(saved.database())) {
            throw new ConfigurationException("Backup belongs to a different SQL Server or database.");
        }
        if (current.applicationIncluded() && !saved.applicationIncluded()
                || !saved.plugins().keySet().containsAll(current.plugins().keySet())) {
            throw new ConfigurationException("Backup does not contain every selected configuration scope.");
        }
        var application = current.applicationIncluded()
                ? saved.application()
                : Map.<String, ConfigurationDatabaseSnapshot.StoredProperty>of();
        if (current.applicationIncluded()) {
            // A backup may contain old connection settings; do not redirect a
            // running installation to another database or change its bootstrap mode.
            for (var key : List.of("database.url", "application.use-database-properties")) {
                if (!Objects.equals(current.application().get(key), application.get(key))) {
                    throw new ConfigurationException(
                            "Backup changes database routing or configuration source; manual recovery is required.");
                }
            }
            validateApplication(application, cipher);
        }
        var plugins = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.PluginState>();
        var catalogue = new ConfigurationCatalogue();
        var packaged = current.plugins().isEmpty() ? List.<String>of()
                : catalogue.plugins().stream().map(plugin -> plugin.id()).toList();
        for (var id : current.plugins().keySet()) {
            var before = current.plugins().get(id);
            var after = saved.plugins().get(id);
            if (!before.descriptor().implementationClass().equals(after.descriptor().implementationClass())) {
                throw new ConfigurationException("Backup implementation differs for " + id);
            }
            if (packaged.contains(id)) {
                var release = catalogue.plugin(id);
                validatePlugin(before, after, release);
            } else if (!before.equals(after)) {
                throw new ConfigurationException("External plugin recovery requires a provider-specific recovery workflow: " + id);
            }
            plugins.put(id, after);
        }
        return plan(current, application, plugins, "restore");
    }

    /**
     * Resets eligible existing operational properties only. Missing keys are
     * introduced by synchronisation, not reset; protected values are retained.
     *
     * @param current selected destination snapshot
     * @return validated reset plan
     */
    static ConfigurationRecoveryPlan reset(ConfigurationDatabaseSnapshot current) {
        var session = new ConfigurationEditSession(current);
        var catalogue = new ConfigurationCatalogue();
        var application = new LinkedHashMap<>(current.application());
        if (current.applicationIncluded()) {
            var pending = new LinkedHashMap<String, String>();
            catalogue.applicationDefaults().forEach((key, value) -> {
                if (session.policy().canEdit("application", key)
                        && !Objects.equals(value, session.policy().original("application", key))) {
                    pending.put(key, value);
                }
            });
            ConfigurationEditService.validate(session, "application", pending).forEach((key, value)
                    -> application.put(key, new ConfigurationDatabaseSnapshot.StoredProperty(value, false)));
        }
        var plugins = new LinkedHashMap<>(current.plugins());
        var packaged = current.plugins().isEmpty() ? List.<String>of()
                : catalogue.plugins().stream().map(plugin -> plugin.id()).toList();
        for (var id : current.plugins().keySet()) {
            if (!packaged.contains(id)) {
                throw new ConfigurationException("Reset requires a bundled plugin definition: " + id);
            }
            var state = current.plugins().get(id);
            var release = catalogue.plugin(id);
            if (state.descriptor().configurationVersion() != release.descriptor().configurationVersion()
                    || !state.descriptor().implementationClass().equals(release.descriptor().implementationClass())) {
                throw new ConfigurationException("Synchronise the plugin before reset: " + id);
            }
            var scope = "plugin:" + id;
            var pending = new LinkedHashMap<String, String>();
            release.properties().forEach((key, value) -> {
                if (session.policy().canEdit(scope, key)
                        && !Objects.equals(value, session.policy().original(scope, key))) {
                    pending.put(key, value);
                }
            });
            var values = new LinkedHashMap<>(state.properties());
            values.putAll(ConfigurationEditService.validate(session, scope, pending));
            plugins.put(id, new ConfigurationDatabaseSnapshot.PluginState(state.descriptor(), values));
        }
        return plan(current, application, plugins, "reset");
    }

    /**
     * Checks application encryption flags and validates the restored runtime.
     *
     * @param application saved application properties
     * @param cipher installation cipher
     */
    private static void validateApplication(Map<String, ConfigurationDatabaseSnapshot.StoredProperty> application,
            ConfigurationPasswordCipher cipher) {
        var values = new LinkedHashMap<String, String>();
        application.forEach((key, property) -> {
            if (property.encrypted()) {
                if (!cipher.isEncrypted(property.value())) {
                    throw new ConfigurationException("Invalid saved application encryption flag.");
                }
                values.put(key, cipher.decrypt(property.value()));
            } else {
                values.put(key, property.value());
            }
        });
        ConfigurationSynchronisationPlanner.validateApplication(values);
    }

    /**
     * Validates matching bundled implementation and a supported saved version.
     * A deliberate restore may roll back a known migration, but never restore
     * an unsupported version or an incompatible implementation.
     *
     * @param before installed plugin
     * @param after saved plugin
     * @param release packaged definition
     */
    private static void validatePlugin(ConfigurationDatabaseSnapshot.PluginState before,
            ConfigurationDatabaseSnapshot.PluginState after, PluginRegistration release) {
        var descriptor = after.descriptor();
        var id = descriptor.id();
        var raw = after.properties();
        if (!descriptor.implementationClass().equals(release.descriptor().implementationClass())
                || !id.equals(raw.get("plugin.id"))
                || !descriptor.implementationClass().equals(raw.get("plugin.implementation-class"))
                || !Integer.toString(descriptor.configurationVersion()).equals(raw.getOrDefault("plugin.configuration-version", "1"))
                || !Boolean.toString(descriptor.enabled()).equalsIgnoreCase(raw.getOrDefault("plugin.enabled", "true"))) {
            throw new ConfigurationException("Backup registry and plugin definition disagree for " + id);
        }
        ConfigurationMigrationRegistry.validate(id, before.descriptor().configurationVersion(),
                release.descriptor().configurationVersion());
        ConfigurationMigrationRegistry.validate(id, descriptor.configurationVersion(),
                release.descriptor().configurationVersion());
        try {
            var definition = new PropertiesPluginDefinitionLoader().parse(raw);
            new PluginDefinitionValidator().validate(definition);
            ConfigurationSynchronisationPlanner.validateProvider(descriptor, definition);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            throw new ConfigurationException("Saved configuration is not valid for the installed provider: " + id);
        }
    }

    /**
     * Builds an opaque plan with a value-free report.
     *
     * @param current selected destination
     * @param application proposed application properties
     * @param plugins proposed plugin states
     * @param operation recovery operation
     * @return recovery plan
     */
    private static ConfigurationRecoveryPlan plan(ConfigurationDatabaseSnapshot current,
            Map<String, ConfigurationDatabaseSnapshot.StoredProperty> application,
            Map<String, ConfigurationDatabaseSnapshot.PluginState> plugins, String operation) {
        var after = new ConfigurationDatabaseSnapshot(current.server(), current.database(),
                current.applicationIncluded(), current.allPlugins(), application, plugins);
        var report = new ArrayList<String>();
        report.add(operation.equals("restore")
                ? "Restore selected saved configuration, including protected values and registry state."
                : "Reset supported installed operational values; protected and structural settings are retained.");
        if (current.applicationIncluded()) {
            report.add("Application:");
            if (operation.equals("restore")) {
                report.add("  Saved credentials may require matching database login credentials at restart.");
            }
            describe(report, current.application(), application);
        }
        for (var id : current.plugins().keySet().stream().sorted().toList()) {
            var before = current.plugins().get(id);
            var next = plugins.get(id);
            report.add(id + " (configuration version " + before.descriptor().configurationVersion()
                    + " -> " + next.descriptor().configurationVersion() + "):");
            if (!before.descriptor().equals(next.descriptor())) {
                report.add("  RESTORE REGISTRY METADATA / ENABLED STATE / VERSION");
            }
            describe(report, before.properties(), next.properties());
        }
        if (current.equals(after)) {
            report.add("No configuration changes required.");
        }
        return new ConfigurationRecoveryPlan(current, after, operation, report);
    }

    /**
     * Appends deterministic differences without including stored values.
     *
     * @param report destination report
     * @param before current properties
     * @param after proposed properties
     */
    private static void describe(List<String> report, Map<String, ?> before, Map<String, ?> after) {
        var keys = new TreeSet<>(before.keySet());
        keys.addAll(after.keySet());
        for (var key : keys) {
            if (!before.containsKey(key)) {
                report.add("  ADD " + key);
            } else if (!after.containsKey(key)) {
                report.add("  REMOVE " + key);
            } else if (!Objects.equals(before.get(key), after.get(key))) {
                report.add("  REPLACE " + key);
            }
        }
    }
}
