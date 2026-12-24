/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.config.model.DownloadStrategyType;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.DataValues;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates structural and cross-reference rules for plugin definitions.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class PluginDefinitionValidator {

    // plugin id must start with a letter
    /**
     * Pattern requiring 2 to 100 lowercase identifier characters, starting with
     * a letter.
     */
    private static final Pattern PLUGIN_ID = Pattern.compile("[a-z][a-z0-9-]{1,99}");

    /**
     * Creates the structural plugin definition validator.
     */
    public PluginDefinitionValidator() {
    }

    /**
     * Validates plugin identity, configuration version, endpoint uniqueness and
     * credential references.
     *
     * @param definition the plugin definition
     * @throws ConfigurationException if a structural or cross-reference rule
     * fails
     */
    public void validate(PluginDefinition definition) {
        if (!PLUGIN_ID.matcher(definition.id()).matches()) {
            throw new ConfigurationException(
                    "Invalid plugin id: " + definition.id());
        }

        if (definition.configurationVersion() < 1) {
            throw new ConfigurationException(
                    "plugin.configuration-version must be at least 1.");
        }

        if (definition.endpoints().isEmpty() && definition.properties().isEmpty()) {
            throw new ConfigurationException(
                    "Plugin must define at least one endpoint or one property.");
        }

        Set<String> endpointNames = new HashSet<>();
        for (var endpoint : definition.endpoints()) {
            DataValues.requireUnique(endpointNames, endpoint.name().toLowerCase(Locale.ROOT),
                    key -> new ConfigurationException("Duplicate endpoint name: " + endpoint.name()));
            endpoint.credentialName().ifPresent(name -> {
                if (!definition.credentials().containsKey(name.toLowerCase(Locale.ROOT))) {
                    throw new ConfigurationException(
                            "Endpoint '%s' refers to unknown credential '%s'."
                                    .formatted(endpoint.name(), name));
                }
            });
            if (endpoint.strategy() == DownloadStrategyType.HTML_LINK_DISCOVERY
                    && endpoint.linkDiscovery().isEmpty()) {
                throw new ConfigurationException(
                        "Endpoint '%s' requires link-discovery rules.".formatted(endpoint.name()));
            }
        }
    }
}
