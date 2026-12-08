/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download.strategy;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.net.http.HttpRequest;
import java.util.Map;

/**
 * Applies endpoint headers consistently to shared download requests.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class HttpRequestHeaders {

    /** Prevents utility class instantiation. */
    private HttpRequestHeaders() {
    }

    /**
     * Preserves endpoint headers except for stale User-Agent values.
     *
     * @param builder request builder
     * @param headers configured endpoint headers
     */
    static void apply(HttpRequest.Builder builder, Map<String, String> headers) {
        headers.forEach((name, value) -> {
            if (!"User-Agent".equalsIgnoreCase(name)) {
                builder.header(name, value);
            }
        });
        builder.setHeader("User-Agent", ApplicationIdentity.current().userAgent());
    }
}
