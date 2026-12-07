/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.csv;

import java.util.function.Function;
import java.util.function.Predicate;
import org.apache.commons.csv.CSVRecord;

/**
 * Reusable alias-based CSV field extraction and typed nullable conversion.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class CsvFields {

    private CsvFields() {
    }

    /**
     * Returns the trimmed value of the first mapped header.
     *
     * @param record source record
     * @param aliases accepted header names in priority order
     * @return trimmed field text
     */
    public static String field(CSVRecord record, String... aliases) {
        for (var alias : aliases) {
            if (record.isMapped(alias)) {
                return record.get(alias).trim();
            }
        }
        throw new IllegalArgumentException("Missing source column: " + String.join(" / ", aliases));
    }

    /**
     * Converts a field unless its trimmed text matches the caller's missing-value rule.
     *
     * @param <T> result type
     * @param record source record
     * @param missing missing-value predicate
     * @param converter typed conversion
     * @param aliases accepted header names
     * @return converted field or null for a missing value
     */
    public static <T> T nullable(CSVRecord record, Predicate<? super String> missing,
            Function<? super String, ? extends T> converter, String... aliases) {
        var value = field(record, aliases);
        return missing.test(value) ? null : converter.apply(value);
    }
}
