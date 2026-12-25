/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.load;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration;
import com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Load boundary for Octopus adjustment records.
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public class OctopusAdjustmentLoad {

    /** Creates the adjustment persistence stage. */
    public OctopusAdjustmentLoad() {
    }

    /** Logger for adjustment persistence and dry-run metrics. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusAdjustmentLoad.class.getName());

    /**
     * Persists adjustment data, or reports it without writes in dry-run mode.
     *
     * @param result transformed adjustment batch
     * @param configuration typed configuration
     * @param context execution context
     * @return plugin metrics
     * @since 3.1.0
     */
    public PluginMetrics load(
            OctopusAdjustmentParseResult result,
            OctopusAdjustmentConfiguration configuration,
            PluginExecutionContext context) {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(context, "context");

        if (context.dryRun()) {
            LOGGER.log(Level.INFO, () -> "Octopus adjustment load (dry run): files=%s, records=%s"
                    .formatted(formatInteger(result.sources().size()), formatInteger(result.totalRecords())));
            return new PluginMetrics(
                    result.totalRecords(),
                    0,
                    0,
                    result.totalRecords());
        }

        if (result.sources().isEmpty()) {
            return PluginMetrics.ZERO;
        }

        var saved = new OctopusAdjustmentPersistenceRepository(context.database())
                .save(result, context.runId());
        return saved.toMetrics(result.totalRecords());
    }
}
