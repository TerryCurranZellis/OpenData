/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.foundation.DataValues;

/**
 * One immutable transformed record.
 *
 * @param sourceKey source identifier for the transformed record
 * @param value source value to persist
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record ExampleRecord(String sourceKey, String value) {

    /**
     * Creates a validated example observation.
     *
     * @param sourceKey non-blank source identifier
     * @param value non-blank source value
     */
    public ExampleRecord {
        sourceKey = DataValues.requireText(sourceKey, "sourceKey");
        value = DataValues.requireText(value, "value");
    }
}
