/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Detached, header-aware tabular row. Header presence is distinct from a
 * missing cell in a short record.
 *
 * @param rowNumber one-based source row number (logical CSV record or worksheet
 * row)
 * @param headers source headers in order
 * @param values values present in this record
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public record DataRow(
        long rowNumber, 
        List<String> headers, 
        Map<String, String> values) {

    /**
     * Copies the source metadata and values so the row outlives its parser.
     *
     * @param rowNumber one-based source row number
     * @param headers ordered source headings
     * @param values supplied values by heading
     */
    public DataRow {
        headers = List.copyOf(headers);
        values = Map.copyOf(values);
    }

    /**
     * Tests whether a column exists in the source header.
     *
     * @param column column name
     * @return true if mapped
     */
    public boolean contains(String column) {
        return headers.contains(column);
    }

    /**
     * Reads the value as supplied by the parser options.
     *
     * @param column column name
     * @return source value
     * @throws IllegalArgumentException if the column or its value is missing
     */
    public String getString(String column) {
        if (!contains(column) || !values.containsKey(column)) {
            throw new IllegalArgumentException("Missing source value: " + column);
        }
        return values.get(column);
    }

    /**
     * Returns the trimmed value of the first mapped header.
     *
     * @param aliases accepted header names in priority order
     * @return trimmed field text
     */
    public String field(String... aliases) {
        for (var alias : aliases) {
            if (contains(alias)) {
                return getString(alias).trim();
            }
        }
        throw new IllegalArgumentException("Missing source column: " + String.join(" / ", aliases));
    }

    /**
     * Converts the first mapped field using a caller-defined missing-value
     * rule.
     *
     * @param <T> result type
     * @param missing missing-value predicate
     * @param converter typed conversion
     * @param aliases accepted header names
     * @return converted field or null for a missing value
     */
    public <T> T nullable(Predicate<? super String> missing,
            Function<? super String, ? extends T> converter, String... aliases) {
        var value = field(aliases);
        return missing.test(value) ? null : converter.apply(value);
    }
}
