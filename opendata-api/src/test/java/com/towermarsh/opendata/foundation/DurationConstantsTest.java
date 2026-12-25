/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * Verifies the fixed elapsed-duration values and their existing API defaults.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class DurationConstantsTest {

    /**
     * Compares every shared constant against an independent expected duration.
     */
    @Test
    void preservesFixedIntervals() {
        assertEquals(Duration.ofSeconds(1), DurationConstants.ONE_SECOND);
        assertEquals(Duration.ofSeconds(20), DurationConstants.TWENTY_SECONDS);
        assertEquals(Duration.ofSeconds(30), DurationConstants.THIRTY_SECONDS);
        assertEquals(Duration.ofMinutes(1), DurationConstants.ONE_MINUTE);
        assertEquals(Duration.ofMinutes(2), DurationConstants.TWO_MINUTES);
        assertEquals(Duration.ofMinutes(3), DurationConstants.THREE_MINUTES);
    }

    /**
     * Verifies retry policy defaults remain unchanged.
     */
    @Test
    void preservesRetryPolicyDefaults() {
        assertEquals(Duration.ofSeconds(1), HttpRetryPolicy.defaults().initialDelay());
        assertEquals(Duration.ofSeconds(30), HttpRetryPolicy.MAX_DELAY);
        assertEquals(6, HttpRetryPolicy.defaults().maxAttempts());
    }
}
