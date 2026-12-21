/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.PersistenceResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.towermarsh.opendata.plugin.PluginMetrics;
import org.junit.jupiter.api.Test;

/**
 * Verifies common provider persistence counts and execution metrics.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
class PersistenceResultTest {

    /**
     * Retains the actual read count rather than deriving it from writes.
     */
    @Test
    void convertsCountsToMetrics() {
        var result = new PersistenceResult(2, 3, 4);
        assertEquals(new PluginMetrics(12, 2, 3, 4), result.toMetrics(12));
        assertEquals(PluginMetrics.ZERO, new PersistenceResult(0, 0, 0).toMetrics(0));
    }

    /**
     * Rejects negative persistence and read counts.
     */
    @Test
    void rejectsNegativeCounts() {
        assertThrows(IllegalArgumentException.class, () -> new PersistenceResult(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PersistenceResult(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new PersistenceResult(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new PersistenceResult(0, 0, 0).toMetrics(-1));
    }

    /**
     * Keeps counts as independent long values without summation or narrowing.
     */
    @Test
    void preservesLargeCounts() {
        var result = new PersistenceResult(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE);
        assertEquals(new PluginMetrics(Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE),
                result.toMetrics(Long.MAX_VALUE));
    }
}
