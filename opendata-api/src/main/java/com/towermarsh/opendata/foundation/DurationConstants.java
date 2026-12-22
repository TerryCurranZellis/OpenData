/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.time.Duration;

/**
 * Shared immutable elapsed-duration values used by OpenData.
 * <p>
 * These constants represent fixed intervals, not application policy.
 * Domain-specific defaults remain owned by their respective components. Use
 * {@link Duration#ZERO} for zero and duration factories for dynamic values.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class DurationConstants {

    /**
     * One second.
     */
    public static final Duration ONE_SECOND = Duration.ofSeconds(1);

    /**
     * Twenty seconds.
     */
    public static final Duration TWENTY_SECONDS = Duration.ofSeconds(20);

    /**
     * Thirty seconds.
     */
    public static final Duration THIRTY_SECONDS = Duration.ofSeconds(30);

    /**
     * One minute.
     */
    public static final Duration ONE_MINUTE = Duration.ofMinutes(1);

    /**
     * Two minutes.
     */
    public static final Duration TWO_MINUTES = Duration.ofMinutes(2);

    /**
     * Three minutes.
     */
    public static final Duration THREE_MINUTES = Duration.ofMinutes(3);

    /**
     * Prevents instantiation of this utility class.
     */
    private DurationConstants() {
        // Utility class.
    }
}
