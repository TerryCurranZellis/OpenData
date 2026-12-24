/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.util.List;
import java.util.Map;

/**
 * Authoritative release catalogue derived from existing runtime defaults and
 * packaged plugin definitions. It does not read installation-specific settings.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationCatalogue {

    /**
     * Resolver of packaged plugin descriptors and release definitions.
     */
    private final PluginRegistrationResolver resolver = new PluginRegistrationResolver();

    /**
     * Creates a catalogue backed by the packaged release definitions.
     */
    public ConfigurationCatalogue() {
    }

    /**
     * Returns operational defaults, excluding bootstrap credentials and init
     * flags.
     *
     * @return immutable application default properties
     */
    public Map<String, String> applicationDefaults() {
        return Map.copyOf(ApplicationRuntimeConfiguration.defaultPropertyValues());
    }

    /**
     * Lists packaged plugins, independently of database registration.
     *
     * @return packaged descriptors
     */
    public List<PluginDescriptor> plugins() {
        return resolver.packagedPlugins();
    }

    /**
     * Returns validated canonical properties for a packaged plugin.
     *
     * @param id plugin identifier
     * @return validated release definition
     */
    public PluginRegistration plugin(String id) {
        return resolver.resolvePackaged(List.of(id)).getFirst();
    }
}
