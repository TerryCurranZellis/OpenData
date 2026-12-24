/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.transform;

import com.towermarsh.opendata.foundation.DataValues;

/**
 * One immutable provider record with source lineage.
 * @param sourceRow one-based source line
 * @param value non-blank source value
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record ExampleRecord(long sourceRow, String value) {

    /**
     * Creates a validated source observation.
     *
     * @param sourceRow positive one-based line number
     * @param value non-blank source value
     */
    public ExampleRecord {
        if (sourceRow < 1) {
            throw new IllegalArgumentException(
                    "sourceRow must be positive");
        }
        value = DataValues.requireText(value, "value");
    }
}
