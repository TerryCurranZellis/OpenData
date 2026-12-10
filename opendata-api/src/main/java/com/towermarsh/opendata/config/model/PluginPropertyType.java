/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

import com.towermarsh.opendata.foundation.DataValues;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Function;

/**
 * Declared type of a plugin-specific configuration property.
 *
 * @author Terry Curran
 * @version 4.5.0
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
    URI(URI::create),
    
    /**
     * ISO-8601 local date (yyyy-MM-dd).
     */
    DATE(LocalDate::parse),
    
    /**
     * ISO-8601 local time, without an offset.
     */
    TIME(LocalTime::parse),
    
    /**
     * ISO-8601 local date and time, without an offset.
     */
    DATETIME(LocalDateTime::parse);

    private final Function<String, ?> parser;

    PluginPropertyType(Function<String, ?> parser) {
        this.parser = parser;
    }

    /**
     * Converts a supplied value according to its declared type.
     * Missing-value and whitespace policies belong to the caller.
     * @param value supplied property text
     * @return converted value
     * @since 4.5.0
     */
    public Object parse(String value) {
        return parser.apply(value);
    }
}
