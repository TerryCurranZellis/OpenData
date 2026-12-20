/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import com.towermarsh.opendata.plugin.PluginMetrics;

/**
 * Provider persistence counts, independent of the number of records read.
 *
 * @param inserted inserted records
 * @param updated updated records
 * @param skipped skipped records
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.1
 */
public record PersistenceResult(
        long inserted,
        long updated,
        long skipped) {

    /**
     * Validates persistence counts.
     *
     * @param inserted inserted records
     * @param updated updated records
     * @param skipped skipped records
     */
    public PersistenceResult {
        if (inserted < 0 || updated < 0 || skipped < 0) {
            throw new IllegalArgumentException("Persistence counts must not be negative");
        }
    }

    /**
     * Creates execution metrics using the caller's actual read count.
     *
     * @param read records read by the provider
     * @return execution metrics
     */
    public PluginMetrics toMetrics(long read) {
        return new PluginMetrics(read, inserted, updated, skipped);
    }
}
