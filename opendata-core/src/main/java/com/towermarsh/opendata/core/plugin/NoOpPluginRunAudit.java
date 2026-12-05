/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import java.time.Instant;
import java.util.UUID;

/** Audit implementation for dry runs and tests.  *
* @author Terry Curran
* @version 4.4.0
*/
public class NoOpPluginRunAudit implements PluginRunAudit {

    /**
     *
     * @param runId runId
     * @param pluginId pluginId
     * @param threadName threadName
     * @param startedAt startedAt
     */
    @Override
    public void started(final UUID runId, final String pluginId, final String threadName, final Instant startedAt) {
    }

    /**
     *
     * @param result result
     */
    @Override
    public void completed(final PluginRunResult result) {
    }
}
