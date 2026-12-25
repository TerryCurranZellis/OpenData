/* 
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo.load;

import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import com.towermarsh.opendata.plugin.openmeteo.transform.DailyWeatherRecord;
import java.util.List;
import java.util.Objects;

/**
 * Loads transformed Open-Meteo records into the database.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OpenMeteoLoad {

    /** Creates the load stage for daily weather observations. */
    public OpenMeteoLoad() {
    }

    /**
     * Persists daily weather observations or counts them without writes in dry-run mode.
     *
     * @param configuration validated location and database settings
     * @param records transformed daily observations
     * @param context plugin execution context
     * @return read, inserted, updated and skipped row counts
     */
    public PluginMetrics load(
            OpenMeteoConfiguration configuration,
            List<DailyWeatherRecord> records,
            PluginExecutionContext context) {
        Objects.requireNonNull(records, "records");
        var read = records.size();
        if (context.dryRun()) {
            return new PluginMetrics(read, 0, 0, read);
        }
        var result = new OpenMeteoRepository(context.database())
                .save(configuration, records, context.runId());
        return result.toMetrics(read);
    }
}
