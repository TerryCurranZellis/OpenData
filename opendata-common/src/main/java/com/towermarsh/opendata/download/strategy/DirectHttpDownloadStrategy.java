/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download.strategy;

import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.foundation.HttpRequests;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.towermarsh.opendata.exception.DownloadException;

/**
 * Streams a remote HTTP resource to a local file.
 *
 * <p>
 * The response is written to a temporary part file and moved into place only
 * after a successful 2xx response. Interrupted requests preserve the thread's
 * interrupt status.</p>
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.5.0
 */
public final class DirectHttpDownloadStrategy {

    private final HttpClient httpClient;
    private final HttpRetryPolicy retryPolicy;

    /**
     * Creates a downloader that follows normal redirects.
     *
     * @param connectTimeout connection timeout
     */
    public DirectHttpDownloadStrategy(
            Duration connectTimeout) {
        this(connectTimeout, HttpRetryPolicy.defaults());
    }

    /**
     * Creates a downloader with explicit retry settings.
     * @param connectTimeout connection timeout
     * @param retryPolicy bounded retry policy
     */
    public DirectHttpDownloadStrategy(Duration connectTimeout, HttpRetryPolicy retryPolicy) {
        this.retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
        Objects.requireNonNull(connectTimeout, "connectTimeout");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Downloads a URI.
     *
     * @param requestedUri remote URI
     * @param destination final destination file
     * @param headers non-secret HTTP headers
     * @param requestTimeout request timeout
     * @return download result
     * @throws DownloadException if the request or file operation fails
     */
    public ResolvedDownload download(
            URI requestedUri,
            Path destination,
            Map<String, String> headers,
            Duration requestTimeout) throws DownloadException {

        Objects.requireNonNull(requestedUri, "requestedUri");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(headers, "headers");
        Objects.requireNonNull(requestTimeout, "requestTimeout");

        var absoluteDestination = destination.toAbsolutePath().normalize();
        var parent = absoluteDestination.getParent();
        var partFile = absoluteDestination.resolveSibling(absoluteDestination.getFileName() + ".part");

        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.deleteIfExists(partFile);

            var requestBuilder
                    = HttpRequest.newBuilder(requestedUri)
                            .GET()
                            .timeout(requestTimeout);

            HttpRequests.applyHeaders(requestBuilder, headers);

            var response = HttpRequests.send(httpClient, requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofInputStream(), retryPolicy);
            try (var stream = response.body()) {
                Files.copy(stream, partFile, StandardCopyOption.REPLACE_EXISTING);
            }

            moveCompletedFile(partFile, absoluteDestination);

            return new ResolvedDownload(
                    requestedUri,
                    response.uri(),
                    absoluteDestination,
                    Files.size(absoluteDestination),
                    response.headers()
                            .firstValue("Content-Type"),
                    Instant.now());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            deleteQuietly(partFile);
            throw new DownloadException(
                    "HTTP download interrupted for " + HttpRequests.destination(requestedUri),
                    exception);
        } catch (IOException exception) {
            deleteQuietly(partFile);
            throw new DownloadException(
                    "Download failed for " + HttpRequests.destination(requestedUri) + ": " + exception.getMessage(),
                    exception);
        }
    }

    /**
     * Atomically moves a completed download into place where supported.
     *
     * @param partFile fully downloaded temporary file
     * @param destination final destination
     * @throws IOException if moving the completed file fails
     */
    private static void moveCompletedFile(
            Path partFile,
            Path destination) throws IOException {

        try {
            Files.move(
                    partFile,
                    destination,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(
                    partFile,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Removes a partial download without hiding the original error.
     *
     * @param file temporary file
     */
    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // Preserve the original failure.
        }
    }
}
