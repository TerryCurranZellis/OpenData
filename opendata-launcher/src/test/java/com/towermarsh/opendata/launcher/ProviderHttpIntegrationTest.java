/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.launcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.download.JdkHttpTransport;
import com.towermarsh.opendata.discovery.JsoupHtmlLinkDiscoverer;
import com.towermarsh.opendata.transport.HtmlDiscoveryService;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import com.towermarsh.opendata.plugin.openmeteo.extract.OpenMeteoDownloader;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises provider downloads and HTML coordination with the actual shared HTTP engine.
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
class ProviderHttpIntegrationTest {

    @TempDir
    Path directory;

    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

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
        var config = new OpenMeteoConfiguration(uri("/archive"), "home", "Home", 51.5, -0.1,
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

    /** Verifies HTML-linked workbook downloads preserve final URL and file content. */
    @Test
    void downloadsLinkedWorkbook() throws Exception {
        server.createContext("/publication", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/current/index.html");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        serve("/current/index.html", "<a href='files/cap.xlsx'>Final cap workbook</a>");
        serve("/current/files/cap.xlsx", "workbook fixture");
        HtmlDiscoveryService strategy = new JsoupHtmlLinkDiscoverer(new JdkHttpTransport());
        var options = HttpTransportOptions.standard(Duration.ofSeconds(5), new HttpRetryPolicy(1, Duration.ZERO));
        var result = strategy.download(uri("/publication"), directory.resolve("cap.xlsx"),
                Map.of(), Duration.ofSeconds(5), options,
                new LinkDiscoveryDefinition("a[href]", "(?i).*\\.xlsx$", ".*Final cap workbook.*", false));
        assertEquals(uri("/current/files/cap.xlsx"), result.requestedUri());
        assertEquals(uri("/current/files/cap.xlsx"), result.resolvedUri());
        assertEquals("workbook fixture", Files.readString(result.localFile()));
        assertEquals(16L, result.byteCount());
    }

    private void serve(String path, String text) {
        server.createContext(path, exchange -> {
            try (exchange) {
                var body = text.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }
}
