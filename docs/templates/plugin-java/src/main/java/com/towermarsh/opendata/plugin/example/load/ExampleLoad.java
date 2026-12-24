/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.load;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.example.transform.ExampleRecord;
import java.util.List;
import java.util.Objects;

/**
 * Applies dry-run policy and delegates write mode to the repository loader.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleLoad {

    /** Creates the dry-run-aware load stage. */
    public ExampleLoad() {
    }

    /**
     * Load.
     *
     * @param records input records
     * @param context input context
     * @return result of load
     */
    public PluginMetrics load(
            List<ExampleRecord> records,
            PluginExecutionContext context) {
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(context, "context");

        if (context.dryRun()) {
            return new PluginMetrics(
                    records.size(), 0, 0, records.size());
        }

        var result = new ExampleLoader(context.database())
                .load(records, context.runId());
        return new PluginMetrics(
                records.size(),
                result.inserted(),
                result.updated(),
                result.skipped());
    }
}
