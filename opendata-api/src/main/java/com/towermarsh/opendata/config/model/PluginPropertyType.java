/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.Function;

/**
 * Declared type of a plugin-specific configuration property.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public enum PluginPropertyType {

    /**
     * String
     */
    STRING(value -> value),
    /**
     * Integer value
     */
    INTEGER(Integer::parseInt),
    /**
     * Long value
     */
    LONG(Long::parseLong),
    /**
     * Boolean
     */
    BOOLEAN(DataValues::parseBoolean),
    /**
     * decimal (real) number
     */
    DECIMAL(BigDecimal::new),
    /**
     * whether we hold for a few seconds or a few hours
     */
    DURATION(Duration::parse),
    /**
     * path
     */
    PATH(Path::of),
    /**
     * URI
     */
    URI(java.net.URI::create),
    /**
     * ISO-8601 local date (yyyy-MM-dd).
     */
    DATE(DateTimeParsers::parseIsoDate),
    /**
     * ISO-8601 local time, without an offset.
     */
    TIME(DateTimeParsers::parseIsoTime),
    /**
     * ISO-8601 local date and time, without an offset.
     */
    DATETIME(DateTimeParsers::parseIsoDateTime);

    /** Conversion function used to interpret a textual property value. */
    private final Function<String, ?> parser;

    /**
     * Associates a declared type with its conversion function.
     *
     * @param parser type-specific conversion
     */
    PluginPropertyType(Function<String, ?> parser) {
        this.parser = parser;
    }

    /**
     * Converts a supplied value according to its declared type. Missing-value
     * and whitespace policies belong to the caller.
     *
     * @param value supplied property text
     * @return converted value
     * @since 4.5.0
     */
    public Object parse(String value) {
        return parser.apply(value);
    }
}
