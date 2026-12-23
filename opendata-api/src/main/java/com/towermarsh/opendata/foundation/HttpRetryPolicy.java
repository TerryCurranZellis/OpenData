/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static com.towermarsh.opendata.foundation.DurationConstants.ONE_SECOND;
import static com.towermarsh.opendata.foundation.DurationConstants.THIRTY_SECONDS;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Bounded retry settings for idempotent HTTP requests.
 *
 * @param maxAttempts total attempts including the initial request (1 to 11)
 * @param initialDelay nominal first retry delay (zero to 30 seconds)
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public record HttpRetryPolicy(int maxAttempts, Duration initialDelay) {

    /** Maximum permitted delay between attempts, including Retry-After. */
    public static final Duration MAX_DELAY = THIRTY_SECONDS;

    /** Maximum retries after the initial request. */
    public static final int MAX_RETRIES = 10;

    /** Configuration key for total attempts, including the first request. */
    public static final String MAX_ATTEMPTS_KEY = "http.retry.max-attempts";

    /** Configuration key for the initial backoff duration. */
    public static final String INITIAL_DELAY_KEY = "http.retry.initial-delay";

    /** Shared default policy of six total attempts and a one-second initial delay. */
    private static final HttpRetryPolicy DEFAULT = new HttpRetryPolicy(6, ONE_SECOND);

    /** Validates bounded retry settings. */
    public HttpRetryPolicy {
        DataValues.requireRange(maxAttempts, 1, MAX_RETRIES + 1, MAX_ATTEMPTS_KEY);
        Objects.requireNonNull(initialDelay, "initialDelay");
        if (initialDelay.isNegative() || initialDelay.compareTo(MAX_DELAY) > 0) {
            throw new IllegalArgumentException(INITIAL_DELAY_KEY + " must be between PT0S and PT30S");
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
     * Calculates a bounded, randomised exponential backoff. The delay is
     * uniformly sampled from half to all of the nominal exponential interval.
     *
     * @param attempt completed attempt number, starting at one
     * @return randomised delay before the next attempt
     */
    public Duration delayAfter(int attempt) {
        return delayAfter(attempt, Duration.ZERO);
    }

    /**
     * Calculates jittered backoff while respecting a server's minimum wait.
     * A nonzero Retry-After may extend the jitter window, within the hard cap.
     *
     * @param attempt completed attempt number, starting at one
     * @param minimumDelay server-supplied minimum wait
     * @return randomised delay, never shorter than the minimum
     * @throws IllegalArgumentException if the minimum exceeds the retry bound
     */
    public Duration delayAfter(int attempt, Duration minimumDelay) {
        DataValues.requireRange(attempt, 1, maxAttempts, "attempt");
        Objects.requireNonNull(minimumDelay, "minimumDelay");
        if (minimumDelay.isNegative() || minimumDelay.compareTo(MAX_DELAY) > 0) {
            throw new IllegalArgumentException("Retry-After exceeds the permitted delay range");
        }
        var nominal = initialDelay.multipliedBy(1L << (attempt - 1));
        if (nominal.compareTo(MAX_DELAY) > 0) {
            nominal = MAX_DELAY;
        }
        var lower = Math.max(nominal.toNanos() / 2, minimumDelay.toNanos());
        var upper = Math.min(MAX_DELAY.toNanos(), nominal.plus(minimumDelay).toNanos());
        return Duration.ofNanos(lower == upper ? lower
                : ThreadLocalRandom.current().nextLong(lower, upper + 1));
    }
}
