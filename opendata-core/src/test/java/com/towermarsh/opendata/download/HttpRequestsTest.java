/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises shared HTTP retries using a local HTTP server only.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class HttpRequestsTest {

    /** Three-attempt retry policy with no configured backoff delay. */
    private static final HttpRetryPolicy POLICY = new HttpRetryPolicy(3, Duration.ZERO);
    /** Local HTTP server used to exercise request and retry behavior. */
    private HttpServer server;

    /**
     * Stops the local server after each test.
     */
    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    /**
     * Checks retries on temporary HTTP errors and successful recovery.
     */
    @Test
    void recoversFromTemporaryStatus() throws Exception {
        var calls = new AtomicInteger();
        var uri = serve(exchange -> {
            try (exchange) {
                var attempt = calls.incrementAndGet();
                if (attempt == 1) {
                    exchange.sendResponseHeaders(503, -1);
                } else if (attempt == 2) {
                    exchange.getResponseHeaders().add("Retry-After", "0");
                    exchange.sendResponseHeaders(429, -1);
                } else {
                    var body = "complete".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            }
        });
        try (var client = HttpClient.newHttpClient()) {
            var response = HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofString(), POLICY);
            assertEquals("complete", response.body());
            assertEquals(3, calls.get());
        }
    }

    /**
     * Checks that permanent HTTP errors are not retried.
     */
    @Test
    void doesNotRetryNotFound() throws Exception {
        var calls = new AtomicInteger();
        var uri = serve(exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                exchange.sendResponseHeaders(404, -1);
            }
        });
        try (var client = HttpClient.newHttpClient()) {
            var error = assertThrows(IOException.class,
                    () -> HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofInputStream(), POLICY));
            assertTrue(error.getMessage().contains("HTTP 404"));
            assertEquals(1, calls.get());
        }
    }

    /**
     * Checks retry exhaustion and refusal to retry sooner than Retry-After.
     */
    @Test
    void honoursAttemptAndServerDelayBounds() throws Exception {
        var calls = new AtomicInteger();
        var uri = serve(exchange -> {
            try (exchange) {
                var attempt = calls.incrementAndGet();
                if (attempt > 3) {
                    exchange.getResponseHeaders().add("Retry-After", "120");
                }
                exchange.sendResponseHeaders(503, -1);
            }
        });
        try (var client = HttpClient.newHttpClient()) {
            var error = assertThrows(IOException.class,
                    () -> HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofString(), POLICY));
            assertTrue(error.getMessage().contains("attempt 3"));
            assertEquals(3, calls.get());
            error = assertThrows(IOException.class,
                    () -> HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofString(), POLICY));
            assertTrue(error.getMessage().contains("Retry-After"));
            assertEquals(4, calls.get());
        }
    }

    /**
     * Checks configurable ten-retry ceiling and explicit no-retry policy.
     */
    @Test
    void respectsConfiguredRetryCount() throws Exception {
        var calls = new AtomicInteger();
        var uri = serve(exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                exchange.sendResponseHeaders(503, -1);
            }
        });
        try (var client = HttpClient.newHttpClient()) {
            var error = assertThrows(IOException.class,
                    () -> HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofString(),
                            new HttpRetryPolicy(11, Duration.ZERO)));
            assertTrue(error.getMessage().contains("attempt 11"));
            assertEquals(11, calls.get());
            error = assertThrows(IOException.class,
                    () -> HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofString(),
                            new HttpRetryPolicy(1, Duration.ZERO)));
            assertTrue(error.getMessage().contains("attempt 1"));
            assertEquals(12, calls.get());
        }
    }

    /**
     * Checks interruption prevents a request and preserves the cancellation
     * signal.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void preservesInterruptFlag() throws Exception {
        var calls = new AtomicInteger();
        var uri = serve(exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                exchange.sendResponseHeaders(200, -1);
            }
        });
        try (var client = HttpClient.newHttpClient()) {
            Thread.currentThread().interrupt();
            try {
                assertThrows(InterruptedException.class,
                        () -> HttpRequests.send(client, request(uri), HttpResponse.BodyHandlers.ofString(), POLICY));
                assertTrue(Thread.currentThread().isInterrupted());
                assertEquals(0, calls.get());
            } finally {
                Thread.interrupted();
            }
        }
    }

    /**
     * Starts a loopback server with the supplied response handler.
     *
     * @param handler handler for the test data endpoint
     * @return URI of the data endpoint
     * @throws IOException if the server cannot be created
     */
    private URI serve(HttpHandler handler) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/data", handler);
        server.start();
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/data");
    }

    /**
     * Creates a GET request with a bounded timeout.
     *
     * @param uri request destination
     * @return configured HTTP request
     */
    private static HttpRequest request(URI uri) {
        return HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).GET().build();
    }
}
