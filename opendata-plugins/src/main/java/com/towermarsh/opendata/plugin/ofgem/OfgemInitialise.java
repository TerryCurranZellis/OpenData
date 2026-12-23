/* Copyright © 2026 Terry Curran; SPDX-License-Identifier: Apache-2.0 */
package com.towermarsh.opendata.plugin.ofgem;

import com.towermarsh.opendata.transport.ResolvedDownload;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.ofgem.extract.OfgemWorkbookDownloader;
import com.towermarsh.opendata.plugin.ofgem.load.OfgemLoad;
import com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor;

import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemWorkbookDataValidator;
import java.util.Objects;

/**
 * Sets up Ofgem configuration and controls the complete plugin flow.
 * @author Terry Curran
 * @version 4.6.0
 */
public final class OfgemInitialise {
    /** Validated Ofgem price-cap source configuration. */
    private final OfgemConfiguration configuration;
    /** Stage discovering and downloading the current workbook. */
    private final OfgemWorkbookDownloader extract;
    /** Stage extracting typed price-cap observations from the workbook. */
    private final OfgemPriceCapWorkbookExtractor transform;
    /** Validator checking extracted workbook data before persistence. */
    private final OfgemWorkbookDataValidator validator;
    /** Stage persisting validated price-cap data. */
    private final OfgemLoad load;
    /** Stage archiving successfully processed workbooks. */
    private final OfgemFinalise finalise;

    /**
     * Creates the configured Ofgem pipeline components.
     *
     * @param configuration validated price-cap source configuration
     */
    public OfgemInitialise( OfgemConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.extract = new OfgemWorkbookDownloader(configuration);
        this.transform = new OfgemPriceCapWorkbookExtractor();
        this.validator = new OfgemWorkbookDataValidator();
        this.load = new OfgemLoad();
        this.finalise = new OfgemFinalise(extract);
    }

    /**
     * Downloads, parses, validates and loads one price-cap workbook.
     *
     * @param context plugin execution context and database access
     * @return observed and persisted row counts
     * @throws Exception if any pipeline or finalisation step fails
     */
    public PluginMetrics execute( PluginExecutionContext context) throws Exception {
        Objects.requireNonNull(context, "context");
        ResolvedDownload download = null;
        OfgemPriceCapWorkbookData records = null;
        var metrics = PluginMetrics.ZERO;
        try {
            download = extract.download(context.htmlDiscovery());
            records = validator.validate(transform.extract(context.excelParser(), download.localFile()));
            metrics = load.load(context, download, records);
            return metrics;
        } finally {
            finalise.complete(context, download, records, metrics);
        }
    }

    /**
     * Returns the price-cap configuration used by this pipeline.
     *
     * @return validated Ofgem configuration
     */
    public OfgemConfiguration configuration() { return configuration; }
}
