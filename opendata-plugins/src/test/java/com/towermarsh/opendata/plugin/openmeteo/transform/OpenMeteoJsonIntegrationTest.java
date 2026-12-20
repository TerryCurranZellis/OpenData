/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.towermarsh.opendata.parser.JsonDataParser;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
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
 * @version 4.5.1
 */
class OpenMeteoJsonIntegrationTest {

    private final JsonParserService parser = new JsonDataParser();

    /** Verifies Open-Meteo parallel arrays are converted to daily records. */
    @Test
    void mapsWeatherResponse() {
        var configuration = new OpenMeteoConfiguration(
                URI.create("https://archive-api.open-meteo.com/v1/archive"),
                "home", "Home", 51.5, -0.1, ZoneId.of("Europe/London"),
                Duration.ofSeconds(10), Duration.ofSeconds(30),
                Optional.empty(), Optional.empty(), 365, false,
                "openmeteo", "Location", "DailyWeather", 500, Duration.ofSeconds(30));
        var transform = new OpenMeteoTransform(configuration);
        var records = transform.transform(parser, """
                {"latitude":51.5,"longitude":-0.1,"timezone":"Europe/London",
                 "unknown":true,"daily":{"time":["2026-01-01"],
                 "temperature_2m_max":[5.0],"temperature_2m_min":[1.0],"temperature_2m_mean":[3.0],
                 "sunrise":["2026-01-01T08:00"],"sunset":["2026-01-01T16:00"],
                 "daylight_duration":[28800.0],"weather_code":[1]}}
                """);
        assertEquals(1, records.size());
        assertEquals(LocalDate.of(2026, 1, 1), records.get(0).observationDate());
    }

}
