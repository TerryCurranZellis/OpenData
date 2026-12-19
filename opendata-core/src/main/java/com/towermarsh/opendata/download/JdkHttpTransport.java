/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.transport.ResolvedDownload;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Objects;

/**
 * Single JDK HTTP dataset transport implementation.
 * Retries are confined to HttpRequests.send; a started file transfer is not retried.
 * Each operation owns and closes its client and uses an isolated staging file.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public final class JdkHttpTransport implements HttpTransport {

    /** {@inheritDoc} */
    @Override
    public HttpResponse<String> getText(HttpRequest request, HttpTransportOptions options,
            HttpResponse.BodyHandler<String> handler) throws IOException, InterruptedException {
        return getResponse(request, options, handler);
    }

    /** {@inheritDoc} */
    @Override
    public HttpResponse<byte[]> getBytes(HttpRequest request, HttpTransportOptions options)
            throws IOException, InterruptedException {
        return getResponse(request, options, HttpResponse.BodyHandlers.ofByteArray());
    }

    private static <T> HttpResponse<T> getResponse(HttpRequest request, HttpTransportOptions options,
            HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        validateRequest(request, options);
        Objects.requireNonNull(handler, "handler");
        try (var client = newClient(options)) {
            var response = HttpRequests.send(client, request, handler, options.retryPolicy());
            validateResponse(response, options);
            return response;
        }
    }

    /** {@inheritDoc} */
    @Override
    public ResolvedDownload download(HttpRequest request, HttpTransportOptions options,
            Path destination, boolean overwrite, long maximumBytes) throws IOException, InterruptedException {
        validateRequest(request, options);
        if (maximumBytes < 0) {
            throw new IllegalArgumentException("maximumBytes must be zero or positive");
        }
        var target = Objects.requireNonNull(destination, "destination").toAbsolutePath().normalize();
        var parent = target.getParent();
        if (parent == null || target.getFileName() == null) {
            throw new IOException("Destination must be a file: " + target);
        }
        Files.createDirectories(parent);
        if (!overwrite && Files.exists(target)) {
            throw new IOException("Destination already exists and overwrite is disabled: " + target);
        }

        Path part = null;
        try (var client = newClient(options)) {
            var response = HttpRequests.send(client, request,
                    HttpResponse.BodyHandlers.ofInputStream(), options.retryPolicy());
            long bytes;
            try (var input = response.body()) {
                validateResponse(response, options);
                var length = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
                if (maximumBytes > 0 && length > maximumBytes) {
                    throw new IOException("Remote file is larger than the configured maximum of " + maximumBytes + " bytes");
                }
                part = Files.createTempFile(parent, ".opendata-", ".part");
                try (var output = Files.newOutputStream(part)) {
                    bytes = copyWithLimit(input, output, maximumBytes);
                }
            }
            moveCompletedFile(part, target, overwrite);
            return new ResolvedDownload(request.uri(), response.uri(), target, bytes,
                    response.headers().firstValue("Content-Type"), Instant.now());
        } catch (IOException | RuntimeException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            if (part != null) {
                try {
                    Files.deleteIfExists(part);
                } catch (IOException cleanup) {
                    exception.addSuppressed(cleanup);
                }
            }
            throw exception;
        }
    }

    private static HttpClient newClient(HttpTransportOptions options) {
        return HttpClient.newBuilder()
                .connectTimeout(options.connectTimeout())
                .followRedirects(options.followRedirects() ? HttpClient.Redirect.NORMAL : HttpClient.Redirect.NEVER)
                .build();
    }

    private static void validateRequest(HttpRequest request, HttpTransportOptions options) throws IOException {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(options, "options");
        if (!"GET".equals(request.method())) {
            throw new IllegalArgumentException("Shared HTTP transport requires a GET request");
        }
        validateUri(request.uri(), options);
    }

    private static void validateUri(URI uri, HttpTransportOptions options) throws IOException {
        if (options.httpsOnly() && !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IOException("Refusing non-HTTPS request or redirect for " + HttpRequests.destination(uri));
        }
    }

    private static void validateResponse(HttpResponse<?> response, HttpTransportOptions options) throws IOException {
        validateUri(response.uri(), options);
        if (options.requireStatus200() && response.statusCode() != 200) {
            throw new IOException("Expected HTTP 200 but received " + response.statusCode()
                    + " from " + HttpRequests.destination(response.uri()));
        }
    }

    private static long copyWithLimit(InputStream input, OutputStream output, long maximumBytes) throws IOException {
        var buffer = new byte[64 * 1024];
        long total = 0;
        int read;
        while ((read = input.read(buffer)) >= 0) {
            if (maximumBytes > 0 && read > maximumBytes - total) {
                throw new IOException("Downloaded content exceeded the configured maximum of " + maximumBytes + " bytes");
            }
            output.write(buffer, 0, read);
            total += read;
        }
        return total;
    }

    private static void moveCompletedFile(Path source, Path destination, boolean overwrite) throws IOException {
        if (!overwrite) {
            // ATOMIC_MOVE has implementation-specific behaviour when the target exists.
            Files.move(source, destination);
            return;
        }
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
