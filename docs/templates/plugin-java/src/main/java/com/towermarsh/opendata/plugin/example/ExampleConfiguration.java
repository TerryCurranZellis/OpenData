/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.validation.PluginPropertyValues;
import com.towermarsh.opendata.foundation.DataValues;
import static com.towermarsh.opendata.foundation.DurationConstants.ONE_MINUTE;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * Typed configuration for the example provider.
 *
 * @param sourceUri provider source URI
 * @param downloadPath local download path
 * @param requestTimeout request timeout
 * @param maximumBytes maximum accepted response size
 * @since 2.0.0
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record ExampleConfiguration(
        URI sourceUri,
        Path downloadPath,
        Duration requestTimeout,
        long maximumBytes) {

    /**
     * Validates record components and normalises the download path.
     *
     * @param sourceUri provider source URI
     * @param downloadPath local destination path
     * @param requestTimeout positive request timeout
     * @param maximumBytes maximum permitted response size
     *
     * @since 2.0.0
     */
    public ExampleConfiguration {
        Objects.requireNonNull(sourceUri, "sourceUri");
        downloadPath = Objects.requireNonNull(
                downloadPath, "downloadPath").toAbsolutePath().normalize();
        requestTimeout = DataValues.requirePositive(
                requestTimeout, "request-timeout");
        if (maximumBytes < 1) {
            throw new IllegalArgumentException(
                    "maximum-bytes must be positive");
        }
    }

    /**
     * Builds typed example configuration.
     *
     * @param definition resolved plugin definition
     * @return example configuration
     * @since 2.0.0
     */
    public static ExampleConfiguration from(
            PluginDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (!"example".equalsIgnoreCase(definition.id())) {
            throw new IllegalArgumentException(
                    "Expected plugin id 'example' but received '"
                            + definition.id() + "'");
        }

        var properties = new PluginPropertyValues(definition);
        return new ExampleConfiguration(
                definition.requireEndpoint("source").uri(),
                properties.requiredPath("download-path"),
                properties.httpTimeout(HttpTimeoutProperty.REQUEST_TIMEOUT, ONE_MINUTE),
                properties.longValue("maximum-bytes", 10_000_000L));
    }
}
