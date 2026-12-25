/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.foundation.DurationFormatter;
import com.towermarsh.opendata.foundation.ExceptionMessages;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared logging and resource-shutdown helpers for plugin execution entry
 * points.
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.3.0
 */
public final class PluginExecutionSupport {

    /**
     * Creates a plugin execution support instance.
     */
    private PluginExecutionSupport() {
        // Utility class.
    }

    /**
     * Writes a consistent summary for one multi-plugin execution.
     *
     * @param logger destination logger
     * @param summary execution summary to log
     */
    public static void logSummary(
            Logger logger,
            PluginExecutionSummary summary) {
        summary.results().forEach(result -> logger.log(
                result.successful() ? Level.INFO : Level.SEVERE,
                "Plugin summary: id={0}, status={1}, duration={2}, read={3}, inserted={4}, "
                + "updated={5}, skipped={6}, error={7}",
                new Object[]{
                    result.pluginId(),
                    result.status().name(),
                    DurationFormatter.formatElapsed(result.duration()),
                    formatInteger(result.metrics().read()),
                    formatInteger(result.metrics().inserted()),
                    formatInteger(result.metrics().updated()),
                    formatInteger(result.metrics().skipped()),
                    result.errorMessage().orElse("")
                }));
        logger.log(Level.INFO,
                "Plugin execution complete; selected={0}, succeeded={1}, failed={2}",
                new Object[]{formatInteger(summary.results().size()), formatInteger(summary.succeeded()),
                    formatInteger(summary.failed())});
    }

    /**
     * Closes one database resource while preserving the original failure path.
     *
     * @param logger destination logger
     * @param database database resource to close
     */
    public static void closeDatabase(
            Logger logger,
            DatabaseResourceManager database) {
        if (database == null) {
            return;
        }
        try {
            database.close();
        } catch (RuntimeException exception) {
            logger.log(Level.SEVERE,
                    "Database shutdown failed: {0}",
                    ExceptionMessages.rootCauseMessage(exception));
            logger.log(Level.FINE, "Database shutdown failure details.", exception);
        }
    }
}
