/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Octopus Energy personal billing import plugin.
 *
 * <p>
 * Parses Octopus Energy statement PDF files and persists electricity and gas
 * billing records into the OpenData database schema.
 *
 * <p>
 * The plugin follows the five-step ETL pipeline defined by the OpenData
 * framework:
 * <ol>
 * <li><b>Initialise</b> ({@link OctopusInitialise}) – loads configuration and
 * orchestrates the remaining steps.</li>
 * <li><b>Extract</b> – discovers and makes PDF files available in the input
 * directory (placeholder: currently lists existing files).</li>
 * <li><b>Transform</b> – parses PDF text into structured
 * {@link com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord}
 * and
 * {@link com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord}
 * instances.</li>
 * <li><b>Load</b> – persists records to the database; passes through on a dry
 * run (placeholder: database write pending).</li>
 * <li><b>Finalise</b> – archives processed files and reports statistics
 * (placeholder: archiving pending).</li>
 * </ol>
 *
 * <p>
 * Phase failures are normalised by the framework PluginExceptionHandler.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class OctopusPlugin implements OpenDataPlugin {

    /**
     * Stable plugin identifier used in configuration and CLI selection.
     */
    public static final String PLUGIN_ID = "octopus";

    /** Logger for Octopus plugin execution diagnostics. */
    private static final Logger LOGGER = Logger.getLogger(OctopusPlugin.class.getName());

    /** Typed configuration for this plugin instance. */
    private final OctopusConfiguration configuration;
    /** Configured entry point controlling the statement pipeline. */
    private final OctopusInitialise initialise;

    /**
     * Creates the Octopus plugin from a resolved plugin definition.
     *
     * @param definition resolved plugin definition
     */
    public OctopusPlugin(PluginDefinition definition) {
        this(OctopusConfiguration.from(definition));
    }

    /**
     * Creates the Octopus plugin from typed configuration.
     *
     * @param configuration typed Octopus configuration
     */
    public OctopusPlugin(OctopusConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.initialise = new OctopusInitialise(configuration);
    }

    /**
     * Executes the complete Octopus ETL pipeline for one plugin task.
     *
     * @param context plugin execution context
     * @return plugin metrics summarising the run
     * @throws Exception if a pipeline phase fails
     */
    @Override
    public PluginMetrics execute(PluginExecutionContext context) throws Exception {
        Objects.requireNonNull(context, "context");
        LOGGER.log(Level.INFO, () -> "OctopusPlugin.execute starting (runId=%s, dryRun=%s)"
                .formatted(context.runId(), context.dryRun()));

        var metrics = initialise.execute(context);

        LOGGER.log(Level.INFO, () -> "OctopusPlugin.execute complete: read=%s inserted=%s updated=%s skipped=%s"
                .formatted(formatInteger(metrics.read()), formatInteger(metrics.inserted()),
                        formatInteger(metrics.updated()), formatInteger(metrics.skipped())));

        return metrics;
    }

    /**
     * Returns the typed Octopus configuration.
     *
     * @return typed Octopus configuration
     */
    public OctopusConfiguration configuration() {
        return configuration;
    }

    /**
     * Validates a proposed configuration without creating pipeline resources,
     * opening connections or executing ETL.
     *
     * @param definition proposed resolved plugin definition
     * @since 4.5.0
     */
    public static void validateConfiguration(PluginDefinition definition) {
        OctopusConfiguration.from(definition);
    }
}
