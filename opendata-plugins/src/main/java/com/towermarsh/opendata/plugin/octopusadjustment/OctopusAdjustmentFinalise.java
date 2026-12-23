/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment;
import com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult;
import java.io.IOException;
import com.towermarsh.opendata.foundation.FileOperations;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reports adjustment results and archives committed source PDFs.
 *
 * <p>
 * Archiving occurs only after a successful write-mode load. Archive failure is
 * reported as a warning and does not misrepresent an already committed SQL
 * transaction as rolled back.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public class OctopusAdjustmentFinalise {

    /** Creates the finalisation stage for adjustment runs. */
    public OctopusAdjustmentFinalise() {
    }

    /** Logger for adjustment completion metrics and finalisation diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(OctopusAdjustmentFinalise.class.getName());

    /**
     * Finalises one adjustment run.
     *
     * @param configuration typed configuration
     * @param sources extracted sources
     * @param parseResult transformed result
     * @param metrics load metrics
     * @param dryRun whether the run is a dry run
     * @param completed whether load completed successfully
     * @since 3.1.0
     */
    public void finalise(
            OctopusAdjustmentConfiguration configuration,
            List<ExtractedOctopusAdjustment> sources,
            OctopusAdjustmentParseResult parseResult,
            PluginMetrics metrics,
            boolean dryRun,
            boolean completed) {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(parseResult, "parseResult");
        Objects.requireNonNull(metrics, "metrics");

        LOGGER.log(Level.INFO, () -> "Octopus adjustment finalise: files=%s, electricity=%s, gas=%s, inserted=%s, updated=%s, skipped=%s"
                .formatted(
                        formatInteger(sources.size()),
                        formatInteger(parseResult.electricityRecords().size()),
                        formatInteger(parseResult.gasRecords().size()),
                        formatInteger(metrics.inserted()),
                        formatInteger(metrics.updated()),
                        formatInteger(metrics.skipped())));

        if (dryRun || !completed || sources.isEmpty()) {
            return;
        }

        try {
            FileOperations.moveAll(configuration.archiveDirectory(), sources,
                    ExtractedOctopusAdjustment::path, ExtractedOctopusAdjustment::fileName);
        } catch (IOException exception) {
            LOGGER.log(
                    Level.WARNING,
                    "Octopus adjustment records were committed but one or more source files could not be archived",
                    exception);
        }
    }
}
