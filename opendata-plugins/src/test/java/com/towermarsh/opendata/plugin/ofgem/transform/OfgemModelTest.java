/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;

import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.6.0
 */
class OfgemModelTest {

    /**
     * Verifies that the implementation period trims name.
     */
    @Test
    void periodTrimsName() {
        var p = new OfgemPriceCapPeriod(" Jul-Sep 2026 ", LocalDate.of(2026, 7, 1), LocalDate.of(2026, 9, 30), 12, true);
        assertEquals("Jul-Sep 2026", p.periodName());
    }

    /**
     * Verifies that the implementation period rejects reverse dates.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void periodRejectsReverseDates() {
        assertThrows(IllegalArgumentException.class, ()
                -> new OfgemPriceCapPeriod("x", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), 1, false));
    }

    /**
     * Verifies that the implementation period rejects non positive column.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void periodRejectsNonPositiveColumn() {
        assertThrows(IllegalArgumentException.class, ()
                -> new OfgemPriceCapPeriod("x", LocalDate.now(), LocalDate.now(), 0, false));
    }

    /**
     * Verifies that the implementation level accepts zero.
     */
    @Test
    void levelAcceptsZero() {
        assertEquals(new BigDecimal("0.000000"),
                new OfgemPriceCapLevel("GB", "DD", "SVT", "TYPICAL", BigDecimal.ZERO, true, "Sheet", "A1").amountGbp());
    }

    /**
     * Verifies that the implementation level rejects negative amount.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void levelRejectsNegativeAmount() {
        assertThrows(IllegalArgumentException.class, ()
                -> new OfgemPriceCapLevel("GB", "DD", "SVT", "TYPICAL", BigDecimal.valueOf(-1), true, "Sheet", "A1"));
    }

    /** Checks the exact DECIMAL(19,6) boundary and scale normalisation. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesExactAmountPrecision() {
        assertEquals(new BigDecimal("1234.567891"),
                OfgemPriceCapLevel.validateAmount(new BigDecimal("1234.56789100")));
        assertEquals(new BigDecimal("9999999999999.999999"),
                OfgemPriceCapLevel.validateAmount(new BigDecimal("9999999999999.999999")));
        assertThrows(IllegalArgumentException.class,
                () -> OfgemPriceCapLevel.validateAmount(new BigDecimal("10000000000000")));
        assertThrows(IllegalArgumentException.class,
                () -> OfgemPriceCapLevel.validateAmount(new BigDecimal("0.0000001")));
        assertThrows(NullPointerException.class, () -> OfgemPriceCapLevel.validateAmount(null));
        assertThrows(IllegalArgumentException.class,
                () -> new OfgemPriceCapLevel("GB", "DD", "SVT", "TYPICAL",
                        new BigDecimal("1.1234567"), true, "Sheet", "A1"));
    }

    /** National text is bounded in UTF-16 units and provider codes remain ASCII. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesTextWidthsWithoutNormalising() {
        var date = LocalDate.of(2026, 1, 1);
        var period = "\uD83D\uDE80".repeat(50);
        assertEquals(period, new OfgemPriceCapPeriod(period, date, date, 1, false).periodName());
        assertThrows(IllegalArgumentException.class,
                () -> new OfgemPriceCapPeriod(period + "a", date, date, 1, false));
        var sheet = "cafe\u0301 中文";
        assertEquals(sheet, new OfgemPriceCapLevel("GB", "DD", "SVT", "TYPICAL",
                BigDecimal.ONE, true, sheet, "A1").sourceSheet());
        assertThrows(IllegalArgumentException.class, () -> new OfgemPriceCapLevel("GＢ", "DD", "SVT", "TYPICAL",
                BigDecimal.ONE, true, sheet, "A1"));
        assertThrows(IllegalArgumentException.class, () -> new OfgemPriceCapLevel("GB", "DD", "SVT", "TYPICAL",
                BigDecimal.ONE, true, "a".repeat(129), "A1"));
    }
}
