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
 * @version 4.6.0
 */
public final class OpenMeteoExtract {

    /** Component constructing and executing weather API requests. */
    private final OpenMeteoDownloader downloader;

    /**
     * Creates an extractor using the configured weather API settings.
     *
     * @param configuration typed Open-Meteo configuration
     */
    public OpenMeteoExtract(OpenMeteoConfiguration configuration) {
        this.downloader = new OpenMeteoDownloader(Objects.requireNonNull(configuration, "configuration"));
    }

    /**
     * Retrieves the weather response for the configured date range.
     *
     * @param transport shared HTTP transport
     * @return downloaded JSON
     * @throws java.io.IOException if the operation fails
     */
    public String extract(HttpTransport transport) throws IOException {
        return downloader.download(transport);
    }

    /**
     * Retrieves the weather response for an explicit date range.
     *
     * @param transport shared HTTP transport
     * @param start first requested date
     * @param end last requested date
     * @return downloaded JSON response
     * @throws IOException if the operation fails
     */
    public String extract(HttpTransport transport, LocalDate start, LocalDate end) throws IOException {
        return downloader.download(transport, start, end);
    }
}
