/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.transport.ResolvedDownload;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.example.transform.ExampleRecord;
import com.towermarsh.opendata.foundation.NumberFormatter;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Performs non-destructive final reporting for the example template.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleFinalise {

    /** Creates the non-destructive reporting stage. */
    public ExampleFinalise() {
    }

    /** Class-owned JUL logger. */
    private static final Logger LOGGER = Logger.getLogger(
            ExampleFinalise.class.getName());

    /**
     * Complete.
     *
     * @param context input context
     * @param source input source
     * @param records input records
     * @param metrics input metrics
     * @param completed input completed
     */
    public void complete(
            PluginExecutionContext context,
            ResolvedDownload source,
            List<ExampleRecord> records,
            PluginMetrics metrics,
            boolean completed) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(metrics, "metrics");

        LOGGER.log(Level.INFO,
                "Example finalise: completed={0}, source={1}, records={2}, "
                + "read={3}, inserted={4}, updated={5}, skipped={6}",
                new Object[]{
                    completed,
                    source == null ? "<none>" : source.localFile(),
                    NumberFormatter.formatInteger(records.size()),
                    NumberFormatter.formatInteger(metrics.read()),
                    NumberFormatter.formatInteger(metrics.inserted()),
                    NumberFormatter.formatInteger(metrics.updated()),
                    NumberFormatter.formatInteger(metrics.skipped())
                });

        // Add archive or cleanup only after its transaction and failure
        // semantics have been explicitly designed and tested.
    }
}
