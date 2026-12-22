/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo;

import com.towermarsh.opendata.foundation.DataValues;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Numeric contracts for Open-Meteo observations and SQL storage.
 * Coordinates and temperatures must fit exactly; only the established
 * daylight-seconds to whole-minutes conversion rounds.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class OpenMeteoNumbers {

    /** Maximum daylight duration in whole minutes, matching the database constraint. */
    public static final int MAX_DAYLIGHT_MINUTES = 1440;

    /** Maximum accepted weather code, matching the database constraint. */
    public static final int MAX_WEATHER_CODE = 999;

    /** Seconds per minute for the daylight conversion. */
    private static final BigDecimal SECONDS_PER_MINUTE = BigDecimal.valueOf(60);

    /** Maximum source daylight duration in seconds. */
    private static final BigDecimal MAX_DAYLIGHT_SECONDS
            = SECONDS_PER_MINUTE.multiply(BigDecimal.valueOf(MAX_DAYLIGHT_MINUTES));

    /** Prevents instantiation. */
    private OpenMeteoNumbers() {
        // Utility class.
    }

    /**
     * Validates latitude against geographic and DECIMAL(9,6) bounds.
     *
     * @param value latitude in decimal degrees
     * @return exact latitude at storage scale
     * @throws IllegalArgumentException if absent, out of range or inexact
     */
    public static BigDecimal latitude(BigDecimal value) {
        return coordinate(value, 90, "latitude");
    }

    /**
     * Validates longitude against geographic and DECIMAL(9,6) bounds.
     *
     * @param value longitude in decimal degrees
     * @return exact longitude at storage scale
     * @throws IllegalArgumentException if absent, out of range or inexact
     */
    public static BigDecimal longitude(BigDecimal value) {
        return coordinate(value, 180, "longitude");
    }

    /**
     * Validates an exact configured coordinate.
     *
     * @param value coordinate in decimal degrees
     * @param limit absolute geographic limit
     * @param name diagnostic field
     * @return exact coordinate at storage scale
     */
    private static BigDecimal coordinate(BigDecimal value, int limit, String name) {
        var exact = DataValues.requirePrecisionAndScale(value, 9, 6, name);
        if (exact.abs().compareTo(BigDecimal.valueOf(limit)) > 0) {
            throw new IllegalArgumentException(name + " must be between -" + limit + " and " + limit);
        }
        return exact;
    }

    /**
     * Validates Celsius temperature against the exact DECIMAL(6,2) column.
     *
     * @param value source temperature
     * @param name diagnostic field
     * @return exact temperature at storage scale
     * @throws IllegalArgumentException if absent or inexact
     */
    public static BigDecimal temperature(BigDecimal value, String name) {
        return DataValues.requirePrecisionAndScale(value, 6, 2, name);
    }

    /**
     * Converts source seconds to the nearest whole minute, with half-minute
     * ties rounded up, retaining the existing non-negative rounding policy.
     *
     * @param seconds daylight duration in seconds
     * @return minutes in the inclusive range 0 to 1440
     * @throws IllegalArgumentException if absent or outside 0 to 86400 seconds
     */
    public static int daylightMinutes(BigDecimal seconds) {
        DataValues.requireValue(seconds, "daylightDurationSeconds");
        if (seconds.signum() < 0 || seconds.compareTo(MAX_DAYLIGHT_SECONDS) > 0) {
            throw new IllegalArgumentException("daylightDurationSeconds must be between 0 and 86400");
        }
        return seconds.divide(SECONDS_PER_MINUTE, 0, RoundingMode.HALF_UP).intValueExact();
    }

    /**
     * Validates a raw weather code without allowing fractional truncation.
     * Unrecognised integral codes within the database range remain unchanged.
     *
     * @param value raw numeric weather code
     * @return integral code in the inclusive range 0 to 999
     * @throws IllegalArgumentException if absent, fractional or outside the range
     */
    public static int weatherCode(BigDecimal value) {
        var exact = DataValues.requirePrecisionAndScale(value, 3, 0, "weatherCode");
        return DataValues.requireRange(exact.intValueExact(), 0, MAX_WEATHER_CODE, "weatherCode");
    }
}
