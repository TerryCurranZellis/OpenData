/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.towermarsh.opendata.parser.JsonDataParser;
import com.towermarsh.opendata.download.JdkHttpTransport;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.plugin.electric.NesoCkanClient;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoTransform;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Verifies real Core JSON parsing with both provider families without network access.
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
class ProviderJsonIntegrationTest {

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

    /** Verifies CKAN filtering and secure URL resolution are preserved. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void mapsCkanCatalogue() throws IOException {
        var settings = new NesoSettings(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                "https://example.org/api/3/action/package_show", "dataset",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
        var client = new NesoCkanClient(settings, parser, new JdkHttpTransport());
        var resources = client.parseManifest("""
                {"success":true,"result":{"resources":[
                 {"name":"Historic 2025","format":"CSV","url":"http://example.org/data.csv"},
                 {"name":"Other","format":"CSV","url":"/other.csv"},
                 {"name":"Historic JSON","format":"JSON","url":"/other.json"},
                 {"name":"Historic DataStore","format":"CSV","url_type":"datastore",
                  "id":"12345678-1234-1234-1234-123456789abc"}]}}
                """, name -> name.startsWith("Historic"));
        assertEquals(2, resources.size());
        assertEquals("https://example.org/data.csv", resources.get(0).url());
        assertEquals("https://example.org/datastore/dump/12345678-1234-1234-1234-123456789abc", resources.get(1).url());
        assertThrows(IOException.class, () -> client.parseManifest("{\"success\":false}", name -> true));
    }
}
