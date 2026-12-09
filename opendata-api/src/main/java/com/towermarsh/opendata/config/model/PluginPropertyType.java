/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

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
    STRING,

    /**
     * Integer value
     */
    INTEGER,

    /**
     * Long value
     */
    LONG,

    /**
     * Boolean
     */
    BOOLEAN,

    /**
     * decimal (real) number
     */
    DECIMAL,

    /**
     * whether we hold for a few seconds or a few hours
     */
    DURATION,

    /**
     * path
     */
    PATH,

    /**
     * URI
     */
    URI,
    
    /**
     * ISO-8601 local date (yyyy-MM-dd).
     */
    DATE,
    
    /**
     * ISO-8601 local time, without an offset.
     */
    TIME,
    
    /**
     * ISO-8601 local date and time, without an offset.
     */
    DATETIME
}
