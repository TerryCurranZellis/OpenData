/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Shared defensive protection of configuration values in diagnostic displays.
 * This is not a general-purpose secret detection or credential entry system.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class ConfigurationValueProtection {


    /**
     * Identifies a value that must not be displayed in a CLI or GUI diagnostic.
     *
     * @param key flattened property key
     * @param values source property map
     * @return true if the name, sensitivity declaration or contents require
     * masking
     */
    public static boolean shouldMask(String key, Map<String, String> values) {
        var name = Objects.requireNonNull(key, "key").trim().toLowerCase(Locale.ROOT);
        if (name.contains("password") || name.contains("passwd") || name.contains("secret")
                || name.contains("token") || name.contains("credential") || name.contains("api-key")
                || name.contains("api_key") || name.contains("apikey") || name.contains("authorization")
                || name.contains("cookie") || name.contains("account.number") || name.contains("account-number")
                || name.contains("account_number") || name.contains("aes-key")
                || name.contains("key-file") || name.contains(".header.") || name.contains(".query.")
                || name.endsWith(".url") || name.endsWith(".uri") || name.endsWith("-url.value")
                || name.endsWith(".url.value") || name.endsWith("-uri.value") || name.endsWith(".uri.value")) {
            return true;
        }
        if (containsSecretMarker(values.get(key))) {
            return true;
        }
        if (name.endsWith(".value")) {
            var sensitivity = name.substring(0, name.length() - 6) + ".sensitive";
            return values.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(sensitivity))
                    .map(Map.Entry::getValue)
                    .filter(Objects::nonNull)
                    .anyMatch(value -> Boolean.parseBoolean(value.trim()));
        }
        return false;
    }

    /**
     * Recognises supported encryption markers and common embedded credential
     * patterns.
     *
     * @param value candidate configuration value, or null
     * @return true if a recognised credential marker is present
     */
    static boolean containsSecretMarker(String value) {
        if (value == null) {
            return false;
        }
        var lower = value.toLowerCase(Locale.ROOT);
        return lower.contains("{aes}") || lower.contains("{enc}") || lower.contains("password=")
                || lower.contains("passwd=") || lower.contains("token=") || lower.contains("secret=")
                || lower.contains("api-key=") || lower.contains("api_key=") || lower.contains("apikey=")
                || lower.contains("authorization:") || lower.contains("bearer ")
                || lower.contains("://") && (lower.contains("@") || lower.contains("?"));
    }
    /**
     * Prevents instantiation of the static protection utility.
     */
    private ConfigurationValueProtection() {
    }
}
