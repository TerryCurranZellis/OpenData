/* 
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo.extract;

import com.towermarsh.opendata.plugin.openmeteo.initialise.OpenMeteoConfiguration;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Downloads Open-Meteo source data and performs no transformation.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public final class OpenMeteoExtract {

    private final OpenMeteoDownloader downloader;

    /**
     *
     * @param configuration configuration
     */
    public OpenMeteoExtract(final OpenMeteoConfiguration configuration) {
        this.downloader = new OpenMeteoDownloader(Objects.requireNonNull(configuration, "configuration"));
    }

    /**
     *
     * @return @throws IOException if the operation fails
     * @throws java.io.IOException if the operation fails
     */
    public String extract() throws IOException {
        return downloader.download();
    }

    /**
     *
     * @param start start
     * @param end end
     * @return the extract result
     * @throws IOException if the operation fails
     */
    public String extract(final LocalDate start, final LocalDate end) throws IOException {
        return downloader.download(start, end);
    }
}
