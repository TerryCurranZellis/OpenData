/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.extract;

import com.towermarsh.opendata.plugin.electric.NesoCsv;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoResourceDownloader;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.transport.HttpTransport;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Extract step: finds the NESO historic demand CSV resources (resource names
 * containing a year inside the configured date range) in the NESO catalogue and
 * downloads them to a temporary working directory.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricDemandExtract {

    /**
     * Creates the extraction step for downloading NESO electricity demand resources.
     */
    public ElectricDemandExtract() {
    }

    /** Logger for electricity demand extract diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricDemandExtract.class.getName());

    /**
     * Downloads the matching resources.
     *
     * @param jsonParser framework JSON service
     * @param transport shared HTTP transport
     * @param settings NESO settings
     * @return downloaded files
     * @throws IOException on catalogue, download or file failure
     * @throws InterruptedException when interrupted
     */
    public NesoExtraction extract(JsonParserService jsonParser, HttpTransport transport, NesoSettings settings)
            throws IOException, InterruptedException {
        return NesoResourceDownloader.download(jsonParser, transport, settings, "electric-demand",
                name -> NesoCsv.includesYear(name, settings.startDate(), settings.endDate()), LOGGER);
    }
}
