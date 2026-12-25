/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Imports Octopus Energy adjustment bills into adjustment-specific tables.
 *
 * <p>
 * The plugin deliberately keeps recalculated adjustment billing facts separate
 * from ordinary Octopus statement data while reusing the existing public
 * Octopus statement parser and billing model records.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public final class OctopusAdjustmentPlugin implements OpenDataPlugin {

    /**
     * Stable plugin identifier used by configuration and execution.
     */
    public static final String PLUGIN_ID = "octopus-adjustment";

    /** Logger for adjustment plugin execution diagnostics. */
    private static final Logger LOGGER = Logger.getLogger(OctopusAdjustmentPlugin.class.getName());

    /** Typed configuration for the adjustment plugin. */
    private final OctopusAdjustmentConfiguration configuration;
    /** Configured entry point controlling the adjustment pipeline. */
    private final OctopusAdjustmentInitialise initialise;

    /**
     * Creates the plugin from a resolved plugin definition.
     *
     * @param definition resolved plugin definition
     * @since 3.1.0
     */
    public OctopusAdjustmentPlugin(PluginDefinition definition) {
        this(OctopusAdjustmentConfiguration.from(definition));
    }

    /**
     * Creates the plugin from typed configuration.
     *
     * @param configuration typed adjustment configuration
     * @since 3.1.0
     */
    public OctopusAdjustmentPlugin(OctopusAdjustmentConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.initialise = new OctopusAdjustmentInitialise(configuration);
    }

    /**
     * Executes the complete adjustment ETL pipeline.
     *
     * @param context plugin execution context
     * @return run metrics
     * @throws Exception when a pipeline stage fails
     * @since 3.1.0
     */
    @Override
    public PluginMetrics execute(PluginExecutionContext context) throws Exception {
        Objects.requireNonNull(context, "context");
        LOGGER.log(Level.INFO, () -> "OctopusAdjustmentPlugin.execute starting (runId=%s, dryRun=%s)"
                .formatted(context.runId(), context.dryRun()));

        var metrics = initialise.execute(context);

        LOGGER.log(Level.INFO, () -> "OctopusAdjustmentPlugin.execute complete: read=%s inserted=%s updated=%s skipped=%s"
                .formatted(formatInteger(metrics.read()), formatInteger(metrics.inserted()),
                        formatInteger(metrics.updated()), formatInteger(metrics.skipped())));
        return metrics;
    }

    /**
     * Returns the typed configuration used by this plugin instance.
     *
     * @return typed configuration
     * @since 3.1.0
     */
    public OctopusAdjustmentConfiguration configuration() {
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
        OctopusAdjustmentConfiguration.from(definition);
    }
}
