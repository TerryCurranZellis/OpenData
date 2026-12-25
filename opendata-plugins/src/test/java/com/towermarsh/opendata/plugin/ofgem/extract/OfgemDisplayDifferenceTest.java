/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import java.math.BigDecimal;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies diagnostic-only tolerance and severity for Ofgem published values.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class OfgemDisplayDifferenceTest {

    /** Reproduces representative differences from the 23 December 2026 run. */
    @Test
    void classifiesObservedDifferences() {
        assertCategory("2198.0200000000004", "2198.020000", OfgemDisplayDifference.FLOATING_POINT);
        assertCategory("311.78999999999996", "311.790000", OfgemDisplayDifference.FLOATING_POINT);
        assertCategory("199.89928571428572", "199.900000", OfgemDisplayDifference.DISPLAY_ROUNDING);
        assertCategory("1017.1607142857143", "1017.160000", OfgemDisplayDifference.DISPLAY_ROUNDING);
        assertCategory("1232.315", "1232.320000", OfgemDisplayDifference.DISPLAY_ROUNDING);
    }

    /** Distinguishes tolerance boundaries and non-penny display differences. */
    @Test
    void checksDiagnosticBoundaries() {
        assertCategory("1.000000001", "1.00", OfgemDisplayDifference.FLOATING_POINT);
        assertCategory("1.000000002", "1.00", OfgemDisplayDifference.DISPLAY_ROUNDING);
        assertCategory("1.005", "1.00", OfgemDisplayDifference.DISPLAY_ROUNDING);
        assertCategory("0.995", "1.00", OfgemDisplayDifference.DISPLAY_ROUNDING);
        assertCategory("1.005000001", "1.00", OfgemDisplayDifference.SIGNIFICANT);
        assertCategory("1.002", "1.001", OfgemDisplayDifference.SIGNIFICANT);
        assertEquals(Level.FINEST, OfgemDisplayDifference.FLOATING_POINT.logLevel());
        assertEquals(Level.FINE, OfgemDisplayDifference.DISPLAY_ROUNDING.logLevel());
        assertEquals(Level.WARNING, OfgemDisplayDifference.HIDDEN_NUMERIC.logLevel());
        assertEquals(Level.WARNING, OfgemDisplayDifference.SIGNIFICANT.logLevel());
    }

    /**
     * Checks one classification without changing either input.
     *
     * @param numeric underlying numeric value
     * @param displayed displayed monetary amount
     * @param expected expected category
     */
    private static void assertCategory(String numeric, String displayed, OfgemDisplayDifference expected) {
        assertEquals(expected, OfgemDisplayDifference.classify(new BigDecimal(numeric), new BigDecimal(displayed)));
    }
}
