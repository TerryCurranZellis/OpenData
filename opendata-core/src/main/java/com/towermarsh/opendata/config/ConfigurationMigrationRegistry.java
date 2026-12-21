/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import java.util.Map;

/**
 * Explicit supported configuration-version transitions for the 4.5.0 catalogue.
 * The shared merge planner performs the timeout conversion, property additions
 * and metadata validation. Unknown transitions are never inferred.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationMigrationRegistry {

    /**
     * Prevents instantiation of this static registry.
     */
    private ConfigurationMigrationRegistry() {
    }

    /**
     * Checks the complete ordered migration path from installed to release
     * version.
     *
     * @param id plugin identifier
     * @param installed installed version
     * @param release release version
     */
    static void validate(String id, int installed, int release) {
        if (installed < 1 || installed > release) {
            throw new ConfigurationException("Unsupported configuration version for " + id);
        }
        var transitions = switch (id) {
            case "electric-demand", "electric-supply", "openmeteo" ->
                Map.of(2, 3);
            case "ofgem" ->
                Map.of(1, 2);
            default ->
                Map.<Integer, Integer>of();
        };
        var version = installed;
        while (version < release) {
            var next = transitions.get(version);
            if (next == null || next != version + 1 || next > release) {
                throw new ConfigurationException("No supported configuration migration for " + id
                        + " from version " + version + " to " + release);
            }
            version = next;
        }
    }
}
