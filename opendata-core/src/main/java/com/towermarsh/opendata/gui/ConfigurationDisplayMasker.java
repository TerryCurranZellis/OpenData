/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.config.ConfigurationValueProtection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Converts configuration maps into safe read-only GUI values.
 *
 * <p>
 * Plugin property definitions can explicitly mark a value as sensitive with a
 * companion {@code .sensitive=true} property. Conventional secret-bearing
 * property names are also masked defensively.</p>
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
final class ConfigurationDisplayMasker {

    /**
     * Replacement display text for protected configuration values.
     */
    static final String MASKED_VALUE = "********";

    /**
     * Builds sorted, masked display entries.
     *
     * @param values raw properties
     * @return safe display rows
     */
    static List<ConfigurationDisplayEntry> entries(Map<String, String> values) {
        var source = Map.copyOf(Objects.requireNonNull(values, "values"));
        return source.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(entry -> new ConfigurationDisplayEntry(
                        entry.getKey(),
                        shouldMask(entry.getKey(), source)
                        ? MASKED_VALUE
                        : Objects.toString(entry.getValue(), "")))
                .toList();
    }

    /**
     * Determines whether a configuration value requires masking.
     *
     * @param key property key
     * @param values value of values
     * @return true when the value is protected
     */
    static boolean shouldMask(String key, Map<String, String> values) {
        return ConfigurationValueProtection.shouldMask(key, values);
    }

    /**
     * Creates a configuration display masker instance.
     */
    private ConfigurationDisplayMasker() {
    }
}
