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
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.transport.ResolvedDownload;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.exception.DownloadException;

/**
 * Downloads an HTML landing page, discovers a matching file link and streams
 * the resolved resource to disk.
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.5.1
 */
public final class HtmlLinkDiscoveryStrategy {

    private final HttpTransport transport;
    private final HttpTransportOptions options;
    private final HtmlLinkResolver linkResolver;

    /**
     * Creates a discovery strategy using the shared framework transport.
     * @param transport shared HTTP transport
     * @param connectTimeout HTTP connection timeout
     * @param retryPolicy bounded retry policy
     */
    public HtmlLinkDiscoveryStrategy(HttpTransport transport, Duration connectTimeout, HttpRetryPolicy retryPolicy) {
        this.transport = Objects.requireNonNull(transport, "transport");
        this.options = HttpTransportOptions.standard(connectTimeout, retryPolicy);
        this.linkResolver = new HtmlLinkResolver();
    }

    /**
     * Resolves and downloads a file linked from an HTML page.
     *
     * @param landingPageUri landing-page URI
     * @param destination final local file
     * @param headers non-secret request headers
     * @param requestTimeout request timeout
     * @param discovery link-discovery rules
     * @return completed download
     * @throws DownloadException if discovery or downloading fails
     */
    public ResolvedDownload download(
            URI landingPageUri,
            Path destination,
            Map<String, String> headers,
            Duration requestTimeout,
            LinkDiscoveryDefinition discovery) throws DownloadException {

        var html = fetchHtml(
                landingPageUri,
                headers,
                requestTimeout);
        var resolvedUri = linkResolver.resolve(
                landingPageUri,
                html,
                discovery);

        var builder = HttpRequest.newBuilder(resolvedUri).GET().timeout(requestTimeout);
        HttpRequests.applyHeaders(builder, headers);
        try {
            return transport.download(builder.build(), options, destination, true, 0);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DownloadException("HTTP download interrupted for " + HttpRequests.destination(resolvedUri), exception);
        } catch (IOException exception) {
            throw new DownloadException("Download failed for " + HttpRequests.destination(resolvedUri)
                    + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * Retrieves the landing page's HTML using the configured HTTP client.
     *
     * @param uri landing-page URI
     * @param headers non-secret request headers
     * @param timeout HTTP request timeout
     * @return HTML document text
     * @throws DownloadException if HTTP retrieval is interrupted or fails
     */
    private String fetchHtml(
            URI uri,
            Map<String, String> headers,
            Duration timeout) throws DownloadException {

        var builder
                = HttpRequest.newBuilder(uri)
                        .GET()
                        .timeout(timeout);
        HttpRequests.applyHeaders(builder, headers);

        try {
            var response = transport.getText(builder.build(), options, HttpResponse.BodyHandlers.ofString());
            return response.body();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DownloadException(
                    "Landing-page request interrupted for " + HttpRequests.destination(uri),
                    exception);
        } catch (IOException exception) {
            throw new DownloadException(
                    "Landing-page request failed for " + HttpRequests.destination(uri) + ": " + exception.getMessage(),
                    exception);
        }
    }
}
