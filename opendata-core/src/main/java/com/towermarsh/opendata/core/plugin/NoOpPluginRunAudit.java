/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import java.time.Instant;
import java.util.UUID;

/**
 * Audit implementation for dry runs and tests.
 *
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class NoOpPluginRunAudit implements PluginRunAudit {

    /**
     * Creates a run audit that does not persist audit records.
     */
    public NoOpPluginRunAudit() {
    }

    /**
     *
     * @param runId runId
     * @param pluginId pluginId
     * @param threadName threadName
     * @param startedAt startedAt
     */
    @Override
    public void started(UUID runId, String pluginId, String threadName, Instant startedAt) {
    }

    /**
     *
     * @param result result
     */
    @Override
    public void completed(PluginRunResult result) {
    }
}
