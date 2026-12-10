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
 * @version 4.5.0
 */
public final class HtmlLinkDiscoveryStrategy {

    private final HttpClient httpClient;
    private final HttpRetryPolicy retryPolicy;
    private final HtmlLinkResolver linkResolver;
    private final DirectHttpDownloadStrategy fileDownloader;

    /**
     * Creates the strategy.
     *
     * @param connectTimeout HTTP connection timeout
     */
    public HtmlLinkDiscoveryStrategy(
            Duration connectTimeout) {
        this(connectTimeout, HttpRetryPolicy.defaults());
    }

    /**
     * Creates a discovery and download strategy with explicit retry settings.
     * @param connectTimeout connection timeout
     * @param retryPolicy bounded retry policy
     */
    public HtmlLinkDiscoveryStrategy(Duration connectTimeout, HttpRetryPolicy retryPolicy) {
        this.retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
        Objects.requireNonNull(connectTimeout, "connectTimeout");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.linkResolver = new HtmlLinkResolver();
        this.fileDownloader
                = new DirectHttpDownloadStrategy(connectTimeout, retryPolicy);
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

        return fileDownloader.download(
                resolvedUri,
                destination,
                headers,
                requestTimeout);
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
            var response = HttpRequests.send(httpClient, builder.build(),
                    HttpResponse.BodyHandlers.ofString(), retryPolicy);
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
