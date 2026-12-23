/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.download.JdkHttpTransport;
import com.towermarsh.opendata.transport.HtmlDiscoveryService;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises Core HTML link discovery and real HTTP downloads.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class HtmlDownloadIntegrationTest {

    /** Temporary directory for downloaded integration-test files. */
    @TempDir
    Path directory;

    /** Loopback HTTP server hosting integration-test content. */
    private HttpServer server;

    /**
     * Starts a loopback HTTP server for an isolated integration test.
     *
     * @throws IOException if the server cannot be created
     */
    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    /**
     * Stops the loopback server after each test.
     */
    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    /**
     * Verifies HTML-linked workbook downloads preserve final URL and file
     * content.
     */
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

    /**
     * Serves a UTF-8 response from the loopback server.
     *
     * @param path request path
     * @param text response body
     */
    private void serve(String path, String text) {
        server.createContext(path, exchange -> {
            try (exchange) {
                var body = text.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    /**
     * Resolves a test path against the loopback server.
     *
     * @param path request path
     * @return local server URI
     */
    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }
}
