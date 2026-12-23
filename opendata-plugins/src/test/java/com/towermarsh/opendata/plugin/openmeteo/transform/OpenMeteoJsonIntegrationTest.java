/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.towermarsh.opendata.parser.JsonDataParser;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Verifies real Core JSON parsing with the Open-Meteo provider without network access.
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class OpenMeteoJsonIntegrationTest {

    /** Framework JSON parser used to exercise weather response mapping. */
    private final JsonParserService parser = new JsonDataParser();

    /** Verifies Open-Meteo parallel arrays are converted to daily records. */
    @Test
    void mapsWeatherResponse() {
        var transform = new OpenMeteoTransform(configuration());
        var records = transform.transform(parser, response());
        assertEquals(1, records.size());
        assertEquals(LocalDate.of(2026, 1, 1), records.get(0).observationDate());
        assertEquals(new BigDecimal("1.23"), records.get(0).minimumTemperatureC());
        assertEquals(new BigDecimal("51.500000"), records.get(0).latitude());
        assertEquals(480, records.get(0).daylightMinutes());
        assertEquals(1, records.get(0).weatherCode());
    }

    /** Checks invalid numeric values through the real JSON parser and transformer. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidNumericJson() {
        var transform = new OpenMeteoTransform(configuration());
        for (var code : java.util.List.of("1.5", "-1", "1000", "null")) {
            var json = response().replace("\"weather_code\":[1]", "\"weather_code\":[" + code + "]");
            assertThrows(IllegalArgumentException.class, () -> transform.transform(parser, json));
        }
        for (var seconds : java.util.List.of("-0.01", "86400.1", "null", "NaN")) {
            assertThrows(IllegalArgumentException.class,
                    () -> transform.transform(parser, response().replace("28800.0", seconds)));
        }
        assertThrows(IllegalArgumentException.class,
                () -> transform.transform(parser, response().replace("1.23", "1.234")));
    }

    /** Returns a test configuration.
     * @return valid configuration
     */
    private static OpenMeteoConfiguration configuration() {
        return new OpenMeteoConfiguration(
                URI.create("https://archive-api.open-meteo.com/v1/archive"),
                "home", "Home", new BigDecimal("51.5"), new BigDecimal("-0.1"), ZoneId.of("Europe/London"),
                Duration.ofSeconds(10), Duration.ofSeconds(30),
                Optional.empty(), Optional.empty(), 365, false,
                "openmeteo", "Location", "DailyWeather", 500, Duration.ofSeconds(30));
    }

    /** Returns an exact-decimal daily JSON fixture.
     * @return fixture JSON
     */
    private static String response() {
        return """
                {"latitude":51.5,"longitude":-0.1,"timezone":"Europe/London",
                 "unknown":true,"daily":{"time":["2026-01-01"],
                 "temperature_2m_max":[5.0],"temperature_2m_min":[1.23],"temperature_2m_mean":[3.0],
                 "sunrise":["2026-01-01T08:00"],"sunset":["2026-01-01T16:00"],
                 "daylight_duration":[28800.0],"weather_code":[1]}}
                """;
    }

}
