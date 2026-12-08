/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.extract;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Downloads raw JSON from the Open-Meteo archive API.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public final class OpenMeteoDownloader {

    private static final Logger LOGGER
            = Logger.getLogger(OpenMeteoDownloader.class.getName());
    /**
     * columns to download
     */
    private static final String DAILY_VARIABLES = String.join(",",
            "temperature_2m_max",
            "temperature_2m_min",
            "temperature_2m_mean",
            "sunrise",
            "sunset",
            "daylight_duration",
            "weather_code");

    private final OpenMeteoConfiguration configuration;
    private final HttpClient httpClient;

    /**
     *
     * Creates a downloader using a default HTTP client.
     *
     * @param configuration typed Open-Meteo configuration
     *
     */
    public OpenMeteoDownloader( OpenMeteoConfiguration configuration) {
        this(
                configuration,
                HttpClient.newBuilder()
                        .connectTimeout(configuration.connectTimeout())
                        .build());
    }

    /**
     * Creates a open meteo downloader instance.
     *
     * @param configuration configuration
     * @param httpClient http client
     */
    OpenMeteoDownloader(
            OpenMeteoConfiguration configuration,
            HttpClient httpClient) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
    }

    /**
     * Downloads weather history for the configured default date range.
     *
     * @return raw JSON response
     * @throws IOException if the API call fails
     */
    public String download() throws IOException {
        var today = LocalDate.now(configuration.timezone());
        var range = configuration.resolveDateRange(today);
        return download(range.startDate(), range.endDate());
    }

    /**
     * Downloads weather history for an explicit date range.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @return raw JSON response
     * @throws IOException if the API call fails
     */
    public String download( LocalDate startDate, LocalDate endDate)
            throws IOException {
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        if (startDate.isAfter(endDate)) {
            throw new IOException("startDate must not be after endDate");
        }

        var request = buildRequest(startDate, endDate);

        LOGGER.info(() -> "Downloading Open-Meteo history for %s from %s to %s"
                .formatted(configuration.locationName(), startDate, endDate));
        HttpResponse<String> response;
        try {
            response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Open-Meteo request was interrupted", exception);
        } catch (IOException exception) {
            throw new IOException(
                    "Unable to call the Open-Meteo archive API",
                    exception);
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException(
                    "Open-Meteo returned HTTP %d: %s"
                            .formatted(response.statusCode(), abbreviated(response.body())));
        }
        return response.body();
    }

    /**
     * Builds the HTTP request for one Open-Meteo query.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @return configured HTTP request
     */
    public HttpRequest buildRequest( LocalDate startDate, LocalDate endDate) {
        return HttpRequest.newBuilder()
                .uri(buildUri(startDate, endDate))
                .GET()
                .timeout(configuration.requestTimeout())
                .header("Accept", "application/json")
                .header("User-Agent", ApplicationIdentity.current().userAgent())
                .build();
    }

    /**
     * Builds the query URI for one Open-Meteo request.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @return request URI
     */
    URI buildUri( LocalDate startDate, LocalDate endDate) {
        var separator = configuration.endpoint().toString().contains("?") ? "&" : "?";
        var query = "latitude=" + configuration.latitude()
                + "&longitude=" + configuration.longitude()
                + "&start_date=" + startDate
                + "&end_date=" + endDate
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
    private static String encode( String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * Abbreviates response text for concise error reporting.
     *
     * @param value text to abbreviate
     * @return abbreviated text
     */
    private static String abbreviated( String value) {
        if (value == null) {
            return "";
        }
        var normalised = value.replaceAll("\\s+", " ").trim();
        return normalised.length() <= 500
                ? normalised
                : normalised.substring(0, 500) + "...";
    }
}
