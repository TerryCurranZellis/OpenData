/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.neso;

import java.time.LocalDate;
import org.apache.commons.csv.CSVRecord;

/**
 * Parsing helpers for NESO CSV files, which use several header and date styles.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public final class NesoCsv {

    /**
     * Creates a neso csv instance.
     */
    private NesoCsv() {
    }

    /**
     * Returns the first mapped column from the aliases.
     *
     * @param r CSV record
     * @param aliases accepted header names
     * @return trimmed value
     */
    public static String field( CSVRecord r, String... aliases) {
        for (var s : aliases) {
            if (r.isMapped(s)) {
                return r.get(s).trim();
            }
        }
        throw new IllegalArgumentException("Missing source column: " + String.join(" / ", aliases));
    }

    /**
     * Reads a nullable number.
     *
     * @param r CSV record
     * @param aliases accepted header names
     * @return number, or {@code null} when blank
     */
    public static Double number( CSVRecord r, String... aliases) {
        var value = field(r, aliases);
        return value.isBlank() || value.equalsIgnoreCase("null") ? null : Double.valueOf(value.replace(",", ""));
    }

    /**
     * Tests whether a resource name mentions any year in the range.
     *
     * @param resourceName resource name
     * @param start first date
     * @param end last date
     * @return true when a year matches
     */
    public static boolean includesYear( String resourceName, LocalDate start, LocalDate end) {
        for (var year = start.getYear(); year <= end.getYear(); year++) {
            if (resourceName.matches("(?s).*\\b" + year + "\\b.*")) {
                return true;
            }
        }
        return false;
    }
}
