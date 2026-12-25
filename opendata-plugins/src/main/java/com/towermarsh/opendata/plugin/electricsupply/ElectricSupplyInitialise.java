/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import com.towermarsh.opendata.plugin.electricsupply.extract.ElectricSupplyExtract;
import com.towermarsh.opendata.plugin.electricsupply.load.ElectricSupplyLoad;
import com.towermarsh.opendata.plugin.electricsupply.transform.ElectricSupplyTransform;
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
public final class ElectricSupplyInitialise {

    /** Logger for electricity generation mix initialise diagnostics. */
    private static final Logger LOGGER = Logger.getLogger(ElectricSupplyInitialise.class.getName());

    /** Validated NESO configuration for the pipeline. */
    private final NesoSettings settings;
    /** Stage downloading source resources. */
    private final ElectricSupplyExtract extractor;
    /** Stage converting source rows to validated observations. */
    private final ElectricSupplyTransform transformer;
    /** Stage persisting validated observations. */
    private final ElectricSupplyLoad loader;
    /** Stage cleaning up working files and reporting completion. */
    private final ElectricSupplyFinalise finaliser;

    /**
     * Creates the initialise step.
     *
     * @param settings validated plugin settings
     */
    public ElectricSupplyInitialise(NesoSettings settings) {
        this(settings, new ElectricSupplyExtract(), new ElectricSupplyTransform(), new ElectricSupplyLoad(), new ElectricSupplyFinalise());
    }

    /**
     * Creates a electric supply initialise instance.
     *
     * @param settings settings
     * @param extractor extractor
     * @param transformer transformer
     * @param loader loader
     * @param finaliser finaliser
     */
    ElectricSupplyInitialise(
            NesoSettings settings,
            ElectricSupplyExtract extractor,
            ElectricSupplyTransform transformer,
            ElectricSupplyLoad loader,
            ElectricSupplyFinalise finaliser) {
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
        LOGGER.log(Level.INFO, () -> "electric-supply initialise: starting pipeline (dryRun=%s, %s to %s)"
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
