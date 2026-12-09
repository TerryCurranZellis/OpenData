/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.core.database.SQLServerResource;
import com.towermarsh.opendata.core.plugin.JdbcPluginRegistry;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Read-only installed configuration comparison and synchronisation preview.
 * Reports keys and action categories, never raw property values.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationInspectionService {

    /**
     * Inspects selected installed scopes, including disabled plugins.
     *
     * @param application include application configuration
     * @param ids selected registered plugin identifiers
     * @param allPlugins include all registered plugins
     * @return immutable report lines with no property values
     */
    public List<String> inspect(boolean application, List<String> ids, boolean allPlugins) {
        var loader = new ApplicationBootstrapPropertiesLoader(new AesConfigurationPasswordCipher());
        if (loader.initialisationRequested()) {
            throw new ConfigurationException("Initial setup must be completed before inspecting installed configuration.");
        }
        var bootstrap = loader.load(Map.of());
        var catalogue = new ConfigurationCatalogue();
        var report = new ArrayList<String>();
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            var source = new JdbcConfigurationPropertiesSource(database);
            if (application) {
                var installed = source.loadApplicationProperties();
                var defaults = catalogue.applicationDefaults();
                describe(report, "Application", installed, defaults,
                        ConfigurationMergePlanner.application(installed, defaults));
            }
            var registry = new JdbcPluginRegistry(database);
            var selected = allPlugins ? registry.list()
                    : ids.stream().map(id -> registry.find(id).orElseThrow(
                            () -> new ConfigurationException("Selected plugin is not registered."))).toList();
            var packaged = catalogue.plugins().stream().map(plugin -> plugin.id()).collect(Collectors.toSet());
            for (var plugin : selected) {
                if (!packaged.contains(plugin.id())) {
                    report.add(plugin.id() + ": no release catalogue; no changes proposed.");
                    continue;
                }
                var installed = source.loadPluginProperties(plugin.id());
                var defaults = catalogue.plugin(plugin.id()).properties();
                describe(report, plugin.id() + " (installed version " + plugin.configurationVersion() + ")",
                        installed, defaults, ConfigurationMergePlanner.plugin(installed, defaults));
            }
            if (allPlugins && selected.isEmpty()) {
                report.add("No registered plugins.");
            }
        }
        report.add("Preview only. No database or configuration file changes were made.");
        return List.copyOf(report);
    }

    /**
     * Appends key-only differences without exposing property values.
     * @param report destination report
     * @param scope scope display label
     * @param installed stored property map
     * @param defaults release default map
     * @param proposed proposed merged map
     */
    private static void describe(List<String> report, String scope, Map<String, String> installed,
            Map<String, String> defaults, Map<String, String> proposed) {
        report.add(scope + ":");
        var keys = new TreeSet<>(installed.keySet());
        keys.addAll(proposed.keySet());
        var changes = 0;
        for (var key : keys) {
            if (!installed.containsKey(key)) {
                report.add("  ADD " + key);
                changes++;
            } else if (!proposed.containsKey(key)) {
                report.add("  MIGRATE LEGACY KEY " + key);
                changes++;
            } else if (!Objects.equals(installed.get(key), proposed.get(key))) {
                report.add("  UPDATE METADATA OR MIGRATE " + key);
                changes++;
            } else if (!defaults.containsKey(key)) {
                report.add("  RETAIN INSTALLED ONLY " + key);
            } else if (!Objects.equals(installed.get(key), defaults.get(key))) {
                report.add("  RETAIN INSTALLED VALUE " + key);
            }
        }
        report.add("  " + changes + " proposed key changes (not a write-ready migration plan).");
    }
}
