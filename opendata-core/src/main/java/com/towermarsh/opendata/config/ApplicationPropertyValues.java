/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.TextEncoding;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Typed, case-insensitive access to application configuration properties.
 *
 * @author Terry Curran
 * @since 2.1.0
 * @version 4.6.0
 */
public final class ApplicationPropertyValues {

    /**
     * Immutable property map indexed by normalized configuration keys.
     */
    private final Map<String, String> values;

    /**
     * Creates a property reader from raw application values.
     *
     * @param values raw properties
     */
    public ApplicationPropertyValues(Map<String, String> values) {
        Objects.requireNonNull(values, "values");
        var normalised = new LinkedHashMap<String, String>();
        values.forEach((key, value) -> normalised.put(ConfigurationPropertyReader.normaliseKey(key), value));
        this.values = Map.copyOf(normalised);
    }

    /**
     * Reads a generic application properties document using the existing
     * normalisation and conflicting-key validation. The caller owns the reader.
     *
     * @param reader decoded application properties
     * @return validated typed property reader
     * @throws IOException if reading fails
     */
    public static ApplicationPropertyValues read(Reader reader) throws IOException {
        return new ApplicationPropertyValues(ConfigurationPropertyReader.read(reader));
    }

    /**
     * Loads an application properties file as strict UTF-8, allowing one
     * initial UTF-8 BOM. No database or provider configuration is loaded.
     *
     * @param file application properties file
     * @return validated typed property reader
     * @throws IOException if the file cannot be read or decoded
     */
    public static ApplicationPropertyValues load(Path file) throws IOException {
        try (var input = Files.newInputStream(file); var reader = TextEncoding.utf8Reader(input)) {
            return read(reader);
        }
    }

    /**
     * Returns a required, trimmed text value.
     *
     * @param name property name
     * @return normalised property value
     * @throws ConfigurationException if the property is missing or blank
     */
    public String requiredText(String name) {
        var value = values.get(ConfigurationPropertyReader.normaliseKey(name));
        try {
            return DataValues.requireText(value, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(
                    "Required application property is missing: " + name,
                    exception);
        }
    }

    /**
     * Returns trimmed text or the supplied default when absent or blank.
     *
     * @param name property name
     * @param defaultValue fallback text, which may be empty
     * @return trimmed supplied value or default
     */
    public String text(String name, String defaultValue) {
        var value = values.get(ConfigurationPropertyReader.normaliseKey(name));
        return DataValues.nonBlankText(value).map(String::trim)
                .orElseGet(() -> Objects.requireNonNull(defaultValue, "defaultValue").trim());
    }

    /**
     * Returns an integer or the supplied default when absent or blank.
     *
     * @param name property name
     * @param defaultValue fallback integer
     * @return parsed or default integer
     */
    public int integer(String name, int defaultValue) {
        return parse(name, defaultValue, Integer::parseInt, "an integer");
    }

    /**
     * Returns a Boolean or the supplied default when absent or blank.
     *
     * @param name property name
     * @param defaultValue fallback Boolean
     * @return parsed or default Boolean
     */
    public boolean bool(String name, boolean defaultValue) {
        return parse(name, defaultValue, DataValues::parseBoolean, "a boolean");
    }

    /**
     * Returns an ISO-8601 duration or the supplied default when absent or
     * blank.
     *
     * @param name property name
     * @param defaultValue fallback duration
     * @return parsed or default duration
     */
    public Duration duration(String name, Duration defaultValue) {
        return parse(name, Objects.requireNonNull(defaultValue, "defaultValue"),
                Duration::parse, "an ISO-8601 duration");
    }

    /**
     * Parses an application property with a typed mapper and default. Invalid
     * values are deliberately excluded from exception messages.
     *
     * @param <T> result type
     * @param name property name
     * @param defaultValue value when missing
     * @param parser type-specific parser
     * @param expectedDescription expected format
     * @return typed value or default
     */
    public <T> T parse(String name, T defaultValue,
            Function<? super String, ? extends T> parser, String expectedDescription) {
        Objects.requireNonNull(parser, "parser");
        DataValues.requireText(expectedDescription, "expectedDescription");
        var value = values.get(ConfigurationPropertyReader.normaliseKey(name));
        var present = DataValues.nonBlankText(value);
        if (present.isEmpty()) {
            return defaultValue;
        }
        return DataValues.parse(present.get().trim(), parser::apply,
                exception -> new ConfigurationException(
                        "Application property must be " + expectedDescription + ": " + name, exception));
    }

    /**
     * Returns whether a non-blank property is present.
     *
     * @param name property name
     * @return true if the property is present and not blank
     */
    public boolean contains(String name) {
        var value = values.get(ConfigurationPropertyReader.normaliseKey(name));
        return DataValues.nonBlankText(value).isPresent();
    }

}
