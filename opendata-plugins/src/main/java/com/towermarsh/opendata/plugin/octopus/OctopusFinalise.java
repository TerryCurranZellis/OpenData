/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement;
import com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult;
import java.io.IOException;
import com.towermarsh.opendata.foundation.FileOperations;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Archives successfully loaded source statements and reports batch statistics.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OctopusFinalise {

    protected static final Logger LOGGER = Logger.getLogger(OctopusFinalise.class.getName());

    /**
     *
     * @param configuration configuration
     * @param statements statements
     * @param parseResult parseResult
     * @param metrics metrics
     * @param dryRun dryRun
     * @param completed completed
     */
    public void finalise(
            OctopusConfiguration configuration,
            List<ExtractedOctopusStatement> statements,
            OctopusParseResult parseResult,
            PluginMetrics metrics,
            boolean dryRun,
            boolean completed) {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(statements, "statements");
        Objects.requireNonNull(parseResult, "parseResult");
        Objects.requireNonNull(metrics, "metrics");
        LOGGER.log(Level.INFO, () -> "Octopus finalise: files=%s, electricity=%s, gas=%s, inserted=%s, updated=%s, skipped=%s"
                .formatted(formatInteger(statements.size()), formatInteger(parseResult.electricityRecords().size()),
                        formatInteger(parseResult.gasRecords().size()), formatInteger(metrics.inserted()),
                        formatInteger(metrics.updated()), formatInteger(metrics.skipped())));
        if (dryRun || !completed || statements.isEmpty()) {
            return;
        }
        try {
            FileOperations.moveAll(configuration.archiveDirectory(), statements,
                    ExtractedOctopusStatement::path, ExtractedOctopusStatement::fileName);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Octopus records were committed but one or more source files could not be archived", exception);
        }
    }
}
