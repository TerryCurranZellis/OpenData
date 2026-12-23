/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.validation;

import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyDefinition;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Provides consistent typed access to resolved plugin property values.
 *
 * <p>
 * Error messages identify the plugin and property but deliberately omit the
 * property value so that sensitive configuration is not accidentally logged.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class PluginPropertyValues {

    /** Resolved plugin definition providing configuration values. */
    private final PluginDefinition definition;

    /**
     * Creates a typed property reader.
     *
     * @param definition resolved plugin definition
     */
    public PluginPropertyValues(PluginDefinition definition) {
        this.definition = Objects.requireNonNull(definition, "definition");
    }

    /**
     * Returns required non-blank text.
     *
     * @param name property name
     * @return trimmed text
     */
    public String requiredText(String name) {
        return raw(name).orElseThrow(() -> missing(name));
    }

    /**
     * Returns non-blank text or a default value.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return trimmed text
     */
    public String text(String name, String defaultValue) {
        return raw(name).orElseGet(
                () -> DataValues.requireText(defaultValue, name + " default"));
    }

    /**
     * Returns an integer value or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed integer
     */
    public int integer(String name, int defaultValue) {
        return parse(name, Integer.toString(defaultValue), Integer::parseInt, "an integer");
    }

    /**
     * Returns a long value or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed long
     */
    public long longValue(String name, long defaultValue) {
        return parse(name, Long.toString(defaultValue), Long::parseLong, "a long integer");
    }

    /**
     * Returns a double value or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed double
     */
    public double doubleValue(String name, double defaultValue) {
        return parse(name, Double.toString(defaultValue), Double::parseDouble, "a decimal number");
    }

    /**
     * Returns a required double value.
     *
     * @param name property name
     * @return parsed double
     */
    public double requiredDouble(String name) {
        return parseRequired(name, Double::parseDouble, "a decimal number");
    }

    /**
     * Returns a decimal value or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed decimal
     */
    public BigDecimal decimal(String name, BigDecimal defaultValue) {
        Objects.requireNonNull(defaultValue, "defaultValue");
        return parse(name, defaultValue.toPlainString(), BigDecimal::new, "a decimal number");
    }

    /**
     * Returns a boolean value or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed boolean
     */
    public boolean booleanValue(String name, boolean defaultValue) {
        return parse(
                name,
                Boolean.toString(defaultValue),
                DataValues::parseBoolean,
                "a boolean");
    }

    /**
     * Returns an ISO-8601 duration or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed duration
     */
    public Duration duration(String name, Duration defaultValue) {
        Objects.requireNonNull(defaultValue, "defaultValue");
        return parse(name, defaultValue.toString(), Duration::parse, "an ISO-8601 duration");
    }

    /**
     * Resolves an HTTP timeout using canonical and legacy property keys.
     *
     * @param property HTTP timeout definition
     * @param defaultValue provider-specific fallback
     * @return positive timeout
     * @since 4.5.0
     */
    public Duration httpTimeout(HttpTimeoutProperty property, Duration defaultValue) {
        Objects.requireNonNull(property, "property");
        for (var key : property.keys()) {
            var parsed = parseOptional(key, value -> property.parse(key, value), "a positive HTTP timeout");
            if (parsed.isPresent()) {
                return parsed.get();
            }
        }
        return DataValues.requirePositive(defaultValue, property.key());
    }

    /**
     * Resolves an HTTP timeout using the framework default.
     *
     * @param property HTTP timeout definition
     * @return positive timeout
     * @since 4.5.0
     */
    public Duration httpTimeout(HttpTimeoutProperty property) {
        return httpTimeout(property, property.defaultValue());
    }

    /**
     * Reads optional per-plugin HTTP retry settings, falling back to shared
     * defaults.
     *
     * @return validated retry policy
     * @since 4.5.0
     */
    public HttpRetryPolicy httpRetryPolicy() {
        var defaults = HttpRetryPolicy.defaults();
        return new HttpRetryPolicy(
                integer(HttpRetryPolicy.MAX_ATTEMPTS_KEY, defaults.maxAttempts()),
                duration(HttpRetryPolicy.INITIAL_DELAY_KEY, defaults.initialDelay()));
    }

    /**
     * Returns a required ISO local date.
     *
     * @param name property name
     * @return parsed date
     */
    public LocalDate requiredDate(String name) {
        return parseRequired(name, DateTimeParsers::parseIsoDate, "an ISO date in yyyy-MM-dd form");
    }

    /**
     * Returns an optional ISO local date.
     *
     * @param name property name
     * @return optional parsed date
     */
    public Optional<LocalDate> optionalDate(String name) {
        return parseOptional(name, DateTimeParsers::parseIsoDate, "an ISO date in yyyy-MM-dd form");
    }

    /**
     * Returns a required ISO local time.
     *
     * @param name property name
     * @return parsed local time
     * @since 4.5.0
     */
    public LocalTime requiredTime(String name) {
        return parseRequired(name, DateTimeParsers::parseIsoTime, "an ISO local time");
    }

    /**
     * Returns an optional ISO local time.
     *
     * @param name property name
     * @return optional local time
     * @since 4.5.0
     */
    public Optional<LocalTime> optionalTime(String name) {
        return parseOptional(name, DateTimeParsers::parseIsoTime, "an ISO local time");
    }

    /**
     * Returns a required ISO local date-time.
     *
     * @param name property name
     * @return parsed local date-time
     * @since 4.5.0
     */
    public LocalDateTime requiredDateTime(String name) {
        return parseRequired(name, DateTimeParsers::parseIsoDateTime, "an ISO local date-time");
    }

    /**
     * Returns an optional ISO local date-time.
     *
     * @param name property name
     * @return optional local date-time
     * @since 4.5.0
     */
    public Optional<LocalDateTime> optionalDateTime(String name) {
        return parseOptional(name, DateTimeParsers::parseIsoDateTime, "an ISO local date-time");
    }

    /**
     * Returns a path or its supplied default.
     *
     * @param name property name
     * @param defaultValue fallback path
     * @return parsed path
     * @since 4.5.0
     */
    public Path path(String name, Path defaultValue) {
        Objects.requireNonNull(defaultValue, "defaultValue");
        return parseOptional(name, Path::of, "a file-system path").orElse(defaultValue);
    }

    /**
     * Returns a required path.
     *
     * @param name property name
     * @return parsed path
     */
    public Path requiredPath(String name) {
        return parseRequired(name, Path::of, "a file-system path");
    }

    /**
     * Returns a URI or a default.
     *
     * @param name property name
     * @param defaultValue fallback value
     * @return parsed URI
     */
    public URI uri(String name, URI defaultValue) {
        Objects.requireNonNull(defaultValue, "defaultValue");
        return parse(name, defaultValue.toString(), URI::create, "a URI");
    }

    /**
     * Parses one required property with a caller-supplied parser.
     *
     * @param name property name
     * @param parser parser implementation
     * @param expectedDescription expected format description
     * @param <T> parsed type
     * @return parsed value
     */
    public <T> T parseRequired(
            String name,
            DataValues.Parser<T> parser,
            String expectedDescription) {
        return parseValue(name, requiredText(name), parser, expectedDescription);
    }

    /**
     * Parses a property only when a non-empty value is present.
     *
     * @param <T> result type
     * @param name property name
     * @param parser type-specific parser
     * @param expectedDescription expected format
     * @return optional parsed value
     * @since 4.5.0
     */
    public <T> Optional<T> parseOptional(String name, DataValues.Parser<T> parser,
            String expectedDescription) {
        return raw(name).map(value -> parseValue(name, value, parser, expectedDescription));
    }

    /**
     * Parses one optional property, applying a textual default when absent.
     *
     * @param name property name
     * @param defaultValue textual fallback value
     * @param parser parser implementation
     * @param expectedDescription expected format description
     * @param <T> parsed type
     * @return parsed value
     */
    public <T> T parse(
            String name,
            String defaultValue,
            DataValues.Parser<T> parser,
            String expectedDescription) {
        var value = raw(name).orElseGet(
                () -> DataValues.requireText(defaultValue, name + " default"));
        return parseValue(name, value, parser, expectedDescription);
    }

    /**
     * Resolves a property and applies its legacy trim/non-empty policy.
     *
     * @param name property name
     * @return optional normalised property text
     */
    private Optional<String> raw(String name) {
        DataValues.requireText(name, "property name");
        return definition.findProperty(name)
                .map(PluginPropertyDefinition::value)
                .flatMap(DataValues::trimmedNonEmpty);
    }

    /**
     * Converts a property with plugin-specific error context.
     *
     * @param <T> converted type
     * @param name property name
     * @param value property text
     * @param parser type-specific conversion
     * @param expectedDescription expected format
     * @return converted value
     */
    private <T> T parseValue(
            String name,
            String value,
            DataValues.Parser<T> parser,
            String expectedDescription) {
        Objects.requireNonNull(parser, "parser");
        DataValues.requireText(expectedDescription, "expectedDescription");
        return DataValues.parse(value, parser,
                exception -> invalid(name, expectedDescription, exception));
    }

    /**
     * Creates the diagnostic for a missing required property.
     *
     * @param name property name
     * @return validation exception
     */
    private IllegalArgumentException missing(String name) {
        return new IllegalArgumentException(
                "Plugin '" + definition.id() + "' requires property '" + name + "'.");
    }

    /**
     * Creates the diagnostic for an invalid typed property without including
     * its raw value in the message.
     *
     * @param name property name
     * @param expectedDescription expected format
     * @param cause original conversion error
     * @return validation exception
     */
    private IllegalArgumentException invalid(
            String name,
            String expectedDescription,
            Exception cause) {
        return new IllegalArgumentException(
                "Plugin '" + definition.id() + "' property '" + name
                + "' must be " + expectedDescription + '.',
                cause);
    }

}
