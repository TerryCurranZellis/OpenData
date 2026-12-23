/* 
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0 
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration;
import com.towermarsh.opendata.parsing.JsonParserService;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Converts downloaded Open-Meteo JSON into validated database records.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class OpenMeteoTransform {

    /** Validated weather configuration used during response transformation. */
    private final OpenMeteoConfiguration configuration;
    /** Validator checking the structure and consistency of weather responses. */
    private final OpenMeteoResponseValidator validator = new OpenMeteoResponseValidator();
    /** Component mapping validated response data to daily weather records. */
    private final OpenMeteoTransformer transformer = new OpenMeteoTransformer();

    /**
     * Creates a transformer for the requested weather extraction period.
     *
     * @param configuration validated Open-Meteo plugin configuration
     */
    public OpenMeteoTransform(OpenMeteoConfiguration configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
    }

    /**
     * Parses, validates and transforms a downloaded Open-Meteo JSON response.
     *
     * @param parser framework JSON service
     * @param downloadedData downloaded API response body
     * @return validated daily weather observations
     */
    public List<DailyWeatherRecord> transform(JsonParserService parser, String downloadedData) {
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(downloadedData, "downloadedData");
        OpenMeteoResponse response;
        try {
            response = parser.readDocument(downloadedData, OpenMeteoResponse.class);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Unable to parse the Open-Meteo response", exception);
        }
        return transformer.transform(validator.validate(response), configuration);
    }
}
