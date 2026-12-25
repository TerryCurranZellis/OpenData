/* 
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0 
 * 
 */
package com.towermarsh.opendata.plugin.octopus.load;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.octopus.OctopusConfiguration;
import com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Load the octopus data
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public class OctopusLoad {

    /** Creates the statement persistence stage. */
    public OctopusLoad() {
    }

    /** Logger for statement load and dry-run metrics. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusLoad.class.getName());

    /**
     * Load the data
     *
     * @param result load results
     * @param configuration configuration for the loader
     * @param context current context
     * @return metrics for the load
     */
    public PluginMetrics load(
            OctopusParseResult result,
            OctopusConfiguration configuration,
            PluginExecutionContext context) {
        Objects.requireNonNull(result);
        Objects.requireNonNull(configuration);
        Objects.requireNonNull(context);
        if (context.dryRun()) {
            LOGGER.log(Level.INFO, ()
                    -> {
                return "Octopus load (dry run): files=%s, records=%s"
                        .formatted(formatInteger(result.statements().size()), formatInteger(result.totalRecords()));
            });
            return new PluginMetrics(result.totalRecords(), 0, 0, result.totalRecords());
        }
        if (result.statements().isEmpty()) {
            return PluginMetrics.ZERO;
        }
        var saved = new OctopusPersistenceRepository(context.database()).save(result, context.runId());
        return saved.toMetrics(result.totalRecords());
    }
}
