/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import java.math.BigDecimal;
import java.util.logging.Level;

/**
 * Diagnostic categories for differences between Ofgem numeric cells and
 * published display values. These thresholds never modify imported values.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
enum OfgemDisplayDifference {
    /** Difference consistent with a tiny binary floating-point artefact. */
    FLOATING_POINT(Level.FINEST),
    /** Difference consistent with a two-decimal GBP display. */
    DISPLAY_ROUNDING(Level.FINE),
    /** Numeric value represented by a blank or dash. */
    HIDDEN_NUMERIC(Level.WARNING),
    /** Difference outside the expected display tolerance. */
    SIGNIFICANT(Level.WARNING);

    /** Conservative absolute tolerance for binary floating-point artefacts. */
    private static final BigDecimal FLOAT_TOLERANCE = new BigDecimal("0.000000001");

    /** Maximum difference consistent with rounding to a penny. */
    private static final BigDecimal HALF_PENNY = new BigDecimal("0.005");

    /** Diagnostic severity. */
    private final Level logLevel;

    /**
     * Creates a diagnostic category.
     *
     * @param logLevel message severity
     */
    OfgemDisplayDifference(Level logLevel) {
        this.logLevel = logLevel;
    }

    /**
     * Returns the diagnostic severity.
     *
     * @return JUL level
     */
    Level logLevel() {
        return logLevel;
    }

    /**
     * Classifies a non-zero difference. The small tolerance is diagnostic
     * only; a sub-penny difference is consistent with penny rounding, not
     * proof of the workbook's intended rounding mode.
     *
     * @param numeric underlying numeric cell
     * @param display exact published display value
     * @return diagnostic category
     */
    static OfgemDisplayDifference classify(BigDecimal numeric, BigDecimal display) {
        var delta = numeric.subtract(display).abs();
        if (delta.compareTo(FLOAT_TOLERANCE) <= 0) {
            return FLOATING_POINT;
        }
        if (display.stripTrailingZeros().scale() <= 2 && delta.compareTo(HALF_PENNY) <= 0) {
            return DISPLAY_ROUNDING;
        }
        return SIGNIFICANT;
    }
}
