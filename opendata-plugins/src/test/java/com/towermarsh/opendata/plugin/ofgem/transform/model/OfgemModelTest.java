/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform.model;

import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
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
        assertEquals(BigDecimal.ZERO,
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
}
