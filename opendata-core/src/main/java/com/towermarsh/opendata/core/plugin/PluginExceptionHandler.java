/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.exception.PluginException;
import com.towermarsh.opendata.plugin.OpenDataPlugin;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import java.util.Objects;

/**
 * Converts failures raised by plugin pipeline stages into the framework's
 * standard {@link PluginException}. Plugin implementations and their phase
 * packages must not define plugin-specific exception classes.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public class PluginExceptionHandler {

    /**
     * Creates the handler that normalises plugin execution failures.
     */
    public PluginExceptionHandler() {
    }

    /**
     * Executes a plugin and normalises any stage failure.
     *
     * @param pluginId pluginId
     * @param plugin plugin
     * @param context context
     * @return the execute result
     * @throws com.towermarsh.opendata.exception.PluginException if the
     * operation fails
     * @throws java.lang.InterruptedException if plugin execution is interrupted
     */
    public PluginMetrics execute(
            String pluginId,
            OpenDataPlugin plugin,
            PluginExecutionContext context) throws PluginException, InterruptedException {
        Objects.requireNonNull(pluginId, "pluginId");
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(context, "context");
        try {
            return plugin.execute(context);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw exception;
        } catch (PluginException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new PluginException(pluginId, failureMessage(exception), exception);
        }
    }

    /**
     * Failure message.
     *
     * @param failure input failure
     * @return result of failure message
     */
    private static String failureMessage(Throwable failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank()
                ? "Plugin execution failed during " + failure.getClass().getSimpleName()
                : message;
    }
}
