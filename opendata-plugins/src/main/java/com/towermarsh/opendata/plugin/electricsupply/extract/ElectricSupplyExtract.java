/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply.extract;

import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoResourceDownloader;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.transport.HttpTransport;
import java.io.IOException;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Extract step: finds the NESO historic generation mix CSV resources (resource
 * names containing the word generation) in the NESO catalogue and downloads
 * them to a temporary working directory.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricSupplyExtract {

    /**
     * Creates the extraction step for downloading NESO electricity generation mix resources.
     */
    public ElectricSupplyExtract() {
    }

    /** Logger for electricity generation mix extract diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricSupplyExtract.class.getName());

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
        return NesoResourceDownloader.download(jsonParser, transport, settings, "electric-supply",
                name -> name.toLowerCase(Locale.ROOT).contains("generation"), LOGGER);
    }
}
