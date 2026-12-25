/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.transport.ResolvedDownload;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.example.extract.ExampleDownloader;
import com.towermarsh.opendata.plugin.example.extract.ExampleExtractor;
import com.towermarsh.opendata.plugin.example.load.ExampleLoad;
import com.towermarsh.opendata.plugin.example.transform.ExampleTransformer;
import com.towermarsh.opendata.plugin.example.transform.ExampleRecord;
import com.towermarsh.opendata.plugin.example.transform.ExampleValidator;
import java.util.List;
import java.util.Objects;

/**
 * Creates stage objects and controls the complete example lifecycle.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleInitialise {

    /** Source acquisition stage. */
    private final ExampleExtractor extract;
    /** Transformation stage. */
    private final ExampleTransformer transform;
    /** Cross-record validator. */
    private final ExampleValidator validator;
    /** Dry-run-aware load stage. */
    private final ExampleLoad load;
    /** Final reporting stage. */
    private final ExampleFinalise finalise;

    /**
     * Creates a example initialise instance.
     *
     * @param configuration configuration
     */
    public ExampleInitialise(ExampleConfiguration configuration) {
        Objects.requireNonNull(configuration, "configuration");
        this.extract = new ExampleExtractor(
                new ExampleDownloader(configuration));
        this.transform = new ExampleTransformer();
        this.validator = new ExampleValidator();
        this.load = new ExampleLoad();
        this.finalise = new ExampleFinalise();
    }

    /**
     * Execute.
     *
     * @param context input context
     * @return result of execute
     * @throws Exception if execute fails
     */
    public PluginMetrics execute(PluginExecutionContext context)
            throws Exception {
        Objects.requireNonNull(context, "context");
        ResolvedDownload source = null;
        List<ExampleRecord> records = List.of();
        PluginMetrics metrics = PluginMetrics.ZERO;
        boolean completed = false;
        try {
            source = extract.extract(context);
            records = validator.validate(transform.transform(source));
            metrics = load.load(records, context);
            completed = true;
            return metrics;
        } finally {
            finalise.complete(
                    context, source, records, metrics, completed);
        }
    }
}
