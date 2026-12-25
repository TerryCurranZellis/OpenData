/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-only facade for the shared validated synchronisation planner.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ConfigurationInspectionService {

    /**
     * Creates the read-only configuration inspection service.
     */
    public ConfigurationInspectionService() {
    }

    /**
     * Inspects selected installed scopes, including disabled plugins.
     *
     * @param application include application configuration
     * @param ids selected registered plugin identifiers
     * @param allPlugins include all registered plugins
     * @return immutable key-only report
     * @throws IOException on database snapshot failure
     */
    public List<String> inspect(boolean application, List<String> ids, boolean allPlugins) throws IOException {
        var plan = new ConfigurationSynchronisationService().preview(application, ids, allPlugins);
        var report = new ArrayList<>(plan.report());
        report.add("Preview only. No database or configuration file changes were made.");
        return List.copyOf(report);
    }
}
