/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import com.towermarsh.opendata.plugin.electricdemand.extract.ElectricDemandExtract;
import com.towermarsh.opendata.plugin.electricdemand.load.ElectricDemandLoad;
import com.towermarsh.opendata.plugin.electricdemand.transform.ElectricDemandTransform;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Initialise step and pipeline entry point: runs extract, transform, load and
 * finalise in order. Finalise always runs so working files are removed.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ElectricDemandInitialise {

    private static final Logger LOGGER = Logger.getLogger(ElectricDemandInitialise.class.getName());

    private final NesoSettings settings;
    private final ElectricDemandExtract extractor;
    private final ElectricDemandTransform transformer;
    private final ElectricDemandLoad loader;
    private final ElectricDemandFinalise finaliser;

    /**
     * Creates the initialise step.
     *
     * @param settings validated plugin settings
     */
    public ElectricDemandInitialise(NesoSettings settings) {
        this(settings, new ElectricDemandExtract(), new ElectricDemandTransform(), new ElectricDemandLoad(), new ElectricDemandFinalise());
    }

    /**
     * Creates a electric demand initialise instance.
     *
     * @param settings settings
     * @param extractor extractor
     * @param transformer transformer
     * @param loader loader
     * @param finaliser finaliser
     */
    ElectricDemandInitialise(
            NesoSettings settings,
            ElectricDemandExtract extractor,
            ElectricDemandTransform transformer,
            ElectricDemandLoad loader,
            ElectricDemandFinalise finaliser) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.extractor = Objects.requireNonNull(extractor, "extractor");
        this.transformer = Objects.requireNonNull(transformer, "transformer");
        this.loader = Objects.requireNonNull(loader, "loader");
        this.finaliser = Objects.requireNonNull(finaliser, "finaliser");
    }

    /**
     * Executes the pipeline.
     *
     * @param context execution context
     * @return run metrics
     * @throws Exception when a step fails
     */
    public PluginMetrics execute(PluginExecutionContext context) throws Exception {
        Objects.requireNonNull(context, "context");
        LOGGER.log(Level.INFO, () -> "electric-demand initialise: starting pipeline (dryRun=%s, %s to %s)"
                .formatted(context.dryRun(), settings.startDate(), settings.endDate()));
        var extraction = NesoExtraction.empty();
        var metrics = PluginMetrics.ZERO;
        var completed = false;
        try {
            extraction = extractor.extract(context.jsonParser(), context.httpTransport(), settings);
            var records = transformer.transform(context.csvParser(), extraction, settings);
            metrics = loader.load(records, context);
            completed = true;
            return metrics;
        } finally {
            finaliser.finalise(extraction, metrics, context.dryRun(), completed);
        }
    }
}
