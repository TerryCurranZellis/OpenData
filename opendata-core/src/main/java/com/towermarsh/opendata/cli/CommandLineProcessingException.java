/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.cli;

/**
 * Raised when command-line arguments are invalid.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class CommandLineProcessingException extends RuntimeException {

    /**
     * Serialization version identifier.
     */
    private static final long serialVersionUID = 1L;

    /**
     * Creates a new command-line processing exception.
     *
     * @param message the detail message
     */
    public CommandLineProcessingException(String message) {
        super(message);
    }

    /**
     * Creates a new command-line processing exception.
     *
     * @param message the detail message
     * @param cause the cause of this exception
     */
    public CommandLineProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
