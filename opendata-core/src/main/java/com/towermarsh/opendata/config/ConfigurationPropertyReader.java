/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * Consistent key normalisation and Java properties decoding for Core bootstrap,
 * packaged and external configuration sources.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
final class ConfigurationPropertyReader {

    /**
     * Normalises a configuration key using a locale-independent convention.
     *
     * @param key raw property name
     * @return trimmed lower-case key
     */
    static String normaliseKey(String key) {
        var normalised = validateUnicode(Objects.requireNonNull(key, "property name")).trim().toLowerCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            throw new ConfigurationException("Configuration property names must not be blank.");
        }
        return normalised;
    }

    /**
     * Reads Java properties from a caller-owned reader. Rejects ambiguous
     * case-insensitive keys instead of selecting an arbitrary value. Identical
     * normalised values are permitted.
     *
     * @param reader reader opened with the appropriate character encoding
     * @return mutable, deterministically ordered property map
     * @throws IOException if the reader fails
     */
    static Map<String, String> read(Reader reader) throws IOException {
        var properties = new Properties();
        properties.load(reader);
        var values = new LinkedHashMap<String, String>();
        for (var name : properties.stringPropertyNames().stream().sorted().toList()) {
            var key = normaliseKey(name);
            var value = validateUnicode(properties.getProperty(name)).trim();
            var previous = values.putIfAbsent(key, value);
            if (previous != null && !previous.equals(value)) {
                throw new ConfigurationException("Conflicting configuration property: " + key);
            }
        }
        return values;
    }

    /**
     * Validates decoded text, including Java property escape sequences. No key
     * or value contents appear in the failure message.
     *
     * @param value decoded property text
     * @return unchanged text
     */
    static String validateUnicode(String value) {
        try {
            return UnicodeText.requireWellFormed(value, "configuration text");
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException("Configuration contains an unpaired Unicode surrogate.", exception);
        }
    }

    /**
     * Prevents instantiation of this utility class.
     */
    private ConfigurationPropertyReader() {
    }
}
