/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import java.net.URI;
import static com.towermarsh.opendata.foundation.DurationConstants.ONE_MINUTE;
import com.towermarsh.opendata.validation.PluginPropertyValues;
import java.time.Duration;
import java.util.Objects;

/**
 * Typed values derived from the generic plugin definition.
 *
 * @param endpoint source API endpoint
 * @param requestTimeout positive HTTP request timeout
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record ExamplePluginConfiguration(
        URI endpoint,
        Duration requestTimeout) {

    /**
     * Creates the validated acquisition settings.
     *
     * @param endpoint source API endpoint
     * @param requestTimeout positive request timeout
     */
    public ExamplePluginConfiguration {
        Objects.requireNonNull(endpoint, "endpoint");
        Objects.requireNonNull(requestTimeout, "requestTimeout");
        if (requestTimeout.isZero() || requestTimeout.isNegative()) {
            throw new IllegalArgumentException(
                    "requestTimeout must be positive");
        }
    }

    /**
     * Resolves source URI and request timeout from registered configuration.
     *
     * @param definition input definition
     * @return result of from
     */
    public static ExamplePluginConfiguration from(
            PluginDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        return new ExamplePluginConfiguration(
                definition.requireEndpoint("source").uri(),
                new PluginPropertyValues(definition).httpTimeout(HttpTimeoutProperty.REQUEST_TIMEOUT, ONE_MINUTE));
    }
}
