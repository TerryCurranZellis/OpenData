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
        assertEquals(6, defaults.maxAttempts());
        for (var attempt = 1; attempt <= 5; attempt++) {
            var nominal = Duration.ofSeconds(1L << (attempt - 1));
            for (var sample = 0; sample < 100; sample++) {
                var delay = defaults.delayAfter(attempt);
                assertTrue(delay.compareTo(nominal.dividedBy(2)) >= 0);
                assertTrue(delay.compareTo(nominal) <= 0);
            }
        }
        var capped = new HttpRetryPolicy(11, Duration.ofSeconds(20));
        assertEquals(11, capped.maxAttempts());
        var delay = capped.delayAfter(10);
        assertTrue(delay.compareTo(Duration.ofSeconds(15)) >= 0);
        assertTrue(delay.compareTo(HttpRetryPolicy.MAX_DELAY) <= 0);
        assertEquals(Duration.ZERO, new HttpRetryPolicy(6, Duration.ZERO).delayAfter(1));
        assertThrows(IllegalArgumentException.class, () -> new HttpRetryPolicy(0, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new HttpRetryPolicy(12, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new HttpRetryPolicy(3, Duration.ofSeconds(31)));
    }

    /** Checks jitter never shortens a server-supplied minimum or exceeds the hard cap. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void respectsServerMinimumDelay() {
        var policy = HttpRetryPolicy.defaults();
        for (var sample = 0; sample < 100; sample++) {
            var delay = policy.delayAfter(2, Duration.ofSeconds(10));
            assertTrue(delay.compareTo(Duration.ofSeconds(10)) >= 0);
            assertTrue(delay.compareTo(Duration.ofSeconds(12)) <= 0);
        }
        assertEquals(HttpRetryPolicy.MAX_DELAY, policy.delayAfter(1, HttpRetryPolicy.MAX_DELAY));
        assertThrows(IllegalArgumentException.class, () -> policy.delayAfter(1, Duration.ofSeconds(31)));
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
