/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.extract;

import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Downloads raw JSON from the Open-Meteo archive API.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class OpenMeteoDownloader {

    /** Logger for weather API download diagnostics. */
    private static final Logger LOGGER
            = Logger.getLogger(OpenMeteoDownloader.class.getName());
    /**
     * columns to download
     */
    private static final String DAILY_VARIABLES
            = String.join(",",
                    "temperature_2m_max",
                    "temperature_2m_min",
                    "temperature_2m_mean",
                    "sunrise",
                    "sunset",
                    "daylight_duration",
                    "weather_code");

    /** Typed weather configuration controlling the request and date range. */
    private final OpenMeteoConfiguration configuration;
    /** HTTP policy disabling redirects and applying configured connection and retry settings. */
    private final HttpTransportOptions transportOptions;

    /**
     * Creates a downloader with the configured HTTP policy.
     *
     * @param configuration typed Open-Meteo configuration
     */
    public OpenMeteoDownloader(OpenMeteoConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.transportOptions = HttpTransportOptions.withoutRedirects(
                configuration.connectTimeout(), configuration.retryPolicy());
    }

    /**
     * Downloads weather history for the configured default date range.
     *
     * @param transport shared HTTP transport
     *
     * @return raw JSON response
     * @throws IOException if the API call fails
     */
    public String download(HttpTransport transport) throws IOException {
        var today = LocalDate.now(configuration.timezone());
        var range = configuration.resolveDateRange(today);
        return download(transport, range.startDate(), range.endDate());
    }

    /**
     * Downloads weather history for an explicit date range.
     *
     * @param transport shared HTTP transport
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @return raw JSON response
     * @throws IOException if the API call fails
     */
    public String download(HttpTransport transport, LocalDate startDate, LocalDate endDate)
            throws IOException {
        Objects.requireNonNull(transport, "transport");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        if (startDate.isAfter(endDate)) {
            throw new IOException("startDate must not be after endDate");
        }

        var request = buildRequest(startDate, endDate);

        LOGGER.log(Level.INFO, () -> "Downloading Open-Meteo history for %s from %s to %s"
                .formatted(configuration.locationName(), DateTimeParsers.formatDate(startDate),
                        DateTimeParsers.formatDate(endDate)));
        HttpResponse<byte[]> response;
        try {
            response = transport.getBytes(request, transportOptions);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Open-Meteo request interrupted for " + HttpRequests.destination(request.uri()), exception);
        }
        return HttpRequests.decodeJsonUtf8(response);
    }

    /**
     * Builds the HTTP request for one Open-Meteo query.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @return configured HTTP request
     */
    public HttpRequest buildRequest(LocalDate startDate, LocalDate endDate) {
        var builder = HttpRequest.newBuilder(buildUri(startDate, endDate))
                .GET().timeout(configuration.requestTimeout());
        HttpRequests.applyHeaders(builder, Map.of("Accept", "application/json"));
        return builder.build();
    }

    /**
     * Builds the query URI for one Open-Meteo request.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @return request URI
     */
    URI buildUri(LocalDate startDate, LocalDate endDate) {
        var separator = configuration.endpoint().toString().contains("?") ? "&" : "?";
        var query = "latitude=" + configuration.latitude().toPlainString()
                + "&longitude=" + configuration.longitude().toPlainString()
                + "&start_date=" + DateTimeParsers.formatDate(startDate)
                + "&end_date=" + DateTimeParsers.formatDate(endDate)
                + "&daily=" + encode(DAILY_VARIABLES)
                + "&timezone=" + encode(configuration.timezone().getId());
        return URI.create(configuration.endpoint() + separator + query);
    }

    /**
     * URL-encodes a query parameter value.
     *
     * @param value value to encode
     * @return encoded query parameter value
     */
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

}
