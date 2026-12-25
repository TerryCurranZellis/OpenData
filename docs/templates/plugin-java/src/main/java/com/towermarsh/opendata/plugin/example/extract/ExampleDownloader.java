/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.extract;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import static com.towermarsh.opendata.foundation.DurationConstants.TWENTY_SECONDS;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.example.ExampleConfiguration;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.transport.ResolvedDownload;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.Objects;

/**
 * Acquires a bounded example file using the injected API transport.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleDownloader {
    /** Validated acquisition settings. */
    private final ExampleConfiguration configuration;

    /**
     * Creates an acquisition helper.
     * @param configuration validated example settings
     */
    public ExampleDownloader(ExampleConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
    }

    /**
     * Downloads a source using bounded retries and staged publication.
     * @param context execution context supplying transport
     * @return completed download metadata
     * @throws IOException if acquisition fails
     * @throws InterruptedException if interrupted
     */
    public ResolvedDownload download(PluginExecutionContext context)
            throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(configuration.sourceUri())
                .timeout(configuration.requestTimeout())
                .header("User-Agent", ApplicationIdentity.current().userAgent())
                .GET().build();
        var options = HttpTransportOptions.secure(TWENTY_SECONDS, HttpRetryPolicy.defaults());
        return context.httpTransport().download(request, options,
                configuration.downloadPath(), true, configuration.maximumBytes());
    }
}
