/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.Map;

import com.towermarsh.opendata.config.model.PluginDefinition;

/**
 * Loads a structured plugin definition from a storage-specific representation.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public interface PluginDefinitionLoader {

    /**
     * Loads a plugin definition.
     *
     * @param pluginId selected plugin id
     * @param overrides optional merged override values
     * @return structured plugin definition
     */
    PluginDefinition load(final String pluginId, final Map<String, String> overrides);
}
