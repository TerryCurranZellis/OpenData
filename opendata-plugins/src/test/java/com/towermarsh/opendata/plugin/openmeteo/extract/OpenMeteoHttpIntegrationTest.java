/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.download.JdkHttpTransport;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import java.math.BigDecimal;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Exercises Open-Meteo downloads with the actual Core HTTP engine.
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class OpenMeteoHttpIntegrationTest {

    /** Loopback HTTP server supplying controlled weather API responses. */
    private HttpServer server;

    /** Starts a loopback HTTP server for an isolated integration test.
     * @throws IOException if the server cannot be created
     */
    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    /** Stops the loopback server after each test. */
    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** Verifies Open-Meteo query, identity, decoding and retry behaviour. */
    @Test
    void downloadsWeatherJson() throws IOException {
        var attempts = new AtomicInteger();
        var query = new AtomicReference<String>();
        var agent = new AtomicReference<String>();
        server.createContext("/archive", exchange -> {
            try (exchange) {
                query.set(exchange.getRequestURI().getRawQuery());
                agent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
                var count = attempts.incrementAndGet();
                var body = "{\"name\":\"café\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(count == 1 ? 503 : 200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        var retry = new HttpRetryPolicy(2, Duration.ZERO);
        var config = new OpenMeteoConfiguration(uri("/archive"), "home", "Home", new BigDecimal("51.5"), new BigDecimal("-0.1"),
                ZoneId.of("Europe/London"), Duration.ofSeconds(5), Duration.ofSeconds(5),
                Optional.empty(), Optional.empty(), 365, false, "openmeteo", "Location", "DailyWeather",
                500, Duration.ofSeconds(30), retry);
        var date = LocalDate.of(2026, 1, 1);
        var json = new OpenMeteoDownloader(config).download(new JdkHttpTransport(), date, date);
        assertEquals("{\"name\":\"café\"}", json);
        assertEquals(2, attempts.get());
        assertEquals(ApplicationIdentity.current().userAgent(), agent.get());
        assertTrue(query.get().contains("start_date=2026-01-01"));
        assertTrue(query.get().contains("end_date=2026-01-01"));
    }

    /** Resolves a test path against the loopback server.
     * @param path request path
     * @return local server URI
     */
    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }
}
