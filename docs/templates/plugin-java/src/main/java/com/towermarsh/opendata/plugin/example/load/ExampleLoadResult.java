/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.load;

/**
 * Row counts returned by the example transactional loader.
 * @param inserted inserted rows
 * @param updated updated rows
 * @param skipped skipped rows
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record ExampleLoadResult(long inserted, long updated, long skipped) {

    /**
     * Validates the non-negative persistence counts.
     *
     * @param inserted inserted rows
     * @param updated updated rows
     * @param skipped skipped rows
     */
    public ExampleLoadResult {
        if (inserted < 0 || updated < 0 || skipped < 0) {
            throw new IllegalArgumentException(
                    "Load counts must not be negative");
        }
    }
}
