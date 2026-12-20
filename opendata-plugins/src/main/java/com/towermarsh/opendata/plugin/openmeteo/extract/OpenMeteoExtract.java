/* 
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo.extract;

import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import com.towermarsh.opendata.transport.HttpTransport;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Downloads Open-Meteo source data and performs no transformation.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
public final class OpenMeteoExtract {

    private final OpenMeteoDownloader downloader;

    /**
     *
     * @param configuration configuration
     */
    public OpenMeteoExtract( OpenMeteoConfiguration configuration) {
        this.downloader = new OpenMeteoDownloader(Objects.requireNonNull(configuration, "configuration"));
    }

    /**
     *
     * @param transport shared HTTP transport
     * @return downloaded JSON
     * @throws java.io.IOException if the operation fails
     */
    public String extract(HttpTransport transport) throws IOException {
        return downloader.download(transport);
    }

    /**
     *
     * @param transport shared HTTP transport
     * @param start start
     * @param end end
     * @return the extract result
     * @throws IOException if the operation fails
     */
    public String extract(HttpTransport transport, LocalDate start, LocalDate end) throws IOException {
        return downloader.download(transport, start, end);
    }
}
