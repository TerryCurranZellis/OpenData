/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Finalise step: removes downloaded working files and reports run statistics.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricDemandFinalise {

    /**
     * Creates the finalisation step for cleaning up working files and reporting metrics.
     */
    public ElectricDemandFinalise() {
    }

    /** Logger for electricity demand finalise diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricDemandFinalise.class.getName());

    /**
     * Cleans up and reports.
     *
     * @param extraction extraction to clean up
     * @param metrics load metrics
     * @param dryRun whether this was a dry run
     * @param completed whether all previous steps completed
     */
    public void finalise(
            NesoExtraction extraction,
            PluginMetrics metrics,
            boolean dryRun,
            boolean completed) {
        Objects.requireNonNull(extraction, "extraction");
        Objects.requireNonNull(metrics, "metrics");
        extraction.cleanUp();
        LOGGER.log(Level.INFO, () -> "electric-demand finalise: completed=%s, dryRun=%s, read=%s, inserted=%s, updated=%s, skipped=%s"
                .formatted(completed, dryRun, formatInteger(metrics.read()), formatInteger(metrics.inserted()),
                        formatInteger(metrics.updated()), formatInteger(metrics.skipped())));
    }
}
