/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import com.towermarsh.opendata.foundation.UnicodeText;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoNumbers;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * One daily historical weather observation returned by Open-Meteo.
 *
 * @param observationDate observation date
 * @param locationName configured display name for the location
 * @param latitude configured latitude
 * @param longitude configured longitude
 * @param minimumTemperatureC minimum two-metre temperature in degrees Celsius
 * @param maximumTemperatureC maximum two-metre temperature in degrees Celsius
 * @param meanTemperatureC mean two-metre temperature in degrees Celsius
 * @param sunrise local sunrise time
 * @param sunset local sunset time
 * @param daylightMinutes daylight duration rounded to minutes
 * @param weatherCode WMO weather interpretation code
 * @param weatherDescription human-readable weather description
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record DailyWeatherRecord(
        LocalDate observationDate,
        String locationName,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal minimumTemperatureC,
        BigDecimal maximumTemperatureC,
        BigDecimal meanTemperatureC,
        LocalTime sunrise,
        LocalTime sunset,
        int daylightMinutes,
        int weatherCode,
        String weatherDescription) {

    /**
     * Validates and normalises exact decimals and the SQL domain bounds.
     */
    public DailyWeatherRecord {
        Objects.requireNonNull(observationDate, "observationDate");
        UnicodeText.requireUtf16Capacity(locationName, 200, "locationName");
        Objects.requireNonNull(sunrise, "sunrise");
        Objects.requireNonNull(sunset, "sunset");
        UnicodeText.requireUtf16Capacity(weatherDescription, 200, "weatherDescription");

        if (locationName.isBlank()) {
            throw new IllegalArgumentException("locationName must not be blank");
        }
        latitude = OpenMeteoNumbers.latitude(latitude);
        longitude = OpenMeteoNumbers.longitude(longitude);
        minimumTemperatureC = OpenMeteoNumbers.temperature(minimumTemperatureC, "minimumTemperatureC");
        maximumTemperatureC = OpenMeteoNumbers.temperature(maximumTemperatureC, "maximumTemperatureC");
        meanTemperatureC = OpenMeteoNumbers.temperature(meanTemperatureC, "meanTemperatureC");
        if (minimumTemperatureC.compareTo(maximumTemperatureC) > 0) {
            throw new IllegalArgumentException("minimumTemperatureC must not exceed maximumTemperatureC");
        }
        DataValues.requireRange(daylightMinutes, 0, OpenMeteoNumbers.MAX_DAYLIGHT_MINUTES, "daylightMinutes");
        DataValues.requireRange(weatherCode, 0, OpenMeteoNumbers.MAX_WEATHER_CODE, "weatherCode");
    }
}
