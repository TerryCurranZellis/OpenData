/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.model.DataFile;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Framework DataDownloader facade delegating to the shared HTTP transport.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class HttpDataDownloader implements DataDownloader {

    /**
     * Class logger for download diagnostics.
     */
    private static final Logger LOGGER = Logger.getLogger(HttpDataDownloader.class.getName());

    /**
     * HTTP transport performing the actual download.
     */
    private final HttpTransport transport;
    /**
     * Configured download policy.
     */
    private final HttpDownloadOptions options;
    /**
     * Transport options derived from the download and retry policies.
     */
    private final HttpTransportOptions transportOptions;

    /**
     * Creates a downloader using default HTTP download options.
     */
    public HttpDataDownloader() {
        this(HttpDownloadOptions.defaults());
    }

    /**
     * Creates a downloader using the supplied HTTP options.
     *
     * @param options HTTP download options
     */
    public HttpDataDownloader(HttpDownloadOptions options) {
        this(options, HttpRetryPolicy.defaults());
    }

    /**
     * Creates a downloader with explicit retry settings.
     *
     * @param options download options
     * @param retryPolicy bounded retry policy
     */
    public HttpDataDownloader(HttpDownloadOptions options, HttpRetryPolicy retryPolicy) {
        this(options, retryPolicy, new JdkHttpTransport());
    }

    /**
     * Creates a downloader with an injected shared transport.
     *
     * @param options download options
     * @param retryPolicy bounded retry policy
     * @param transport HTTP transport
     */
    public HttpDataDownloader(HttpDownloadOptions options, HttpRetryPolicy retryPolicy, HttpTransport transport) {
        this.options = Objects.requireNonNull(options, "options");
        this.transport = Objects.requireNonNull(transport, "transport");
        this.transportOptions = HttpTransportOptions.standard(options.connectTimeout(), retryPolicy);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataFile download(URI sourceUri, Path destination) throws DownloadException {
        Objects.requireNonNull(sourceUri, "sourceUri");
        Objects.requireNonNull(destination, "destination");
        var request = HttpRequest.newBuilder(sourceUri)
                .timeout(options.requestTimeout())
                .header("Accept", "*/*")
                .header("User-Agent", options.userAgent())
                .GET()
                .build();
        try {
            LOGGER.log(Level.INFO, "Downloading {0} to {1}",
                    new Object[]{HttpRequests.destination(sourceUri), destination.toAbsolutePath().normalize()});
            var result = transport.download(request, transportOptions, destination, options.overwrite(), options.maximumBytes());
            LOGGER.log(Level.INFO, "Downloaded {0} byte(s) from {1}",
                    new Object[]{formatInteger(result.byteCount()), HttpRequests.destination(sourceUri)});
            return new DataFile(result.localFile(), result.byteCount(),
                    LocalDateTime.ofInstant(result.completedAtUtc(), ZoneId.systemDefault()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DownloadException("Download interrupted for " + HttpRequests.destination(sourceUri), exception);
        } catch (IOException exception) {
            throw new DownloadException("Download failed for " + HttpRequests.destination(sourceUri)
                    + ": " + exception.getMessage(), exception);
        }
    }
}
