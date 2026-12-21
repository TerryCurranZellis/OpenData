/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.config.model.PluginDefinition;
import java.lang.reflect.Modifier;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

/**
 * Plans validated synchronisation without SQL or filesystem writes.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationSynchronisationPlanner {

    /**
     * Prevents instantiation of the static planner.
     */
    private ConfigurationSynchronisationPlanner() {
    }

    /**
     * Plans changes against the current release catalogue.
     *
     * @param snapshot consistent installed state
     * @return immutable validated plan
     */
    static ConfigurationSynchronisationPlan plan(ConfigurationDatabaseSnapshot snapshot) {
        var catalogue = new ConfigurationCatalogue();
        var report = new ArrayList<String>();
        var additions = new LinkedHashMap<String, String>();
        var changed = new LinkedHashMap<String, ConfigurationDatabaseSnapshot.PluginState>();
        if (snapshot.applicationIncluded()) {
            var installed = new LinkedHashMap<String, String>();
            snapshot.application().forEach((key, value) -> installed.put(key, value.value()));
            var defaults = catalogue.applicationDefaults();
            var proposed = ConfigurationMergePlanner.application(installed, defaults);
            defaults.forEach((key, value) -> {
                if (!installed.containsKey(key)) {
                    additions.put(key, value);
                }
            });
            validateApplication(proposed);
            describe(report, "Application", installed, defaults, proposed);
        }
        var packaged = snapshot.plugins().isEmpty() ? List.<String>of()
                : catalogue.plugins().stream().map(PluginDescriptor::id).toList();
        for (var id : snapshot.plugins().keySet().stream().sorted().toList()) {
            if (!packaged.contains(id)) {
                report.add(id + ": no packaged definition; retained unchanged.");
                continue;
            }
            var state = snapshot.plugins().get(id);
            var release = catalogue.plugin(id);
            var next = plugin(state, release);
            describe(report, id + " (configuration version "
                    + state.descriptor().configurationVersion() + " -> "
                    + next.descriptor().configurationVersion() + ")",
                    state.properties(), release.properties(), next.properties());
            if (!state.equals(next)) {
                changed.put(id, next);
            }
        }
        if (additions.isEmpty() && changed.isEmpty()) {
            report.add("No configuration changes required.");
        }
        return new ConfigurationSynchronisationPlan(snapshot, additions, changed, report);
    }

    /**
     * Validates and migrates one registered packaged plugin. The registry is
     * authoritative for enabled status. Implementation identity is preserved.
     *
     * @param installed raw state
     * @param release packaged registration
     * @return proposed state, including matching registry version
     */
    static ConfigurationDatabaseSnapshot.PluginState plugin(
            ConfigurationDatabaseSnapshot.PluginState installed, PluginRegistration release) {
        var descriptor = installed.descriptor();
        var raw = installed.properties();
        var id = descriptor.id();
        var version = descriptor.configurationVersion();
        var target = release.descriptor().configurationVersion();
        if (!id.equals(release.descriptor().id())
                || !id.equals(raw.get("plugin.id"))
                || !descriptor.implementationClass().equals(raw.get("plugin.implementation-class"))
                || !descriptor.implementationClass().equals(release.descriptor().implementationClass())
                || !Integer.toString(version).equals(raw.getOrDefault("plugin.configuration-version", "1"))) {
            throw new ConfigurationException("Installed registry and packaged definition disagree for " + id);
        }
        ConfigurationMigrationRegistry.validate(id, version, target);
        var proposed = new LinkedHashMap<>(ConfigurationMergePlanner.plugin(raw, release.properties()));
        proposed.forEach((key, value) -> {
            if (!raw.containsKey(key) && !value.isBlank() && protectedDefault(key, release.properties())) {
                throw new ConfigurationException("Administrator input required for " + id + ": " + key);
            }
        });
        proposed.put("plugin.configuration-version", Integer.toString(target));
        // Preserve raw enabled value; the separate registry flag stays authoritative.
        var next = new PluginDescriptor(id, descriptor.displayName(), descriptor.description(),
                descriptor.implementationClass(), descriptor.enabled(), target);
        try {
            var definition = new PropertiesPluginDefinitionLoader().parse(proposed);
            new PluginDefinitionValidator().validate(definition);
            // Use the bundled side-effect-free validation hook, not a pipeline constructor.
            if (List.of("electric-demand", "electric-supply", "ofgem", "openmeteo",
                    "octopus", "octopus-adjustment").contains(id)) {
                validateProvider(next, definition);
            } else if (!proposed.equals(raw)) {
                throw new ConfigurationException("Provider validation is not available.");
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            throw new ConfigurationException("Proposed provider configuration failed validation for " + id);
        }
        return new ConfigurationDatabaseSnapshot.PluginState(next, proposed);
    }

    /**
     * Invokes the bundled provider's static typed-configuration validation
     * hook. This deliberately avoids constructing a pipeline (which can
     * allocate an HTTP client) or introducing a Core-to-Plugins dependency.
     *
     * @param descriptor validated packaged plugin identity
     * @param definition proposed parsed definition
     * @throws ReflectiveOperationException if the validation hook fails
     */
    static void validateProvider(PluginDescriptor descriptor, PluginDefinition definition)
            throws ReflectiveOperationException {
        var implementation = Class.forName(descriptor.implementationClass(), false,
                Thread.currentThread().getContextClassLoader());
        var method = implementation.getMethod("validateConfiguration", PluginDefinition.class);
        if (!Modifier.isStatic(method.getModifiers()) || method.getReturnType() != void.class) {
            throw new NoSuchMethodException("Expected a static void configuration validation hook.");
        }
        method.invoke(null, definition);
    }

    /**
     * Detects account-specific and credential-like defaults that must not be
     * inserted automatically. Metadata is excluded from this check.
     *
     * @param key flattened property key
     * @param release packaged values
     * @return true when administrator input is necessary
     */
    private static boolean protectedDefault(String key, Map<String, String> release) {
        var name = key.toLowerCase(Locale.ROOT);
        if (name.endsWith(".description") || name.endsWith(".type") || name.endsWith(".sensitive")) {
            return false;
        }
        return name.startsWith("credential.") || name.contains("password") || name.contains("secret")
                || name.contains("token") || name.contains("api-key") || name.contains("apikey")
                || name.contains("authorization") || name.contains("cookie") || name.contains("account.number")
                || name.endsWith(".value") && Boolean.parseBoolean(
                release.get(name.substring(0, name.length() - 6) + ".sensitive"));
    }

    /**
     * Validates the proposed application settings using the existing runtime
     * loader. No runtime pool is opened and no logging is reinitialised.
     *
     * @param proposed complete merged application values
     */
    static void validateApplication(Map<String, String> proposed) {
        try {
            ApplicationRuntimeConfiguration.load(new ConfigurationPropertiesSource() {
                /**
                 * Supplies an immutable copy of the proposed application
                 * properties.
                 *
                 * @return immutable merged application properties
                 */
                @Override
                public Map<String, String> loadApplicationProperties() {
                    return Map.copyOf(proposed);
                }

                /**
                 * Rejects plugin lookup in the application-only source.
                 *
                 * @param pluginId requested plugin
                 * @return never returns
                 */
                @Override
                public Map<String, String> loadPluginProperties(String pluginId) {
                    throw new UnsupportedOperationException("Application-only validation source.");
                }
            }, Map.of());
        } catch (RuntimeException exception) {
            throw new ConfigurationException("Proposed application configuration failed validation.");
        }
    }

    /**
     * Appends a deterministic report containing keys and actions, not values.
     *
     * @param report destination lines
     * @param scope scope label
     * @param installed original properties
     * @param defaults release properties
     * @param proposed merged properties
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
        report.add("  " + changes + " proposed key changes.");
    }
}
