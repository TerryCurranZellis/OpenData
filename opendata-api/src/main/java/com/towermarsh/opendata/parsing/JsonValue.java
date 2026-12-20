/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.util.List;

/**
 * Read-only, library-independent view of a parsed JSON value. Absent fields
 * return a missing value rather than Java null.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public interface JsonValue {

    /**
     * Selects an object property, or a missing value.
     *
     * @param name property name
     * @return property value
     */
    JsonValue field(String name);

    /**
     * Reads scalar text, using a fallback for null or missing values.
     *
     * @param fallback fallback text
     * @return scalar text
     */
    String text(String fallback);

    /**
     * Reads a boolean using the parser's scalar conversion rules.
     *
     * @param fallback default for unconvertible values
     * @return boolean value
     */
    boolean booleanValue(boolean fallback);

    /**
     * Returns child values in source order for arrays and objects.
     *
     * @return immutable list of children, empty for scalar or missing values
     */
    List<JsonValue> elements();

    /**
     * Returns a JSON representation suitable for source diagnostics.
     *
     * @return JSON text, empty for a missing value
     */
    String json();
}
