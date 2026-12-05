/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Objects;

/**
 * Parses raw Open-Meteo JSON into the API response model.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public final class OpenMeteoResponseExtractor {

    private final ObjectMapper objectMapper;

    /**
     *
     * Creates an extractor backed by a default Jackson object mapper.
     *
     */
    public OpenMeteoResponseExtractor() {
        this(new ObjectMapper());
    }

    /**
     * Creates a open meteo response extractor instance.
     *
     * @param objectMapper object mapper
     */
    OpenMeteoResponseExtractor(final ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    /**
     * Parses a raw Open-Meteo JSON payload.
     *
     * @param json raw JSON payload
     * @return parsed API response
     * @throws IllegalArgumentException if the payload cannot be parsed
     */
    public OpenMeteoResponse extract(final String json) throws IllegalArgumentException {
        Objects.requireNonNull(json, "json");
        try {
            return objectMapper.readValue(json, OpenMeteoResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException(
                    "Unable to parse the Open-Meteo response",
                    exception);
        }
    }
}
