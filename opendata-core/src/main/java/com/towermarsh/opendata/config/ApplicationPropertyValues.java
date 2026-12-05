/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ValidationRules;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Typed, case-insensitive access to application configuration properties.
 *
 * @author Terry Curran
 * @since 2.1.0
 * @version 4.4.0
 */
public final class ApplicationPropertyValues {

    private Map<String, String> values;

    /**
     * Creates a property reader from raw application values.
     *
     * @param values raw properties
     */
    public ApplicationPropertyValues(final Map<String, String> values) {
        Objects.requireNonNull(values, "values");
        var normalised = new LinkedHashMap<String, String>();
        values.forEach((key, value) -> normalised.put(normalise(key), value));
        this.values = Map.copyOf(normalised);
    }

    /** Returns a required, trimmed text value. */
    public String requiredText(final String name) {
        var value = values.get(normalise(name));
        try {
            return ValidationRules.requireText(value, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(
                    "Required application property is missing: " + name,
                    exception);
        }
    }

    /** Returns trimmed text or the supplied default when absent or blank. */
    public String text(final String name, final String defaultValue) {
        var value = values.get(normalise(name));
        if (value == null || value.isBlank()) {
            return Objects.requireNonNull(defaultValue, "defaultValue").trim();
        }
        return value.trim();
    }

    /** Returns an integer or the supplied default when absent or blank. */
    public int integer(final String name, final int defaultValue) {
        return parse(name, defaultValue, Integer::parseInt, "an integer");
    }

    /** Returns a Boolean or the supplied default when absent or blank. */
    public boolean bool(final String name, final boolean defaultValue) {
        return parse(name, defaultValue, ApplicationPropertyValues::parseBoolean, "a boolean");
    }

    /** Returns an ISO-8601 duration or the supplied default when absent. */
    public Duration duration(final String name, final Duration defaultValue) {
        return parse(name, Objects.requireNonNull(defaultValue, "defaultValue"),
                Duration::parse, "an ISO-8601 duration");
    }

    /**
     * Parses an application property with a typed mapper and default.
     * Invalid values are deliberately excluded from exception messages.
     *
     * @param <T> result type
     * @param name property name
     * @param defaultValue value when missing
     * @param parser type-specific parser
     * @param expectedDescription expected format
     * @return typed value or default
     */
    public <T> T parse(final String name, final T defaultValue,
            final Function<? super String, ? extends T> parser, final String expectedDescription) {
        Objects.requireNonNull(parser, "parser");
        ValidationRules.requireText(expectedDescription, "expectedDescription");
        var value = values.get(normalise(name));
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return parser.apply(value.trim());
        } catch (RuntimeException exception) {
            throw new ConfigurationException(
                    "Application property must be " + expectedDescription + ": " + name, exception);
        }
    }

    /** @return strictly parsed boolean property value */
    private static boolean parseBoolean(final String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true", "yes", "1", "on" -> true;
            case "false", "no", "0", "off" -> false;
            default -> throw new IllegalArgumentException("Unsupported boolean value");
        };
    }

    /** Returns whether a non-blank property is present. */
    public boolean contains(final String name) {
        var value = values.get(normalise(name));
        return value != null && !value.isBlank();
    }

    /**
     * Normalise.
     *
     * @param value value of value
     * @return result of normalise
     */
    private static String normalise(final String value) {
        return Objects.requireNonNull(value, "property name").trim().toLowerCase(Locale.ROOT);
    }
}
