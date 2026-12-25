/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.nio.charset.Charset;

/**
 * Adapts foundational validation to core configuration exception contracts.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class ConfigurationValidation {

    /**
     * Requires trimmed non-blank configuration text.
     *
     * @param value candidate value
     * @param name field name
     * @return trimmed text
     */
    static String requireText(String value, String name) {
        try {
            return DataValues.requireText(value, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(name + " must not be blank.", exception);
        }
    }

    /**
     * Checks an audited legacy configuration identifier for exact storage in
     * the agreed Latin1_General_CI_AS code page (Windows-1252).
     *
     * @param value identifier, unchanged
     * @param capacity destination VARCHAR byte limit
     * @param name safe field label
     * @return validated identifier
     */
    static String storedCode(String value, int capacity, String name) {
        try {
            return UnicodeText.requireEncodedCapacity(value, Charset.forName("windows-1252"), capacity, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(name + " cannot be stored exactly in the configured schema.", exception);
        }
    }

    /**
     * Checks a national configuration value without trimming or normalising.
     *
     * @param value raw value
     * @param capacity destination UTF-16 capacity
     * @param name safe field label
     * @return unchanged value
     */
    static String storedText(String value, int capacity, String name) {
        try {
            return UnicodeText.requireUtf16Capacity(value, capacity, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(name + " cannot be stored exactly in the configured schema.", exception);
        }
    }

    /**
     * Validates a configuration key against VARCHAR(200).
     *
     * @param key raw key
     * @return unchanged key
     */
    static String storedKey(String key) {
        return storedCode(key, 200, "property key");
    }

    /**
     * Validates a plugin id against VARCHAR(100).
     *
     * @param id raw plugin identifier
     * @return unchanged identifier
     */
    static String storedPluginId(String id) {
        return storedCode(id, 100, "plugin id");
    }

    /**
     * Prevents instantiation of this utility class.
     */
    private ConfigurationValidation() {
        // Utility class.
    }
}
