/* 
 * Copyright © 2026 Terry Curran; S
 * PDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.openmeteo.extract.OpenMeteoExtract;
import com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoTransform;
import com.towermarsh.opendata.plugin.openmeteo.transform.DailyWeatherRecord;
import com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoLoad;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.transport.HttpTransport;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Sets up Open-Meteo configuration and controls the plugin flow.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class OpenMeteoInitialise {

    /** Validated Open-Meteo location and extraction settings. */
    private final OpenMeteoConfiguration configuration;
    /** Stage downloading the configured weather API response. */
    private final OpenMeteoExtract extract;
    /** Stage validating and converting weather responses to daily observations. */
    private final OpenMeteoTransform transform;
    /** Stage persisting validated weather records. */
    private final OpenMeteoLoad load = new OpenMeteoLoad();
    /** Stage reporting final execution metrics. */
    private final OpenMeteoFinalise finalise = new OpenMeteoFinalise();

    /**
     * Instantiate
     *
     * @param configuration configuration
     */
    public OpenMeteoInitialise(OpenMeteoConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.extract = new OpenMeteoExtract(configuration);
        this.transform = new OpenMeteoTransform(configuration);
    }

    /**
     * execute the plugin
     *
     * @param context context
     * @return the execute result
     * @throws Exception if the operation fails
     */
    public PluginMetrics execute(PluginExecutionContext context) throws Exception {
        var metrics = PluginMetrics.ZERO;
        try {
            var records = transform.transform(context.jsonParser(), extract.extract(context.httpTransport()));
            metrics = load.load(configuration, records, context);
            return metrics;
        } finally {
            finalise.complete(metrics);
        }
    }

    /**
     * execute the plugin step
     *
     * @param parser framework JSON service
     * @param transport shared HTTP transport
     * @param start start
     * @param end end
     * @return the execute result
     * @throws Exception if the operation fails
     */
    public List<DailyWeatherRecord> execute(JsonParserService parser, HttpTransport transport,
            LocalDate start, LocalDate end) throws Exception {
        return transform.transform(parser, extract.extract(transport, start, end));
    }

    /**
     * Get the configuration
     *
     * @return the configuration
     */
    public OpenMeteoConfiguration configuration() {
        return configuration;
    }
}
