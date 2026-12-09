/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;
import javax.net.ssl.SSLHandshakeException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests retry bounds and classified network messages without external network access.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class HttpRetryPolicyTest {

    /** Checks default settings, exponential backoff and the delay cap. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void boundsRetryPolicy() {
        var defaults = HttpRetryPolicy.defaults();
        assertEquals(3, defaults.maxAttempts());
        assertEquals(Duration.ofSeconds(1), defaults.delayAfter(1));
        assertEquals(Duration.ofSeconds(2), defaults.delayAfter(2));
        assertEquals(Duration.ofSeconds(30), new HttpRetryPolicy(5, Duration.ofSeconds(20)).delayAfter(3));
        assertThrows(IllegalArgumentException.class, () -> new HttpRetryPolicy(0, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new HttpRetryPolicy(6, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new HttpRetryPolicy(3, Duration.ofSeconds(31)));
    }

    /** Checks DNS failure nested under the same connection exceptions seen in production. */
    @Test
    void classifiesNestedNetworkErrors() {
        var failure = new ConnectException();
        failure.initCause(new UnresolvedAddressException());
        var uri = URI.create("https://user:password@example.test:8443/data?token=secret");
        var message = HttpRequests.describeFailure(uri, new IOException(failure));
        assertTrue(message.contains("DNS"));
        assertTrue(message.contains("example.test:8443"));
        assertFalse(message.contains("password"));
        assertFalse(message.contains("secret"));
        assertTrue(HttpRequests.describeFailure(uri, new HttpConnectTimeoutException("timeout"))
                .contains("connection timed out"));
        assertTrue(HttpRequests.describeFailure(uri, new HttpTimeoutException("timeout"))
                .contains("request timed out"));
        assertTrue(HttpRequests.describeFailure(uri, new SSLHandshakeException("certificate"))
                .contains("TLS"));
    }
}
