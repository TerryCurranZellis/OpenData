/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Normalises legacy timeout groups without modifying their backing store.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class HttpTimeoutProperties {

    /**
     * Overlays caller values on stored values, treating equivalent timeout keys
     * as one logical value. Metadata from the source remains available.
     *
     * @param source stored property map
     * @param overrides caller overrides
     * @return combined raw values
     */
    static Map<String, String> overlay(Map<String, String> source, Map<String, String> overrides) {
        var result = new LinkedHashMap<>(source);
        var normalised = new LinkedHashMap<String, String>();
        Objects.requireNonNull(overrides, "overrides").forEach((key, value)
                -> normalised.put(key.trim().toLowerCase(Locale.ROOT), value == null ? "" : value.trim()));
        for (var timeout : HttpTimeoutProperty.values()) {
            if (timeout.keys().stream().anyMatch(key -> normalised.containsKey(prefix(key) + "value"))) {
                timeout.keys().forEach(key -> result.remove(prefix(key) + "value"));
            }
        }
        result.putAll(normalised);
        return result;
    }

    /**
     * Copies a property map, replacing timeout aliases by canonical DURATION
     * groups. The first nonblank value in key precedence order wins.
     *
     * @param source raw property map
     * @return canonicalised copy
     */
    static Map<String, String> canonicalise(Map<String, String> source) {
        var result = new LinkedHashMap<>(source);
        for (var timeout : HttpTimeoutProperty.values()) {
            var canonicalPrefix = prefix(timeout.key());
            var fields = new LinkedHashMap<String, String>();
            for (var key : timeout.keys().reversed()) {
                var legacyPrefix = prefix(key);
                source.forEach((name, value) -> {
                    if (name.startsWith(legacyPrefix)) {
                        fields.put(name.substring(legacyPrefix.length()), value);
                        result.remove(name);
                    }
                });
            }
            if (fields.isEmpty()) {
                continue;
            }
            var selected = timeout.keys().stream()
                    .filter(key -> {
                        var value = source.get(prefix(key) + "value");
                        return value != null && !value.isBlank();
                    })
                    .findFirst();
            if (selected.isPresent()) {
                var key = selected.get();
                try {
                    fields.put("value", timeout.parse(key, source.get(prefix(key) + "value")).toString());
                } catch (RuntimeException exception) {
                    throw new ConfigurationException("Property '" + key + "' must be a positive HTTP timeout.", exception);
                }
            } else if (fields.containsKey("value")) {
                fields.put("value", "");
            }
            fields.put("type", PluginPropertyType.DURATION.name());
            fields.forEach((name, value) -> result.put(canonicalPrefix + name, value));
        }
        return result;
    }

    /**
     * Returns the property group prefix.
     *
     * @param key property key
     * @return flattened property prefix
     */
    private static String prefix(String key) {
        return "property." + key + ".";
    }

    /**
     * Prevents instantiation of this utility class.
     */
    private HttpTimeoutProperties() {
    }
}
