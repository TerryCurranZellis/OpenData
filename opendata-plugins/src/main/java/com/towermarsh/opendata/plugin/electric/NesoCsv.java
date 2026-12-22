/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;
import com.towermarsh.opendata.parsing.DataRow;

/**
 * Parsing helpers for NESO CSV files, which use several header and date styles.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class NesoCsv {

    /** Valid comma-grouped decimal token with an optional exponent. */
    private static final Pattern GROUPED_DECIMAL = Pattern.compile(
            "[+-]?[0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]*)?(?:[eE][+-]?[0-9]+)?");

    /**
     * Creates a neso csv instance.
     */
    private NesoCsv() {
    }

    /**
     * Reads an exact nullable decimal directly from source text.
     * Blank and case-insensitive NULL tokens are absent; malformed values,
     * invalid grouping and non-finite tokens are rejected.
     *
     * @param r CSV record
     * @param aliases accepted header names in priority order
     * @return original exact decimal, or {@code null} for a missing token
     * @throws IllegalArgumentException if a required field or numeric token is invalid
     */
    public static BigDecimal number(DataRow r, String... aliases) {
        return r.nullable(value -> value.isBlank() || value.equalsIgnoreCase("null"),
                value -> parseDecimal(value, r.rowNumber(), aliases), aliases);
    }

    /**
     * Parses a decimal with optional valid comma grouping without binary conversion.
     *
     * @param value trimmed non-blank source token
     * @param rowNumber logical source row
     * @param aliases accepted source column names
     * @return exact decimal
     * @throws IllegalArgumentException if the token is malformed
     */
    private static BigDecimal parseDecimal(String value, long rowNumber, String... aliases) {
        try {
            if (value.indexOf(',') >= 0 && !GROUPED_DECIMAL.matcher(value).matches()) {
                throw new NumberFormatException("Invalid digit grouping");
            }
            return new BigDecimal(value.replace(",", ""));
        }
        catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid decimal at record " + rowNumber
                    + ", column " + String.join(" / ", aliases), exception);
        }
    }

    /**
     * Tests whether a resource name mentions any year in the range.
     *
     * @param resourceName resource name
     * @param start first date
     * @param end last date
     * @return true when a year matches
     */
    public static boolean includesYear(String resourceName, LocalDate start, LocalDate end) {
        for (var year = start.getYear(); year <= end.getYear(); year++) {
            if (resourceName.matches("(?s).*\\b" + year + "\\b.*")) {
                return true;
            }
        }
        return false;
    }
}
