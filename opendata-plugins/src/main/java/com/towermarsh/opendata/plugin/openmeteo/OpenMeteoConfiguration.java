/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo;

import static com.towermarsh.opendata.foundation.DurationConstants.ONE_MINUTE;
import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.validation.PluginPropertyValues;
import com.towermarsh.opendata.foundation.SqlNames;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Typed Open-Meteo API and persistence configuration.
 *
 * @param endpoint Open-Meteo archive endpoint
 * @param locationKey stable location key
 * @param locationName location display name
 * @param latitude exact configured latitude in decimal degrees
 * @param longitude exact configured longitude in decimal degrees
 * @param timezone location timezone, for example {@code Europe/London}
 * @param connectTimeout HTTP connection timeout
 * @param requestTimeout HTTP request timeout
 * @param startDate optional query start date
 * @param endDate optional query end date
 * @param defaultStartDaysAgo retained legacy relative-range setting
 * @param includeCurrentDate whether queries may include the current date
 * @param targetSchema target database schema
 * @param locationTable location table name
 * @param dailyTable daily observation table name
 * @param databaseBatchSize staging insert batch size
 * @param databaseLockTimeout SQL Server application-lock timeout
 * @param retryPolicy HTTP retry settings
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 2.0.0
 */
public record OpenMeteoConfiguration(
        URI endpoint,
        String locationKey,
        String locationName,
        BigDecimal latitude,
        BigDecimal longitude,
        ZoneId timezone,
        Duration connectTimeout,
        Duration requestTimeout,
        Optional<LocalDate> startDate,
        Optional<LocalDate> endDate,
        int defaultStartDaysAgo,
        boolean includeCurrentDate,
        String targetSchema,
        String locationTable,
        String dailyTable,
        int databaseBatchSize,
        Duration databaseLockTimeout,
        HttpRetryPolicy retryPolicy) {

    /**
     * Name of the Open-Meteo archive endpoint in the plugin definition.
     *
     * @since 2.0.0
     */
    public static final String ENDPOINT_NAME = "archive";

    /**
     * Validates and normalises record components.
     *
     * @since 2.0.0
     */
    public OpenMeteoConfiguration {
        Objects.requireNonNull(retryPolicy, "retryPolicy");
        Objects.requireNonNull(endpoint, "endpoint");
        locationKey = DataValues.requireText(locationKey, "location-key", 100);
        locationName = DataValues.requireText(locationName, "location-name", 200);
        latitude = OpenMeteoNumbers.latitude(latitude);
        longitude = OpenMeteoNumbers.longitude(longitude);

        timezone = Objects.requireNonNull(timezone, "timezone");
        DataValues.requireText(timezone.getId(), "timezone", 100);
        connectTimeout = DataValues.requirePositive(
                connectTimeout,
                HttpTimeoutProperty.CONNECT_TIMEOUT.key());
        requestTimeout = DataValues.requirePositive(
                requestTimeout,
                HttpTimeoutProperty.REQUEST_TIMEOUT.key());

        startDate = startDate == null ? Optional.empty() : startDate;
        endDate = endDate == null ? Optional.empty() : endDate;
        defaultStartDaysAgo = DataValues.requireNonNegative(
                defaultStartDaysAgo,
                "default-start-days-ago");

        targetSchema = SqlNames.requireSafe(
                targetSchema,
                "database.target-schema");
        locationTable = SqlNames.requireSafe(
                locationTable,
                "database.location-table");
        dailyTable = SqlNames.requireSafe(
                dailyTable,
                "database.daily-table");
        databaseBatchSize = DataValues.requireRange(
                databaseBatchSize,
                1,
                10_000,
                "database.batch-size");
        databaseLockTimeout = DataValues.requirePositive(
                databaseLockTimeout,
                "database.lock-timeout-seconds");

        if (databaseLockTimeout.compareTo(
                Duration.ofMillis(Integer.MAX_VALUE)) > 0) {
            throw new IllegalArgumentException(
                    "database lock timeout exceeds the SQL Server integer limit");
        }
        if (startDate.isPresent() && endDate.isPresent()) {
            DataValues.requireDateOrder(
                    startDate.get(),
                    endDate.get(),
                    "Open-Meteo query range");
        }
    }

    /**
     * Creates configuration using the default retry policy.
     *
     * @param endpoint archive endpoint
     * @param locationKey location key
     * @param locationName display name
     * @param latitude latitude
     * @param longitude longitude
     * @param timezone location time zone
     * @param connectTimeout connection timeout
     * @param requestTimeout request timeout
     * @param startDate optional start date
     * @param endDate optional end date
     * @param defaultStartDaysAgo legacy relative range
     * @param includeCurrentDate current date flag
     * @param targetSchema SQL schema
     * @param locationTable location table
     * @param dailyTable daily table
     * @param databaseBatchSize JDBC batch size
     * @param databaseLockTimeout database lock timeout
     */
    public OpenMeteoConfiguration(URI endpoint, String locationKey, String locationName,
            BigDecimal latitude, BigDecimal longitude, ZoneId timezone, Duration connectTimeout,
            Duration requestTimeout, Optional<LocalDate> startDate, Optional<LocalDate> endDate,
            int defaultStartDaysAgo, boolean includeCurrentDate, String targetSchema,
            String locationTable, String dailyTable, int databaseBatchSize, Duration databaseLockTimeout) {
        this(endpoint, locationKey, locationName, latitude, longitude, timezone, connectTimeout,
                requestTimeout, startDate, endDate, defaultStartDaysAgo, includeCurrentDate,
                targetSchema, locationTable, dailyTable, databaseBatchSize, databaseLockTimeout,
                HttpRetryPolicy.defaults());
    }

    /**
     * Builds typed Open-Meteo configuration from a resolved plugin definition.
     *
     * @param definition resolved plugin definition
     * @return typed Open-Meteo configuration
     * @since 2.0.0
     */
    public static OpenMeteoConfiguration from(PluginDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (!"openmeteo".equalsIgnoreCase(definition.id())) {
            throw new IllegalArgumentException(
                    "Expected plugin id 'openmeteo' but received '"
                    + definition.id() + "'");
        }

        var properties = new PluginPropertyValues(definition);
        var locationName = properties.requiredText("location-name");

        return new OpenMeteoConfiguration(
                definition.requireEndpoint(ENDPOINT_NAME).uri(),
                properties.text("location-key", slug(locationName)),
                locationName,
                properties.parseRequired("latitude", BigDecimal::new, "a decimal number"),
                properties.parseRequired("longitude", BigDecimal::new, "a decimal number"),
                properties.parseRequired(
                        "timezone",
                        ZoneId::of,
                        "an IANA timezone id"),
                properties.httpTimeout(HttpTimeoutProperty.CONNECT_TIMEOUT),
                properties.httpTimeout(HttpTimeoutProperty.REQUEST_TIMEOUT, ONE_MINUTE),
                properties.optionalDate("start-date"),
                properties.optionalDate("end-date"),
                properties.integer("default-start-days-ago", 365),
                properties.booleanValue("include-current-date", false),
                properties.text("database.target-schema", "openmeteo"),
                properties.text("database.location-table", "Location"),
                properties.text("database.daily-table", "DailyWeather"),
                properties.integer("database.batch-size", 500),
                Duration.ofSeconds(properties.integer(
                        "database.lock-timeout-seconds",
                        30)),
                properties.httpRetryPolicy());
    }

    /**
     * Resolves the inclusive query date range.
     *
     * <p>
     * The default start date is {@code 2000-01-01}. The default end date is the
     * supplied current date minus one day.
     *
     * @param today current date in the configured location timezone
     * @return inclusive query date range
     * @since 2.0.0
     */
    public DateRange resolveDateRange(LocalDate today) {
        Objects.requireNonNull(today, "today");
        var effectiveStart = startDate.orElse(LocalDate.of(2000, 1, 1));
        var effectiveEnd = endDate.orElse(today.minusDays(1));
        return new DateRange(effectiveStart, effectiveEnd);
    }

    /**
     * Slug.
     *
     * @param value value of value
     * @return result of slug
     */
    private static String slug(String value) {
        var result = DataValues.requireText(value, "location-name")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return result.isBlank() ? "location" : result;
    }

    /**
     * Inclusive Open-Meteo query date range.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     *
     * @since 2.0.0
     */
    public record DateRange(LocalDate startDate, LocalDate endDate) {

        /**
         * Validates the inclusive date order.
         *
         * @since 2.0.0
         */
        public DateRange {
            DataValues.requireDateOrder(
                    startDate,
                    endDate,
                    "Open-Meteo query range");
        }
    }
}
