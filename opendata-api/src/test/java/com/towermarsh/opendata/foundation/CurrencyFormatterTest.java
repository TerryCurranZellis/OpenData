/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static com.towermarsh.opendata.foundation.CurrencyConstants.EUR;
import static com.towermarsh.opendata.foundation.CurrencyConstants.GBP;
import static com.towermarsh.opendata.foundation.CurrencyConstants.USD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Tests exact monetary presentation, explicit rounding and currency identity.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class CurrencyFormatterTest {

    /**
     * Checks the initial currencies in both symbol and ISO code presentations.
     */
    @Test
    void formatsCommonCurrencies() {
        var amount = new BigDecimal("1234.500000");
        assertEquals("£1,234.50", CurrencyFormatter.formatAmount(amount, GBP, RoundingMode.UNNECESSARY));
        assertEquals("US$1,234.50", CurrencyFormatter.formatAmount(amount, USD, RoundingMode.UNNECESSARY));
        assertEquals("€1,234.50", CurrencyFormatter.formatAmount(amount, EUR, RoundingMode.UNNECESSARY));
        assertEquals("GBP 1,234.50", CurrencyFormatter.formatAmountWithCode(amount, GBP, RoundingMode.UNNECESSARY));
        assertEquals("USD 1,234.50", CurrencyFormatter.formatAmountWithCode(amount, USD, RoundingMode.UNNECESSARY));
        assertEquals("EUR 1,234.50", CurrencyFormatter.formatAmountWithCode(amount, EUR, RoundingMode.UNNECESSARY));
        assertEquals(new BigDecimal("1234.500000"), amount);
    }

    /**
     * Checks minor-unit metadata and unambiguous labels beyond the common currencies.
     */
    @Test
    void formatsOtherCurrencies() {
        var jpy = CurrencyConstants.parseCode("JPY");
        var kwd = CurrencyConstants.parseCode("KWD");
        var cad = CurrencyConstants.parseCode("CAD");
        var cny = CurrencyConstants.parseCode("CNY");
        assertEquals("JPY 1,235", CurrencyFormatter.formatAmount(new BigDecimal("1234.5"), jpy, RoundingMode.HALF_UP));
        assertEquals("KWD 1,234.500", CurrencyFormatter.formatAmount(new BigDecimal("1234.5"), kwd, RoundingMode.UNNECESSARY));
        assertEquals("CAD 1.00", CurrencyFormatter.formatAmount(BigDecimal.ONE, cad, RoundingMode.UNNECESSARY));
        assertEquals("CNY 1.00", CurrencyFormatter.formatAmount(BigDecimal.ONE, cny, RoundingMode.UNNECESSARY));
        assertEquals("-JPY 1",
                CurrencyFormatter.formatAmountWithCode(BigDecimal.ONE.negate(), jpy, RoundingMode.UNNECESSARY));
        assertEquals("KWD 0.000", CurrencyFormatter.formatAmountWithCode(BigDecimal.ZERO, kwd, RoundingMode.UNNECESSARY));
    }

    /**
     * Verifies signed credits, large exact values, zero and grouping across a carry.
     */
    @Test
    void formatsSignedAndLargeAmounts() {
        assertEquals("-£25.50", CurrencyFormatter.formatAmount(new BigDecimal("-25.5"), GBP, RoundingMode.UNNECESSARY));
        assertEquals("-USD 25.50",
                CurrencyFormatter.formatAmountWithCode(new BigDecimal("-25.5"), USD, RoundingMode.UNNECESSARY));
        assertEquals("£0.00", CurrencyFormatter.formatAmount(BigDecimal.ZERO, GBP, RoundingMode.UNNECESSARY));
        assertEquals("£0.00", CurrencyFormatter.formatAmount(new BigDecimal("-0.001"), GBP, RoundingMode.DOWN));
        assertEquals("£1,000.00", CurrencyFormatter.formatAmount(new BigDecimal("999.995"), GBP, RoundingMode.HALF_UP));
        assertEquals("£12,345,678,901,234,567,890.12",
                CurrencyFormatter.formatAmount(new BigDecimal("12345678901234567890.12"), GBP, RoundingMode.UNNECESSARY));
    }

    /**
     * Checks all rounding modes on positive and negative amounts, including ties.
     */
    @Test
    void usesExplicitSignedRounding() {
        var amount = new BigDecimal("12.345");
        var modes = new RoundingMode[]{RoundingMode.UP, RoundingMode.DOWN, RoundingMode.CEILING,
            RoundingMode.FLOOR, RoundingMode.HALF_UP, RoundingMode.HALF_DOWN, RoundingMode.HALF_EVEN};
        var positive = new String[]{"£12.35", "£12.34", "£12.35", "£12.34", "£12.35", "£12.34", "£12.34"};
        var negative = new String[]{"-£12.35", "-£12.34", "-£12.34", "-£12.35", "-£12.35", "-£12.34", "-£12.34"};
        for (var index = 0; index < modes.length; index++) {
            assertEquals(positive[index], CurrencyFormatter.formatAmount(amount, GBP, modes[index]));
            assertEquals(negative[index], CurrencyFormatter.formatAmount(amount.negate(), GBP, modes[index]));
        }
        assertEquals("£12.36",
                CurrencyFormatter.formatAmount(new BigDecimal("12.355"), GBP, RoundingMode.HALF_EVEN));
        assertEquals(new BigDecimal("12.345"), amount);
    }

    /**
     * Rejects missing arguments, undefined minor units and forbidden rounding.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> CurrencyFormatter.formatAmount(null, GBP, RoundingMode.DOWN));
        assertThrows(NullPointerException.class, () -> CurrencyFormatter.formatAmount(BigDecimal.ONE, null, RoundingMode.DOWN));
        assertThrows(NullPointerException.class, () -> CurrencyFormatter.formatAmount(BigDecimal.ONE, GBP, null));
        assertThrows(IllegalArgumentException.class,
                () -> CurrencyFormatter.formatAmount(BigDecimal.ONE, Currency.getInstance("XXX"), RoundingMode.DOWN));
        assertThrows(IllegalArgumentException.class,
                () -> CurrencyFormatter.formatAmountWithCode(BigDecimal.ONE, Currency.getInstance("XAU"), RoundingMode.DOWN));
        assertThrows(ArithmeticException.class,
                () -> CurrencyFormatter.formatAmount(new BigDecimal("12.345"), GBP, RoundingMode.UNNECESSARY));
        assertThrows(ArithmeticException.class,
                () -> CurrencyFormatter.formatAmountWithCode(new BigDecimal("-12.345"), EUR, RoundingMode.UNNECESSARY));
    }

    /**
     * Checks that the default formatting locale does not affect currency presentation.
     */
    @Test
    void usesFixedUkPresentation() {
        var previous = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY);
            assertEquals("€1,234.50",
                    CurrencyFormatter.formatAmount(new BigDecimal("1234.5"), EUR, RoundingMode.UNNECESSARY));
            assertEquals("USD 1,234.50",
                    CurrencyFormatter.formatAmountWithCode(new BigDecimal("1234.5"), USD, RoundingMode.UNNECESSARY));
        }
        finally {
            Locale.setDefault(Locale.Category.FORMAT, previous);
        }
    }

    /**
     * Checks that simultaneous formatting calls share no mutable formatting state.
     */
    @Test
    void formatsConcurrently() {
        IntStream.range(0, 500).parallel().forEach(index -> {
            var currency = index % 2 == 0 ? GBP : USD;
            var expected = index % 2 == 0 ? "£1,234.50" : "US$1,234.50";
            assertEquals(expected,
                    CurrencyFormatter.formatAmount(new BigDecimal("1234.5"), currency, RoundingMode.UNNECESSARY));
        });
    }
}
