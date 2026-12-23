/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

/**
 * Shared directory property names for filesystem-backed plugin configuration.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public enum PluginDirectoryProperty {

    /**
     * Directory containing input files.
     */
    INPUT("input.directory"),
    /**
     * Directory used for temporary processing.
     */
    WORKING("working.directory"),
    /**
     * Directory receiving completed source files.
     */
    ARCHIVE("archive.directory");

    /** Configuration property name associated with this directory role. */
    private final String key;

    /**
     * Associates a directory role with its configuration key.
     *
     * @param key property name
     */
    PluginDirectoryProperty(String key) {
        this.key = key;
    }

    /**
     * Returns the registered property name.
     *
     * @return property key
     */
    public String key() {
        return key;
    }
}
