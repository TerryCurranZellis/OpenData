/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.time.Duration;

/**
 * Bounded retry settings for idempotent HTTP requests.
 *
 * @param maxAttempts total attempts including the initial request (1 to 5)
 * @param initialDelay delay before the first retry (zero to 30 seconds)
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public record HttpRetryPolicy(int maxAttempts, Duration initialDelay) {

    /** Maximum permitted delay between attempts, including Retry-After. */
    public static final Duration MAX_DELAY = Duration.ofSeconds(30);

    private static final HttpRetryPolicy DEFAULT = new HttpRetryPolicy(3, Duration.ofSeconds(1));

    /** Validates bounded retry settings. */
    public HttpRetryPolicy {
        ValidationRules.requireRange(maxAttempts, 1, 5, "http.retry.max-attempts");
        java.util.Objects.requireNonNull(initialDelay, "initialDelay");
        if (initialDelay.isNegative() || initialDelay.compareTo(MAX_DELAY) > 0) {
            throw new IllegalArgumentException("http.retry.initial-delay must be between PT0S and PT30S");
        }
    }

    /**
     * Returns the shared default retry policy.
     *
     * @return default policy
     */
    public static HttpRetryPolicy defaults() {
        return DEFAULT;
    }

    /**
     * Calculates bounded exponential backoff.
     *
     * @param attempt completed attempt number, starting at one
     * @return delay before the next attempt
     */
    public Duration delayAfter(int attempt) {
        ValidationRules.requireRange(attempt, 1, maxAttempts, "attempt");
        var delay = initialDelay.multipliedBy(1L << (attempt - 1));
        return delay.compareTo(MAX_DELAY) > 0 ? MAX_DELAY : delay;
    }
}
