/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.domain.weather;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * WMO weather interpretation codes for the simplified weather-code subset used
 * by OpenData.
 *
 * <p>
 * Each recognised interpretation code has a typed constant. Unrecognised
 * numeric values resolve to {@link #UNKNOWN}; the original code stays on the
 * record.</p>
 *
 * @author Terry Curran
 * @since 4.2.0
 * @version 4.6.0
 */
public enum WmoWeatherCode {
    /** WMO code 0: clear sky. */
    CLEAR_SKY(0, "Clear sky"),
    /** WMO code 1: mainly clear. */
    MAINLY_CLEAR(1, "Mainly clear"),
    /** WMO code 2: partly cloudy. */
    PARTLY_CLOUDY(2, "Partly cloudy"),
    /** WMO code 3: overcast. */
    OVERCAST(3, "Overcast"),
    /** WMO code 45: fog. */
    FOG(45, "Fog"),
    /** WMO code 48: depositing rime fog. */
    DEPOSITING_RIME_FOG(48, "Depositing rime fog"),
    /** WMO code 51: light drizzle. */
    LIGHT_DRIZZLE(51, "Light drizzle"),
    /** WMO code 53: moderate drizzle. */
    MODERATE_DRIZZLE(53, "Moderate drizzle"),
    /** WMO code 55: dense drizzle. */
    DENSE_DRIZZLE(55, "Dense drizzle"),
    /** WMO code 56: light freezing drizzle. */
    LIGHT_FREEZING_DRIZZLE(56, "Light freezing drizzle"),
    /** WMO code 57: dense freezing drizzle. */
    DENSE_FREEZING_DRIZZLE(57, "Dense freezing drizzle"),
    /** WMO code 61: slight rain. */
    SLIGHT_RAIN(61, "Slight rain"),
    /** WMO code 63: moderate rain. */
    MODERATE_RAIN(63, "Moderate rain"),
    /** WMO code 65: heavy rain. */
    HEAVY_RAIN(65, "Heavy rain"),
    /** WMO code 66: light freezing rain. */
    LIGHT_FREEZING_RAIN(66, "Light freezing rain"),
    /** WMO code 67: heavy freezing rain. */
    HEAVY_FREEZING_RAIN(67, "Heavy freezing rain"),
    /** WMO code 71: slight snowfall. */
    SLIGHT_SNOWFALL(71, "Slight snowfall"),
    /** WMO code 73: moderate snowfall. */
    MODERATE_SNOWFALL(73, "Moderate snowfall"),
    /** WMO code 75: heavy snowfall. */
    HEAVY_SNOWFALL(75, "Heavy snowfall"),
    /** WMO code 77: snow grains. */
    SNOW_GRAINS(77, "Snow grains"),
    /** WMO code 80: slight rain showers. */
    SLIGHT_RAIN_SHOWERS(80, "Slight rain showers"),
    /** WMO code 81: moderate rain showers. */
    MODERATE_RAIN_SHOWERS(81, "Moderate rain showers"),
    /** WMO code 82: violent rain showers. */
    VIOLENT_RAIN_SHOWERS(82, "Violent rain showers"),
    /** WMO code 85: slight snow showers. */
    SLIGHT_SNOW_SHOWERS(85, "Slight snow showers"),
    /** WMO code 86: heavy snow showers. */
    HEAVY_SNOW_SHOWERS(86, "Heavy snow showers"),
    /** WMO code 95: thunderstorm. */
    THUNDERSTORM(95, "Thunderstorm"),
    /** WMO code 96: thunderstorm with slight hail. */
    THUNDERSTORM_SLIGHT_HAIL(96, "Thunderstorm with slight hail"),
    /** WMO code 99: thunderstorm with heavy hail. */
    THUNDERSTORM_HEAVY_HAIL(99, "Thunderstorm with heavy hail"),
    /** Fallback classification for unrecognised source codes; the original code is retained separately. */
    UNKNOWN(-1, "Unknown");

    /** Immutable lookup of recognised numeric codes, excluding UNKNOWN. */
    private static final Map<Integer, WmoWeatherCode> BY_CODE = Arrays.stream(values())
            .filter(value -> value != UNKNOWN)
            .collect(Collectors.toUnmodifiableMap(WmoWeatherCode::code, Function.identity()));

    /** Numeric WMO interpretation code or the fallback sentinel. */
    private final int code;
    /** Human-readable description of the weather classification. */
    private final String description;

    /**
     * Creates a wmo weather code instance.
     *
     * @param code code
     * @param description description
     */
    WmoWeatherCode(int code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * Returns the numeric interpretation code.
     *
     * @return WMO code, or -1 for {@link #UNKNOWN}
     */
    public int code() {
        return code;
    }

    /**
     * Returns a concise weather description.
     *
     * @return weather description
     */
    public String description() {
        return description;
    }

    /**
     * Resolves a numeric provider code to a typed value.
     *
     * @param code provider WMO code
     * @return matching constant or {@link #UNKNOWN}
     */
    public static WmoWeatherCode fromCode(int code) {
        return BY_CODE.getOrDefault(code, UNKNOWN);
    }

    /**
     * Returns the description for a numeric weather code.
     *
     * @param code WMO code
     * @return description, or "Unknown" for unrecognised codes
     */
    public static String description(int code) {
        return fromCode(code).description();
    }
}
