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
 * @version 4.6.0
 */
public class PluginRegistryException extends RuntimeException {

    /**
     * Creates an exception describing invalid or missing registry metadata.
     *
     * @param message diagnostic message
     */
    public PluginRegistryException(String message) {
        super(message);
    }

    /**
     * Creates an exception preserving the underlying registry failure.
     *
     * @param message diagnostic message
     * @param cause underlying failure
     */
    public PluginRegistryException(
            String message,
            Throwable cause) {

        super(message, cause);
    }
}
