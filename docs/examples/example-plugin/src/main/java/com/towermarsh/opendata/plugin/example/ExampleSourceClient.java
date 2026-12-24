/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import static com.towermarsh.opendata.foundation.DurationConstants.TWENTY_SECONDS;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.foundation.TextEncoding;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Minimal acquisition example for a small explicitly UTF-8 synthetic text source.
 * Use bounded staged downloads for production-sized sources.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleSourceClient {

    /** Creates a stateless example acquisition stage. */
    public ExampleSourceClient() {
    }

    /**
     * Reads the example UTF-8 text without silent replacement of malformed bytes.
     * @param configuration validated source configuration
     * @param transport injected shared GET transport
     * @return decoded source text
     * @throws IOException if transport or text decoding fails
     * @throws InterruptedException if acquisition is interrupted
     */
    public String download(ExamplePluginConfiguration configuration,
            HttpTransport transport) throws IOException, InterruptedException {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(transport, "transport");
        var request = HttpRequest.newBuilder(configuration.endpoint())
                .timeout(configuration.requestTimeout())
                .header("User-Agent", ApplicationIdentity.current().userAgent())
                .GET().build();
        var response = transport.getBytes(request,
                HttpTransportOptions.secure(TWENTY_SECONDS, HttpRetryPolicy.defaults()));
        var charset = HttpRequests.responseCharset(response);
        if (charset.isPresent() && !StandardCharsets.UTF_8.equals(charset.orElseThrow())) {
            throw new IOException("Example source requires UTF-8");
        }
        return TextEncoding.decodeUtf8(response.body());
    }
}
