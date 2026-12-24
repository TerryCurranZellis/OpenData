/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.util.List;
import java.util.Objects;

/**
 * Compact example of the current executable plugin contract.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExamplePlugin implements OpenDataPlugin {

    /** Stable plugin registration identifier. */
    public static final String PLUGIN_ID = "example";

    /** Validated source settings. */
    private final ExamplePluginConfiguration configuration;
    /** Acquisition stage using injected transport. */
    private final ExampleSourceClient sourceClient;
    /** Synthetic record mapping stage. */
    private final ExampleTransformer transformer;

    /**
     * Creates a plugin using its registered definition.
     * @param definition resolved definition
     */
    public ExamplePlugin(PluginDefinition definition) {
        this(
                ExamplePluginConfiguration.from(definition),
                new ExampleSourceClient(),
                new ExampleTransformer());
    }

    /**
     * Creates a plugin with its task-confined stage objects.
     *
     * @param configuration configuration
     * @param sourceClient source client
     * @param transformer transformer
     */
    ExamplePlugin(
            ExamplePluginConfiguration configuration,
            ExampleSourceClient sourceClient,
            ExampleTransformer transformer) {
        this.configuration = Objects.requireNonNull(
                configuration, "configuration");
        this.sourceClient = Objects.requireNonNull(
                sourceClient, "sourceClient");
        this.transformer = Objects.requireNonNull(
                transformer, "transformer");
    }

    /**
     * {@inheritDoc}
     *
     * @param context execution context supplying shared services and dry-run policy
     * @return actual read, inserted, updated and skipped counts
     * @throws Exception if execute fails
     */
    @Override
    public PluginMetrics execute(PluginExecutionContext context)
            throws Exception {
        Objects.requireNonNull(context, "context");
        String payload = sourceClient.download(configuration, context.httpTransport());
        List<ExampleRecord> records =
                transformer.transform(payload);

        if (context.dryRun()) {
            return new PluginMetrics(
                    records.size(), 0, 0, records.size());
        }

        var result = new ExampleRepository(context.database())
                .save(records, context.runId());
        return new PluginMetrics(
                records.size(),
                result.inserted(),
                result.updated(),
                result.skipped());
    }
}
