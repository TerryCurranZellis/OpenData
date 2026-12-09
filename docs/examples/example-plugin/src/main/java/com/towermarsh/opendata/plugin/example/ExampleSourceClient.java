/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Objects;

/**
 * Minimal HTTP extraction example; production code needs source-specific limits.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public final class ExampleSourceClient {

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /**
     * Download.
     *
     * @param configuration input configuration
     * @return result of download
     * @throws Exception if download fails
     */
    public String download(
            final ExamplePluginConfiguration configuration)
            throws Exception {
        Objects.requireNonNull(configuration, "configuration");
        var request = HttpRequest.newBuilder(
                configuration.endpoint())
                .timeout(configuration.requestTimeout())
                .header("User-Agent", ApplicationIdentity.current().userAgent())
                .GET()
                .build();

        var response = HttpRequests.send(client, request, HttpResponse.BodyHandlers.ofString(), HttpRetryPolicy.defaults());

        if (response.statusCode() < 200
                || response.statusCode() >= 300) {
            throw new IllegalStateException(
                    "Example source returned HTTP "
                    + response.statusCode());
        }
        return response.body();
    }
}
