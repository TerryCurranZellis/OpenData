/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Local HTTP fixtures for the shared transport.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class JdkHttpTransportTest {

    /** Temporary directory for completed and staged download fixtures. */
    @TempDir
    Path directory;

    /** Shared HTTP transport implementation under test. */
    private final HttpTransport transport = new JdkHttpTransport();
    /** Two-attempt retry policy with no configured backoff delay. */
    private final HttpRetryPolicy retry = new HttpRetryPolicy(2, Duration.ZERO);
    /** Loopback server supplying controlled transport responses. */
    private HttpServer server;

    /**
     * Starts an isolated loopback HTTP server before each test.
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
     * Verifies status retries, request headers and decoded response.
     */
    @Test
    void retriesTextRequest() throws Exception {
        var attempts = new AtomicInteger();
        server.createContext("/text", exchange -> {
            try (exchange) {
                var count = attempts.incrementAndGet();
                var body = exchange.getRequestHeaders().getFirst("User-Agent").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(count == 1 ? 503 : 200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        var response = transport.getText(request("/text"), standard(), HttpResponse.BodyHandlers.ofString());
        assertEquals("OpenData-Test", response.body());
        assertEquals(2, attempts.get());
    }

    /**
     * Verifies successful redirected download, provenance and replacement.
     */
    @Test
    void followsRedirectAndPublishesFile() throws Exception {
        serve("/data", 200, "payload");
        server.createContext("/redirect", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/data");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        var file = directory.resolve("nested/data.csv");
        var result = transport.download(request("/redirect"), standard(), file, true, 20);
        assertEquals(uri("/redirect"), result.requestedUri());
        assertEquals(uri("/data"), result.resolvedUri());
        assertEquals(7L, result.byteCount());
        assertEquals("text/plain", result.contentType().orElseThrow());
        assertEquals("payload", Files.readString(file));
        assertNoParts(file.getParent());
    }

    /**
     * Verifies streamed size limit and existing-file protection.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void protectsDestinationOnFailure() throws Exception {
        server.createContext("/chunked", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(200, 0);
                exchange.getResponseBody().write("too large".getBytes(StandardCharsets.UTF_8));
            }
        });
        var file = directory.resolve("data.csv");
        Files.writeString(file, "existing");
        assertThrows(IOException.class, () -> transport.download(request("/chunked"), standard(), file, true, 3));
        assertEquals("existing", Files.readString(file));
        assertThrows(IOException.class, () -> transport.download(request("/chunked"), standard(), file, false, 0));
        assertEquals("existing", Files.readString(file));
        assertNoParts(directory);
    }

    /**
     * Verifies strict status and scheme policies and disabled redirects.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void appliesResponsePolicies() throws Exception {
        serve("/partial", 206, "part");
        server.createContext("/redirect", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "/partial");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        var strictStatus = new HttpTransportOptions(Duration.ofSeconds(5), retry, true, false, true);
        var secure = HttpTransportOptions.secure(Duration.ofSeconds(5), retry);
        var noRedirect = HttpTransportOptions.withoutRedirects(Duration.ofSeconds(5), retry);
        var file = directory.resolve("data.csv");
        assertThrows(IOException.class, () -> transport.download(request("/partial"), strictStatus, file, true, 0));
        assertThrows(IOException.class, () -> transport.download(request("/partial"), secure, file, true, 0));
        assertThrows(IOException.class,
                () -> transport.getText(request("/redirect"), noRedirect, HttpResponse.BodyHandlers.ofString()));
        assertFalse(Files.exists(file));
        assertNoParts(directory);
    }

    /**
     * Registers a UTF-8 text response with a specified HTTP status.
     *
     * @param path response context path
     * @param status HTTP response status
     * @param text response body
     */
    private void serve(String path, int status, String text) {
        server.createContext(path, exchange -> {
            try (exchange) {
                var body = text.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    /**
     * Builds the URI of a local response context.
     *
     * @param path response context path
     * @return absolute loopback URI
     */
    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    /**
     * Creates a bounded GET request with the test user agent.
     *
     * @param path response context path
     * @return configured HTTP request
     */
    private HttpRequest request(String path) {
        return HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(5))
                .header("User-Agent", "OpenData-Test").GET().build();
    }

    /**
     * Creates standard transport options using the test retry policy.
     *
     * @return transport options with a five-second connection timeout
     */
    private HttpTransportOptions standard() {
        return HttpTransportOptions.standard(Duration.ofSeconds(5), retry);
    }

    /**
     * Checks that no incomplete download staging files remain.
     *
     * @param parent directory to inspect
     * @throws IOException if the directory cannot be listed
     */
    private static void assertNoParts(Path parent) throws IOException {
        try (var files = Files.list(parent)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().endsWith(".part")));
        }
    }

    /**
     * Validates the network JSON charset policy with actual loopback responses.
     *
     * @throws Exception if the HTTP fixture or transport fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void decodesJsonBytesStrictlyAfterTransport() throws Exception {
        var attempts = new AtomicInteger();
        var cases = java.util.List.of(
                "application/json",
                "application/json; charset=\"UTF-8\"",
                "application/json; note=\"a;charset=latin1\"; charset=utf8",
                "application/json; charset=windows-1252",
                "application/json; charset=unknown-charset",
                "application/json; charset=UTF-8; charset=UTF-16",
                "application/json; charset=\"\"");
        for (var index = 0; index < cases.size(); index++) {
            var header = cases.get(index);
            var path = "/json-" + index;
            server.createContext(path, exchange -> {
                try (exchange) {
                    attempts.incrementAndGet();
                    exchange.getResponseHeaders().set("Content-Type", header);
                    var body = "\uFEFF{\"name\":\"Llŷn 中文 £€\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            var response = transport.getBytes(request(path), standard());
            if (index < 3) {
                assertEquals("{\"name\":\"Llŷn 中文 £€\"}", HttpRequests.decodeJsonUtf8(response));
            }
            else {
                assertThrows(IOException.class, () -> HttpRequests.decodeJsonUtf8(response));
            }
        }
        server.createContext("/malformed-json", exchange -> {
            try (exchange) {
                attempts.incrementAndGet();
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                var body = java.util.HexFormat.of().parseHex("efbbbfff");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        var invalid = transport.getBytes(request("/malformed-json"), standard());
        assertThrows(IOException.class, () -> HttpRequests.decodeJsonUtf8(invalid));
        assertEquals(cases.size() + 1, attempts.get());
    }
}
