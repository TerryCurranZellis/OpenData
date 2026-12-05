/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import com.towermarsh.opendata.plugin.openmeteo.initialise.OpenMeteoConfiguration;
import com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord;
import com.towermarsh.opendata.plugin.openmeteo.transform.model.WmoWeatherCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import com.towermarsh.opendata.foundation.ValidationRules;

/** Converts a validated Open-Meteo API response into domain records.  *
* @author Terry Curran
* @version 4.4.0
*/
public class OpenMeteoTransformer {

    /**
     * Converts parallel daily weather arrays to immutable observations in source order.
     *
     * @param response validated response from the historical weather API
     * @param configuration location and geographic coordinates
     * @return daily weather observations
     * @throws IllegalArgumentException if required values or dates are invalid
     */
    public List<DailyWeatherRecord> transform(
            final OpenMeteoResponse response,
            final OpenMeteoConfiguration configuration) throws IllegalArgumentException {
        Objects.requireNonNull(response, "response");
        Objects.requireNonNull(configuration, "configuration");
        var daily = ValidationRules.requireValue(response.daily(), "response.daily");
        var dates = ValidationRules.requireValue(daily.time(), "daily.time");
        var weatherCodes = ValidationRules.requireValue(daily.weatherCodes(), "daily.weatherCodes");
        var daylightDurations = ValidationRules.requireValue(
                daily.daylightDurationSeconds(),
                "daily.daylightDurationSeconds");
        var minimumTemperatures = ValidationRules.requireValue(
                daily.minimumTemperatures(),
                "daily.minimumTemperatures");
        var maximumTemperatures = ValidationRules.requireValue(
                daily.maximumTemperatures(),
                "daily.maximumTemperatures");
        var meanTemperatures = ValidationRules.requireValue(
                daily.meanTemperatures(),
                "daily.meanTemperatures");
        var sunriseTimes = ValidationRules.requireValue(daily.sunrise(), "daily.sunrise");
        var sunsetTimes = ValidationRules.requireValue(daily.sunset(), "daily.sunset");
        try {
            return IntStream.range(0, dates.size()).mapToObj(index -> {
                int weatherCode = ValidationRules.requireValue(
                        weatherCodes.get(index),
                        "daily.weatherCodes[%d]".formatted(index));
                var daylightMinutes =
                        Math.round(ValidationRules.requireValue(
                                daylightDurations.get(index),
                                "daily.daylightDurationSeconds[%d]".formatted(index)) / 60.0);
                return new DailyWeatherRecord(
                        LocalDate.parse(
                                ValidationRules.requireValue(dates.get(index), "daily.time[%d]".formatted(index)),
                                DateTimeFormatter.ISO_LOCAL_DATE),
                        configuration.locationName(),
                        configuration.latitude(),
                        configuration.longitude(),
                        ValidationRules.requireValue(
                                minimumTemperatures.get(index),
                                "daily.minimumTemperatures[%d]".formatted(index)),
                        ValidationRules.requireValue(
                                maximumTemperatures.get(index),
                                "daily.maximumTemperatures[%d]".formatted(index)),
                        ValidationRules.requireValue(
                                meanTemperatures.get(index),
                                "daily.meanTemperatures[%d]".formatted(index)),
                        LocalDateTime.parse(
                                ValidationRules.requireValue(
                                        sunriseTimes.get(index),
                                        "daily.sunrise[%d]".formatted(index)),
                                DateTimeFormatter.ISO_LOCAL_DATE_TIME).toLocalTime(),
                        LocalDateTime.parse(
                                ValidationRules.requireValue(
                                        sunsetTimes.get(index),
                                        "daily.sunset[%d]".formatted(index)),
                                DateTimeFormatter.ISO_LOCAL_DATE_TIME).toLocalTime(),
                        daylightMinutes,
                        weatherCode,
                        WmoWeatherCode.description(weatherCode));
            }).toList();
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Open-Meteo daily data could not be transformed",
                    exception);
        }
    }

    /**
     * Validates value.
     *
     * @param <T> value type
     * @param value candidate field value
     * @param description input description
     * @return validated value
     * @deprecated Since 4.3.0, use {@link ValidationRules#requireValue(Object, String)}.
     */
    @Deprecated(since = "4.3.0", forRemoval = true)
    private static <T> T requireValue(final T value, final String description) {
        return ValidationRules.requireValue(value, description);
    }
}
