/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.foundation.HttpRequests;
import java.net.URI;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests standard outbound identity and configured header preservation.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class HttpRequestHeadersTest {

    /** Checks case-insensitive replacement of old registered values. */
    @Test
    void replacesLegacyUserAgent() {
        var builder = HttpRequest.newBuilder(URI.create("https://example.test"));
        builder.header("User-Agent", "old-builder-value");
        HttpRequests.applyHeaders(builder, Map.of(
                "user-agent", "legacy",
                "USER-AGENT", "another-legacy",
                "Accept", "application/json"));
        var headers = builder.build().headers();
        assertEquals(List.of(ApplicationIdentity.current().userAgent()), headers.allValues("User-Agent"));
        assertEquals(List.of("application/json"), headers.allValues("Accept"));
    }

    /** Checks requests without configured headers receive an identity. */
    @Test
    void suppliesDefaultUserAgent() {
        var builder = HttpRequest.newBuilder(URI.create("https://example.test"));
        HttpRequests.applyHeaders(builder, Map.of());
        assertEquals(List.of(ApplicationIdentity.current().userAgent()),
                builder.build().headers().allValues("User-Agent"));
    }
}
