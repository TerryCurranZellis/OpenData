/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import com.sun.net.httpserver.HttpExchange;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.model.DataFile;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * @author Terry Curran
 * @version 4.6.0
 */
class HttpDataDownloaderTest {

    /** Temporary directory for test download destinations. */
    @TempDir
    Path tempDirectory;

    /** Local HTTP server supplying controlled download responses. */
    private HttpServer server;

    /**
     * Stop server.
     */
    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    /**
     * Verifies that the implementation downloads to final path.
     *
     * @throws Exception if downloads to final path fails
     */
    @Test
    void downloadsToFinalPath() throws Exception {
        byte[] body = "sample-data".getBytes(StandardCharsets.UTF_8);
        URI uri = serve(body);
        Path destination = tempDirectory.resolve("nested/data.csv");

        DataFile dataFile = new HttpDataDownloader().download(uri, destination);

        assertEquals(body.length, dataFile.getSize());
        assertEquals("sample-data", Files.readString(destination));
        assertFalse(Files.exists(destination.resolveSibling("data.csv.part")));
    }

    /**
     * Verifies that the implementation enforces maximum size.
     *
     * @throws Exception if enforces maximum size fails
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void enforcesMaximumSize() throws Exception {
        URI uri = serve("too-large".getBytes(StandardCharsets.UTF_8));
        HttpDownloadOptions options = new HttpDownloadOptions(
                Duration.ofSeconds(5), Duration.ofSeconds(5),
                "OpenData-Test", true, 3);
        Path destination = tempDirectory.resolve("data.csv");

        assertThrows(DownloadException.class,
                () -> new HttpDataDownloader(options).download(uri, destination));
        assertFalse(Files.exists(destination));
    }

    /**
     * Serve.
     *
     * @param body body
     * @return result of serve
     * @throws Exception if serve fails
     */
    private URI serve(byte[] body) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/data", (HttpExchange exchange) -> {
            try (exchange) {
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/data");
    }
}
