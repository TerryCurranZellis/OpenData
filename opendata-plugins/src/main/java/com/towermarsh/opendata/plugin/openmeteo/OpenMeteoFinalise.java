/* 
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Performs Open-Meteo cleanup and final phase reporting.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OpenMeteoFinalise {

    /** Creates the finalisation stage for daily weather imports. */
    public OpenMeteoFinalise() {
    }

    /** Logger for final daily weather ingestion metrics. */
    protected static final Logger LOGGER = Logger.getLogger(OpenMeteoFinalise.class.getName());

    /**
     * Reports the final weather ingestion counts.
     *
     * @param metrics execution row counts
     */
    public void complete(PluginMetrics metrics) {
        LOGGER.log(Level.INFO, "OpenMeteo finalise complete; read={0}, inserted={1}, updated={2}, skipped={3}",
                new Object[]{formatInteger(metrics.read()), formatInteger(metrics.inserted()),
                    formatInteger(metrics.updated()), formatInteger(metrics.skipped())});
    }
}
