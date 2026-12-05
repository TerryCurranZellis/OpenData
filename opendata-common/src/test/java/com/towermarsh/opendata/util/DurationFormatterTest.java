/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import com.towermarsh.opendata.foundation.DurationFormatter;

/** Tests shared elapsed-duration formatting. @version 4.4.0
 * @author Terry Curran
 */
class DurationFormatterTest {

    /**
     * Verifies that the implementation formats zero and sub hour durations.
     */
    @Test
    void formatsZeroAndSubHourDurations() {
        assertEquals("00:00:00", DurationFormatter.formatElapsed(Duration.ZERO));
        assertEquals("00:02:03", DurationFormatter.formatElapsed(Duration.ofSeconds(123)));
    }

    /**
     * Verifies that the implementation preserves total hours beyond one day.
     */
    @Test
    void preservesTotalHoursBeyondOneDay() {
        assertEquals("49:02:03", DurationFormatter.formatElapsed(Duration.ofHours(49).plusMinutes(2).plusSeconds(3)));
    }

    /**
     * Verifies that the implementation rejects negative durations.
     */
    @Test
    void rejectsNegativeDurations() {
        assertThrows(IllegalArgumentException.class,
                () -> DurationFormatter.formatElapsed(Duration.ofSeconds(-1)));
    }
}
