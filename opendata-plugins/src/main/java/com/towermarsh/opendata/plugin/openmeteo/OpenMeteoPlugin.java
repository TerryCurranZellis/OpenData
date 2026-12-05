/* 
 * Copyright © 2026 Terry Curran; 
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.openmeteo.initialise.OpenMeteoConfiguration;
import com.towermarsh.opendata.plugin.openmeteo.initialise.OpenMeteoInitialise;
import com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Open-Meteo plugin entry point delegates flow control to Initialise.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public class OpenMeteoPlugin implements OpenDataPlugin {

    public static final String PLUGIN_ID = "openmeteo";
    private final OpenMeteoInitialise initialise;

    /**
     * Open the plugin
     *
     * @param definition definition
     */
    public OpenMeteoPlugin(final PluginDefinition definition) {
        this(OpenMeteoConfiguration.from(definition));
    }

    /**
     *
     * @param configuration configuration
     */
    public OpenMeteoPlugin(final OpenMeteoConfiguration configuration) {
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
    public PluginMetrics execute(final PluginExecutionContext context) throws Exception {
        return initialise.execute(Objects.requireNonNull(context, "context"));
    }

    /**
     * Execute the plugin
     *
     * @param start start
     * @param end end
     * @return the execute result
     * @throws Exception if the operation fails
     */
    public List<DailyWeatherRecord> execute(final LocalDate start, final LocalDate end) throws Exception {
        return initialise.execute(start, end);
    }

    /**
     *
     * @return the configuration result
     */
    public OpenMeteoConfiguration configuration() {
        return initialise.configuration();
    }
}
