/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.exception;

/**
 * Thrown when application or plugin configuration cannot be loaded, parsed or
 * validated.
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.6.0
 */
public class ConfigurationException extends RuntimeException {

    /** Serialization version identifier. */
    private static final long serialVersionUID = 1L;

    /**
     * Creates a new configuration exception.
     *
     * @param message the detail message
     *
     */
    public ConfigurationException(String message) {
        super(message);
    }

    /**
     * Creates a new configuration exception.
     *
     * @param message the detail message
     * @param cause the cause of this exception
     *
     */
    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
