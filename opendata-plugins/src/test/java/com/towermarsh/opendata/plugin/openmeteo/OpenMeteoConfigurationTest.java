/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginEndpointDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tests the Open-Meteo migration to shared typed validation.
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 2.0.0
 */
class OpenMeteoConfigurationTest {

    /**
     * Verifies that the implementation uses shared typed property parsing.
     */
    @Test
    void usesSharedTypedPropertyParsing() {
        PluginDefinition definition = definition();
        property(definition, "location-name", " Home Station ");
        property(definition, "latitude", "51.674304");
        property(definition, "longitude", "-0.785602");
        property(definition, "timezone", "Europe/London");
        property(definition, "connect-timeout-seconds", "45");
        property(definition, "request-timeout-seconds", "90");
        property(definition, "start-date", "2026-01-01");
        property(definition, "end-date", "2026-07-31");
        property(definition, "default-start-days-ago", "10");
        property(definition, "include-current-date", "yes");
        property(definition, "database.target-schema", "weather");
        property(definition, "database.location-table", "WeatherLocation");
        property(definition, "database.daily-table", "WeatherDaily");
        property(definition, "database.batch-size", "250");
        property(definition, "database.lock-timeout-seconds", "20");

        OpenMeteoConfiguration configuration
                = OpenMeteoConfiguration.from(definition);

        assertEquals("home-station", configuration.locationKey());
        assertEquals("Home Station", configuration.locationName());
        assertEquals(new BigDecimal("51.674304"), configuration.latitude());
        assertEquals(new BigDecimal("-0.785602"), configuration.longitude());
        assertEquals(ZoneId.of("Europe/London"), configuration.timezone());
        assertEquals(Duration.ofSeconds(45), configuration.connectTimeout());
        assertEquals(Duration.ofSeconds(90), configuration.requestTimeout());
        assertEquals(
                Optional.of(LocalDate.of(2026, 1, 1)),
                configuration.startDate());
        assertEquals(
                Optional.of(LocalDate.of(2026, 7, 31)),
                configuration.endDate());
        assertEquals(10, configuration.defaultStartDaysAgo());
        assertTrue(configuration.includeCurrentDate());
        assertEquals("weather", configuration.targetSchema());
        assertEquals("WeatherLocation", configuration.locationTable());
        assertEquals("WeatherDaily", configuration.dailyTable());
        assertEquals(250, configuration.databaseBatchSize());
        assertEquals(Duration.ofSeconds(20), configuration.databaseLockTimeout());
    }

    /**
     * Verifies that the implementation preserves existing defaults.
     */
    @Test
    void preservesExistingDefaults() {
        PluginDefinition definition = definition();
        property(definition, "location-name", "Home");
        property(definition, "latitude", "51.674304");
        property(definition, "longitude", "-0.785602");
        property(definition, "timezone", "Europe/London");

        OpenMeteoConfiguration configuration
                = OpenMeteoConfiguration.from(definition);

        assertEquals("home", configuration.locationKey());
        assertEquals(Duration.ofSeconds(30), configuration.connectTimeout());
        assertEquals(Duration.ofSeconds(60), configuration.requestTimeout());
        assertEquals(Optional.empty(), configuration.startDate());
        assertEquals(Optional.empty(), configuration.endDate());
        assertEquals(365, configuration.defaultStartDaysAgo());
        assertFalse(configuration.includeCurrentDate());
        assertEquals("openmeteo", configuration.targetSchema());
        assertEquals("Location", configuration.locationTable());
        assertEquals("DailyWeather", configuration.dailyTable());
        assertEquals(500, configuration.databaseBatchSize());
        assertEquals(Duration.ofSeconds(30), configuration.databaseLockTimeout());
    }

    /**
     * Verifies that the implementation resolves default date range.
     */
    @Test
    void resolvesDefaultDateRange() {
        OpenMeteoConfiguration configuration = configuration(
                "openmeteo",
                "home",
                Optional.empty(),
                Optional.empty());

        OpenMeteoConfiguration.DateRange range
                = configuration.resolveDateRange(LocalDate.of(2026, 8, 4));

        assertEquals(LocalDate.of(2000, 1, 1), range.startDate());
        assertEquals(LocalDate.of(2026, 8, 3), range.endDate());
    }

    /**
     * Verifies that the implementation rejects invalid typed property without exposing its value.
     */
    @Test
    void rejectsInvalidTypedPropertyWithoutExposingItsValue() {
        PluginDefinition definition = definition();
        property(definition, "location-name", "Home");
        property(definition, "latitude", "not-a-coordinate");
        property(definition, "longitude", "-0.785602");
        property(definition, "timezone", "Europe/London");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> OpenMeteoConfiguration.from(definition));

        assertEquals(
                "Plugin 'openmeteo' property 'latitude' must be a decimal number.",
                exception.getMessage());
    }

    /**
     * Verifies that the implementation rejects unsafe sql identifier through shared validation.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnsafeSqlIdentifierThroughSharedValidation() {
        assertThrows(
                IllegalArgumentException.class,
                () -> configuration(
                        "openmeteo;drop schema core",
                        "home",
                        Optional.empty(),
                        Optional.empty()));
    }

    /**
     * Configuration.
     *
     * @param schema schema
     * @param locationKey location key
     * @param startDate start date
     * @param endDate end date
     * @return result of configuration
     */
    private static OpenMeteoConfiguration configuration(
            String schema,
            String locationKey,
            Optional<LocalDate> startDate,
            Optional<LocalDate> endDate) {
        return new OpenMeteoConfiguration(
                URI.create("https://archive-api.open-meteo.com/v1/archive"),
                locationKey,
                "Home",
                new BigDecimal("51.674304"),
                new BigDecimal("-0.785602"),
                ZoneId.of("Europe/London"),
                Duration.ofSeconds(30),
                Duration.ofSeconds(60),
                startDate,
                endDate,
                365,
                false,
                schema,
                "Location",
                "DailyWeather",
                500,
                Duration.ofSeconds(30));
    }

    /**
     * Returns the definition.
     *
     * @return result of definition
     */
    private static PluginDefinition definition() {
        PluginDefinition definition = mock(PluginDefinition.class);
        PluginEndpointDefinition endpoint = mock(PluginEndpointDefinition.class);
        when(definition.id()).thenReturn("openmeteo");
        when(definition.requireEndpoint(OpenMeteoConfiguration.ENDPOINT_NAME))
                .thenReturn(endpoint);
        when(endpoint.uri()).thenReturn(
                URI.create("https://archive-api.open-meteo.com/v1/archive"));
        when(definition.findProperty(anyString())).thenReturn(Optional.empty());
        return definition;
    }

    /**
     * Property.
     *
     * @param definition definition
     * @param name name
     * @param value value
     */
    private static void property(
            PluginDefinition definition,
            String name,
            String value) {
        when(definition.findProperty(name)).thenReturn(Optional.of(
                new PluginPropertyDefinition(
                        name,
                        value,
                        PluginPropertyType.STRING,
                        false,
                        "test property")));
    }
}
