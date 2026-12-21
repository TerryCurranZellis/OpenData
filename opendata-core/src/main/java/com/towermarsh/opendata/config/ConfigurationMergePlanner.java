/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure merge planning for ADR-0070. No database or filesystem changes.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationMergePlanner {

    /**
     * Prevents instantiation of the pure merge utility.
     */
    private ConfigurationMergePlanner() {
    }

    /**
     * Preserves all existing values, including explicit empty strings.
     *
     * @param installed installed application properties
     * @param defaults release defaults
     * @return proposed merged property map
     */
    static Map<String, String> application(Map<String, String> installed, Map<String, String> defaults) {
        var result = new LinkedHashMap<>(defaults);
        result.putAll(installed);
        return Map.copyOf(result);
    }

    /**
     * Plans known timeout migrations before adding absent properties. Does not
     * advance configuration versions: ordered version migrations and
     * persistence are separate operations.
     *
     * @param installed installed plugin properties
     * @param release canonical release properties
     * @return structurally validated proposed property map
     */
    static Map<String, String> plugin(Map<String, String> installed, Map<String, String> release) {
        if (!Objects.equals(installed.get("plugin.id"), release.get("plugin.id"))) {
            throw new ConfigurationException("Installed and release plugin identifiers do not match.");
        }
        try {
            if (Integer.parseInt(installed.getOrDefault("plugin.configuration-version", "1"))
                    > Integer.parseInt(release.getOrDefault("plugin.configuration-version", "1"))) {
                throw new ConfigurationException("Installed configuration is newer than the release.");
            }
            validateAliases(installed);
            var canonical = HttpTimeoutProperties.canonicalise(installed);
            var result = new LinkedHashMap<>(canonical);
            preserveTimeoutSensitivity(installed, result);
            release.forEach((key, value) -> {
                if (!"plugin.configuration-version".equals(key) && !"plugin.enabled".equals(key)) {
                    result.putIfAbsent(key, value);
                }
            });
            // Preserve installed implementation, endpoints, operational values,
            // unknown properties and enabled state. Only known property metadata
            // is refreshed, and sensitivity can never be reduced automatically.
            release.forEach((key, value) -> {
                if (key.startsWith("property.") && (key.endsWith(".description") || key.endsWith(".type"))) {
                    result.put(key, value);
                } else if (key.startsWith("property.") && key.endsWith(".sensitive")
                        && Boolean.parseBoolean(value)) {
                    result.put(key, value);
                }
            });
            var definition = new PropertiesPluginDefinitionLoader().parse(result);
            new PluginDefinitionValidator().validate(definition);
            return Map.copyOf(result);
        } catch (RuntimeException exception) {
            // The underlying parser may include a raw property value in its
            // exception. The public planning report must never expose it.
            throw new ConfigurationException("Plugin merge could not be validated; check installed types, versions and timeout aliases.");
        }
    }

    /**
     * Rejects conflicting legacy aliases instead of silently choosing and
     * discarding a different customised value during a proposed migration.
     *
     * @param installed raw installed plugin properties
     */
    private static void validateAliases(Map<String, String> installed) {
        for (var timeout : HttpTimeoutProperty.values()) {
            String previous = null;
            var extraFields = new LinkedHashMap<String, String>();
            for (var key : timeout.keys()) {
                var prefix = "property." + key + ".";
                installed.forEach((name, fieldValue) -> {
                    if (name.startsWith(prefix)) {
                        var field = name.substring(prefix.length());
                        if (!java.util.Set.of("value", "type", "description", "sensitive").contains(field)) {
                            var earlier = extraFields.putIfAbsent(field, fieldValue);
                            if (earlier != null && !earlier.equals(fieldValue)) {
                                throw new ConfigurationException("Conflicting timeout extension metadata.");
                            }
                        }
                    }
                });
                var value = installed.get("property." + key + ".value");
                if (value == null) {
                    continue;
                }
                var canonical = value.isBlank() ? "" : timeout.parse(key, value).toString();
                if (previous != null && !previous.equals(canonical)) {
                    throw new ConfigurationException("Conflicting installed HTTP timeout aliases.");
                }
                previous = canonical;
            }
        }
    }

    /**
     * Retains the strongest sensitivity flag across equivalent timeout keys.
     * Canonicalisation must never discard a legacy true declaration.
     *
     * @param installed original flattened properties
     * @param canonical mutable canonical property map
     */
    private static void preserveTimeoutSensitivity(Map<String, String> installed,
            Map<String, String> canonical) {
        for (var timeout : HttpTimeoutProperty.values()) {
            if (timeout.keys().stream().anyMatch(key -> Boolean.parseBoolean(
                    installed.get("property." + key + ".sensitive")))) {
                canonical.put("property." + timeout.key() + ".sensitive", "true");
            }
        }
    }
}
