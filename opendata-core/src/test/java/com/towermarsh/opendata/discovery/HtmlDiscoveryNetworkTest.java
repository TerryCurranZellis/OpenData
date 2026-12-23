/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.exception.DiscoveryException;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies character encoding, relative URI resolution and response validation.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class HtmlDiscoveryNetworkTest {

    /** Temporary directory for isolated HTML discovery fixtures. */
    @TempDir
    Path directory;

    /** Loopback HTTP server supplying discovery test responses. */
    private HttpServer server;
    /** Shared HTML link discovery implementation under test. */
    private final JsoupHtmlLinkDiscoverer discoverer = new JsoupHtmlLinkDiscoverer();

    /**
     * Starts an isolated loopback server on an available port.
     *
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

    /**
     * Verifies the final response URI and HTML-declared encoding are honoured.
     */
    @Test
    void discoversRedirectedPageWithMetaCharset() throws Exception {
        server.createContext("/start", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/current/index.html");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        serve("/current/index.html", "text/html",
                "<meta charset='windows-1252'><a href='data.csv'>Café</a>");
        var page = uri("/start");
        var request = new LinkDiscoveryRequest(page, Set.of("csv"), List.of("café"), List.of(), null, null);
        var links = discoverer.discover(request);
        assertEquals(1, links.size());
        assertEquals("Café", links.get(0).linkText());
        assertEquals(uri("/current/data.csv"), links.get(0).targetUri());
        assertEquals(page, links.get(0).pageUri());
    }

    /**
     * Verifies explicit HTTP charset is used for link text.
     */
    @Test
    void discoversHttpCharset() throws Exception {
        serve("/charset", "text/html; charset=ISO-8859-1", "<a href='/data.csv'>Café</a>");
        var links = discoverer.discover(LinkDiscoveryRequest.tabularFiles(uri("/charset")));
        assertEquals("Café", links.get(0).linkText());
    }

    /**
     * Verifies non-HTML responses fail without creating a dataset.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsBinaryPublication() {
        serve("/binary", "application/octet-stream", "<a href='/data.csv'>Data</a>");
        assertThrows(DiscoveryException.class,
                () -> discoverer.discover(LinkDiscoveryRequest.tabularFiles(uri("/binary"))));
        var options = HttpTransportOptions.standard(Duration.ofSeconds(5), new HttpRetryPolicy(1, Duration.ZERO));
        assertThrows(DownloadException.class, () -> discoverer.download(uri("/binary"), directory.resolve("data.csv"),
                Map.of(), Duration.ofSeconds(5), options, new LinkDiscoveryDefinition("a[href]", ".*", "", false)));
    }

    /**
     * Registers an HTML response encoded using ISO-8859-1.
     *
     * @param path response context path
     * @param type response Content-Type header
     * @param html HTML response body
     */
    private void serve(String path, String type, String html) {
        server.createContext(path, exchange -> {
            try (exchange) {
                var body = html.getBytes(StandardCharsets.ISO_8859_1);
                exchange.getResponseHeaders().set("Content-Type", type);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    /**
     * Builds a URI for a context on the current loopback server.
     *
     * @param path response context path
     * @return absolute loopback URI
     */
    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }
}
