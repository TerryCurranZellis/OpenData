/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Regression coverage for PluginMetrics.
 * @author Terry Curran
 * @version 4.5.0
 */
class PluginMetricsTest {
    /** Checks independent counts and rejection of each negative count. */
    @Test
    void validatesCounts() {
        assertEquals(new PluginMetrics(0, 0, 0, 0), PluginMetrics.ZERO);
        var metrics = new PluginMetrics(10, 2, 3, 4);
        assertEquals(10L, metrics.read());
        assertEquals(2L, metrics.inserted());
        assertEquals(3L, metrics.updated());
        assertEquals(4L, metrics.skipped());
        assertThrows(IllegalArgumentException.class, () -> new PluginMetrics(-1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PluginMetrics(0, -1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PluginMetrics(0, 0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new PluginMetrics(0, 0, 0, -1));
    }
}
