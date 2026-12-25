/* 
 * Copyright © 2026 Terry Curran; 
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.openmeteo.transform.DailyWeatherRecord;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.transport.HttpTransport;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Open-Meteo plugin entry point delegates flow control to Initialise.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OpenMeteoPlugin implements OpenDataPlugin {

    /** Stable plugin identifier used by configuration and execution. */
    public static final String PLUGIN_ID = "openmeteo";
    /** Configured entry point coordinating the weather pipeline. */
    private final OpenMeteoInitialise initialise;

    /**
     * Open the plugin
     *
     * @param definition definition
     */
    public OpenMeteoPlugin(PluginDefinition definition) {
        this(OpenMeteoConfiguration.from(definition));
    }

    /**
     * Creates the weather plugin from validated settings.
     *
     * @param configuration typed Open-Meteo configuration
     */
    public OpenMeteoPlugin(OpenMeteoConfiguration configuration) {
        this.initialise = new OpenMeteoInitialise(configuration);
    }

    /**
     * execute the plugin
     *
     * @param context context
     * @return the execute result
     * @throws Exception if the operation fails
     */
    @Override
    public PluginMetrics execute(PluginExecutionContext context) throws Exception {
        return initialise.execute(Objects.requireNonNull(context, "context"));
    }

    /**
     * Execute the plugin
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
        return initialise.execute(parser, transport, start, end);
    }

    /**
     * Returns the validated configuration used by this weather plugin.
     *
     * @return current Open-Meteo configuration
     */
    public OpenMeteoConfiguration configuration() {
        return initialise.configuration();
    }

    /**
     * Validates a proposed configuration without creating pipeline resources,
     * opening connections or executing ETL.
     *
     * @param definition proposed resolved plugin definition
     * @since 4.5.0
     */
    public static void validateConfiguration(PluginDefinition definition) {
        OpenMeteoConfiguration.from(definition);
    }
}
