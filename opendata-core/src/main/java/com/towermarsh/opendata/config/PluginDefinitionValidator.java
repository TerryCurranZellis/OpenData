/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import com.towermarsh.opendata.config.model.DownloadStrategyType;
import com.towermarsh.opendata.config.model.PluginDefinition;

/**
 * Validates structural and cross-reference rules for plugin definitions.
 *
 * @author Terry Curran
 * @version 4.3.0
 */
public class PluginDefinitionValidator {

    // plugin id must start with a letter
    private static final Pattern PLUGIN_ID = Pattern.compile("[a-z][a-z0-9-]{1,99}");

    /**
     * validate plugin 
     * @param definition the plugin definition
     */
    public void validate(final PluginDefinition definition) {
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

        final Set<String> endpointNames = new HashSet<>();
        definition.endpoints().stream().map((var endpoint) -> {
            if (!endpointNames.add(endpoint.name().toLowerCase())) {
                throw new ConfigurationException(
                        "Duplicate endpoint name: " + endpoint.name());
            }
            return endpoint;
        }).map(endpoint -> {
            endpoint.credentialName().ifPresent(name -> {
                if (!definition.credentials().containsKey(name.toLowerCase())) {
                    throw new ConfigurationException(
                            "Endpoint '%s' refers to unknown credential '%s'."
                                    .formatted(endpoint.name(), name));
                }
            });
            return endpoint;
        }).filter(endpoint -> (endpoint.strategy() == DownloadStrategyType.HTML_LINK_DISCOVERY
                && endpoint.linkDiscovery().isEmpty())).forEachOrdered(endpoint -> {
                    throw new ConfigurationException(
                            "Endpoint '%s' requires link-discovery rules."
                                    .formatted(endpoint.name()));
        });
    }
}
