/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.extract;

import com.towermarsh.opendata.plugin.neso.NesoCsv;
import com.towermarsh.opendata.plugin.neso.NesoExtraction;
import com.towermarsh.opendata.plugin.neso.NesoResourceDownloader;
import com.towermarsh.opendata.plugin.neso.NesoSettings;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Extract step: finds the NESO historic demand CSV resources (resource names
 * containing a year inside the configured date range) in the NESO catalogue and
 * downloads them to a temporary working directory.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public class ElectricDemandExtract {

    private static final Logger LOG = Logger.getLogger(ElectricDemandExtract.class.getName());

    /**
     * Downloads the matching resources.
     *
     * @param settings NESO settings
     * @return downloaded files
     * @throws IOException on catalogue, download or file failure
     * @throws InterruptedException when interrupted
     */
    public NesoExtraction extract(final NesoSettings settings) throws IOException, InterruptedException {
        return NesoResourceDownloader.download(settings, "electric-demand",
                name -> NesoCsv.includesYear(name, settings.startDate(), settings.endDate()), LOG);
    }
}
