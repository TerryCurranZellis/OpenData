/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.validation.PluginPropertyValues;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Typed configuration shared by the NESO electricity plugins.
 *
 * @param startDate inclusive first observation date
 * @param endDate inclusive last observation date
 * @param baseUrl CKAN datapackage_show URL
 * @param datasetId CKAN dataset slug
 * @param connectTimeout HTTP connect timeout
 * @param requestTimeout HTTP request timeout
 * @param retryPolicy HTTP retry settings
 *
 * @author Terry Curran
 * @version 4.5.1
 */
public record NesoSettings(
        LocalDate startDate,
        LocalDate endDate,
        String baseUrl,
        String datasetId,
        Duration connectTimeout,
        Duration requestTimeout,
        HttpRetryPolicy retryPolicy) {

    /**
     * Validates the settings.
     */
    public NesoSettings {
        Objects.requireNonNull(retryPolicy, "retryPolicy");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        Objects.requireNonNull(baseUrl, "baseUrl");
        Objects.requireNonNull(datasetId, "datasetId");
        connectTimeout = DataValues.requirePositive(connectTimeout, HttpTimeoutProperty.CONNECT_TIMEOUT.key());
        requestTimeout = DataValues.requirePositive(requestTimeout, HttpTimeoutProperty.REQUEST_TIMEOUT.key());
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("end-date precedes start-date");
        }
        if (!baseUrl.startsWith("https://")) {
            throw new IllegalArgumentException("api.base-url must be an HTTPS URL: " + baseUrl);
        }
    }

    /**
     * Creates settings using the default retry policy.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @param baseUrl CKAN endpoint
     * @param datasetId dataset slug
     * @param connectTimeout connection timeout
     * @param requestTimeout request timeout
     */
    public NesoSettings(LocalDate startDate, LocalDate endDate, String baseUrl,
            String datasetId, Duration connectTimeout, Duration requestTimeout) {
        this(startDate, endDate, baseUrl, datasetId, connectTimeout, requestTimeout, HttpRetryPolicy.defaults());
    }

    /**
     * Reads the settings from a plugin definition.
     *
     * @param definition plugin definition
     * @param defaultDatasetId dataset slug used when none is configured
     * @return typed settings
     */
    public static NesoSettings from(PluginDefinition definition, String defaultDatasetId) {
        Objects.requireNonNull(definition, "definition");
        var properties = new PluginPropertyValues(definition);
        return new NesoSettings(
                properties.parse("start-date", "2009-01-01", DateTimeParsers::parseIsoDate, "an ISO date in yyyy-MM-dd form"),
                properties.parse("end-date", "2025-12-31", DateTimeParsers::parseIsoDate, "an ISO date in yyyy-MM-dd form"),
                properties.text("api.base-url",
                        "https://api.neso.energy/api/3/action/datapackage_show"),
                properties.text("api.dataset-id", defaultDatasetId),
                properties.httpTimeout(HttpTimeoutProperty.CONNECT_TIMEOUT),
                properties.httpTimeout(HttpTimeoutProperty.REQUEST_TIMEOUT),
                properties.httpRetryPolicy());
    }

}
