/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.transform.model;

import java.util.Objects;

/**
 * One immutable provider record with source lineage.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public record ExampleRecord(long sourceRow, String value) {

    /**
     * Creates a example record instance.
     *
     */
    public ExampleRecord {
        if (sourceRow < 1) {
            throw new IllegalArgumentException(
                    "sourceRow must be positive");
        }
        value = Objects.requireNonNull(value, "value").trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(
                    "value must not be blank");
        }
    }
}
