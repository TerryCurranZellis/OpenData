/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

/**
 * Indicates invalid or missing plugin registry metadata.
  *
 * @author Terry Curran
 * @version 4.4.0
 */
public class PluginRegistryException extends RuntimeException {

    /**
     *
     * @param message message
     */
    public PluginRegistryException(final String message) {
        super(message);
    }

    /**
     *
     * @param message message
     * @param cause cause
     */
    public PluginRegistryException(
            final String message,
            final Throwable cause) {

        super(message, cause);
    }
}
