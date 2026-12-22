/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.foundation.DataValues;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Shared storage contract for the nullable NESO demand and generation measures.
 * The SQL Server columns use DECIMAL(18,3); no rounding is permitted.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class NesoMeasures {

    /** Total permitted decimal digits. */
    public static final int PRECISION = 18;

    /** Permitted fractional digits. */
    public static final int SCALE = 3;

    /**
     * Prevents instantiation.
     */
    private NesoMeasures() {
        // Utility class.
    }

    /**
     * Validates and copies a record's measures, retaining their order and nulls.
     * Each non-null value is normalised to the destination scale without rounding.
     *
     * @param values nullable decimal entries, not a null list
     * @param expectedCount required measure count
     * @return unmodifiable validated measure list
     * @throws IllegalArgumentException if count or a value is invalid
     * @throws NullPointerException if the list is null
     */
    public static List<BigDecimal> validate(List<BigDecimal> values, int expectedCount) {
        Objects.requireNonNull(values, "values");
        if (values.size() != expectedCount) {
            throw new IllegalArgumentException("Expected " + expectedCount + " measures");
        }
        var checked = new ArrayList<BigDecimal>(values.size());
        for (var value : values) {
            checked.add(value == null ? null : DataValues.requirePrecisionAndScale(
                    value, PRECISION, SCALE, "NESO measure " + (checked.size() + 1)));
        }
        return Collections.unmodifiableList(checked);
    }
}
