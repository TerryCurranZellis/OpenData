/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds safe display rows for the phase-two read-only catalogue comparison.
 * Raw key differences are intentionally not interpreted as migration actions.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationManagementComparison {

    private static final Set<String> SAFE_APPLICATION_KEYS = Set.of(
            "application.version", "application.use-database-properties",
            "database.driver-class", "database.user", "database.pool.name",
            "database.pool.max-total", "database.pool.max-idle", "database.pool.min-idle",
            "database.pool.max-wait-seconds", "database.pool.validation-query",
            "execution.max-parallel-plugins", "execution.shutdown-timeout-seconds",
            "logging.directory", "logging.file-limit-bytes", "logging.file-count", "logging.append");

    private ConfigurationManagementComparison() {
    }

    /**
     * Compares raw stored and default values without revealing protected data.
     *
     * @param current installed properties
     * @param defaults release properties
     * @param application whether the scope is application-level
     * @return immutable display rows
     */
    static List<ConfigurationManagementSnapshot.Row> compare(Map<String, String> current,
            Map<String, String> defaults, boolean application) {
        var keys = new TreeSet<String>();
        keys.addAll(current.keySet());
        keys.addAll(defaults.keySet());
        return keys.stream()
                .filter(key -> application || !metadata(key))
                .map(key -> row(key, current, defaults, application))
                .toList();
    }

    /**
     * Identifies property metadata shown in the associated value row.
     * @param key flattened key
     * @return true for type, description or sensitivity metadata
     */
    private static boolean metadata(String key) {
        return key.startsWith("property.") && (key.endsWith(".type")
                || key.endsWith(".description") || key.endsWith(".sensitive"));
    }

    /**
     * Builds a masked comparison row for a single key.
     * @param key property key
     * @param current installed properties
     * @param defaults release properties
     * @param application whether this is application configuration
     * @return safe comparison row
     */
    private static ConfigurationManagementSnapshot.Row row(String key,
            Map<String, String> current, Map<String, String> defaults, boolean application) {
        var present = current.containsKey(key);
        var available = defaults.containsKey(key);
        var protectedValue = protectedValue(key, current, defaults, application);
        var status = !present ? "Catalogue only" : !available ? "Installed only"
                : protectedValue ? "Protected" : Objects.equals(current.get(key), defaults.get(key))
                ? "Default" : "Customised";
        var prefix = key.endsWith(".value") ? key.substring(0, key.length() - 6) : "";
        var type = prefix.isEmpty() ? "" : defaults.getOrDefault(prefix + ".type",
                current.getOrDefault(prefix + ".type", ""));
        // Type names from external definitions must not carry arbitrary text.
        if (!type.matches("(?i)STRING|INTEGER|LONG|DECIMAL|DOUBLE|BOOLEAN|DURATION|PATH|URI|DATE|TIME|DATETIME")) {
            type = "";
        }
        var description = prefix.isEmpty() ? "" : defaults.getOrDefault(prefix + ".description", "");
        return new ConfigurationManagementSnapshot.Row(key,
                display(current, key, protectedValue), display(defaults, key, protectedValue),
                type, status, description);
    }

    /**
     * Formats a present or absent property without disclosing protected data.
     * @param values source map
     * @param key property key
     * @param protectedValue whether the value must be masked
     * @return display value
     */
    private static String display(Map<String, String> values, String key, boolean protectedValue) {
        if (!values.containsKey(key)) {
            return "—";
        }
        return protectedValue ? ConfigurationDisplayMasker.MASKED_VALUE
                : Objects.toString(values.get(key), "");
    }

    /**
     * Determines whether either source requires masking.
     * @param key property key
     * @param current installed properties
     * @param defaults release properties
     * @param application whether this is application configuration
     * @return true when both displayed values must be masked
     */
    private static boolean protectedValue(String key, Map<String, String> current,
            Map<String, String> defaults, boolean application) {
        var name = key.toLowerCase(Locale.ROOT);
        if (ConfigurationDisplayMasker.shouldMask(key, current)
                || ConfigurationDisplayMasker.shouldMask(key, defaults)
                || name.contains("authorization") || name.contains("cookie")
                || name.contains("account.number") || name.contains("aes-key")
                || name.contains(".header.") || name.contains(".query.")
                || name.endsWith(".url") || name.contains("uri")
                || name.contains("key-file") || name.contains("credential")) {
            return true;
        }
        if (hasSecretText(current.get(key)) || hasSecretText(defaults.get(key))) {
            return true;
        }
        if (application) {
            return !SAFE_APPLICATION_KEYS.contains(name);
        }
        // Unknown externally supplied values are not exposed by default.
        return !defaults.containsKey(key) && !(name.startsWith("property.")
                && name.endsWith(".value") && "false".equalsIgnoreCase(
                        current.get(name.substring(0, name.length() - 6) + ".sensitive")));
    }

    /**
     * Detects common embedded credential markers as a defensive precaution.
     * @param value candidate raw property value
     * @return true if a credential marker is detected
     */
    private static boolean hasSecretText(String value) {
        if (value == null) {
            return false;
        }
        var lower = value.toLowerCase(Locale.ROOT);
        return lower.startsWith("{enc") || lower.contains("password=")
                || lower.contains("token=") || lower.contains("secret=")
                || lower.contains("authorization:") || lower.contains("bearer ")
                || lower.contains("://") && (lower.contains("@") || lower.contains("?"));
    }
}
