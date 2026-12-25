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
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Tests explicit monetary rounding and exact unit conversion without FX.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class MonetaryPrecisionTest {

    /**
     * Verifies settlement rounding requires an explicit policy, including signed ties.
     */
    @Test
    void roundsOnlyWhenRequested() {
        var amount = new BigDecimal("12.345");
        assertEquals(new BigDecimal("12.34"), MonetaryPrecision.roundAmount(amount, GBP, RoundingMode.HALF_EVEN));
        assertEquals(new BigDecimal("12.35"), MonetaryPrecision.roundAmount(amount, GBP, RoundingMode.HALF_UP));
        assertEquals(new BigDecimal("-12.34"),
                MonetaryPrecision.roundAmount(amount.negate(), GBP, RoundingMode.HALF_EVEN));
        assertEquals(new BigDecimal("-12.35"),
                MonetaryPrecision.roundAmount(amount.negate(), GBP, RoundingMode.HALF_UP));
        assertEquals(new BigDecimal("12.36"),
                MonetaryPrecision.roundAmount(new BigDecimal("12.355"), GBP, RoundingMode.HALF_EVEN));
        assertEquals(new BigDecimal("12.345"), amount);
    }

    /**
     * Checks exact minor-unit scale and currency-specific precision.
     */
    @Test
    void usesCurrencySpecificScale() {
        for (var currency : List.of(GBP, USD, EUR)) {
            assertEquals(new BigDecimal("12.30"),
                    MonetaryPrecision.roundAmount(new BigDecimal("12.300000"), currency, RoundingMode.UNNECESSARY));
        }
        var jpy = CurrencyConstants.parseCode("JPY");
        var kwd = CurrencyConstants.parseCode("KWD");
        assertEquals(new BigDecimal("13"),
                MonetaryPrecision.roundAmount(new BigDecimal("12.5"), jpy, RoundingMode.HALF_UP));
        assertEquals(new BigDecimal("12.345"),
                MonetaryPrecision.roundAmount(new BigDecimal("12.3450"), kwd, RoundingMode.UNNECESSARY));
        assertEquals(new BigDecimal("0.000"),
                MonetaryPrecision.roundAmount(BigDecimal.ZERO, kwd, RoundingMode.UNNECESSARY));
    }

    /**
     * Preserves fractional pence, signs and round-trip scale for tariff rates.
     */
    @Test
    void convertsTariffUnitsExactly() {
        var rate = new BigDecimal("24.123456");
        var major = MonetaryPrecision.minorToMajor(rate, GBP);
        assertEquals(new BigDecimal("0.24123456"), major);
        assertEquals(rate, MonetaryPrecision.majorToMinor(major, GBP));
        assertEquals(new BigDecimal("-0.24123456"), MonetaryPrecision.minorToMajor(rate.negate(), GBP));
        assertEquals(new BigDecimal("0.00000001"), MonetaryPrecision.minorToMajor(new BigDecimal("0.000001"), GBP));
        assertEquals(new BigDecimal("24.123456"), rate);
    }

    /**
     * Uses each currency's exponent, not an assumed factor of one hundred.
     */
    @Test
    void convertsOtherCurrenciesExactly() {
        var jpy = CurrencyConstants.parseCode("JPY");
        var kwd = CurrencyConstants.parseCode("KWD");
        var value = new BigDecimal("1234.567891");
        assertEquals(value, MonetaryPrecision.minorToMajor(value, jpy));
        assertEquals(value, MonetaryPrecision.majorToMinor(value, jpy));
        assertEquals(new BigDecimal("1.234567891"), MonetaryPrecision.minorToMajor(value, kwd));
        assertEquals(value, MonetaryPrecision.majorToMinor(MonetaryPrecision.minorToMajor(value, kwd), kwd));
        assertEquals(new BigDecimal("12345678901234567890.123456"),
                MonetaryPrecision.minorToMajor(new BigDecimal("1234567890123456789012.3456"), GBP));
    }

    /**
     * Demonstrates that rounding per line and rounding a total differ.
     * The utility deliberately leaves the choice of stage with the caller.
     */
    @Test
    void leavesRoundingStageToCaller() {
        var line = new BigDecimal("0.005");
        var roundedLine = MonetaryPrecision.roundAmount(line, GBP, RoundingMode.HALF_EVEN);
        var lineTotal = roundedLine.add(roundedLine);
        var aggregate = MonetaryPrecision.roundAmount(line.add(line), GBP, RoundingMode.HALF_EVEN);
        assertEquals(new BigDecimal("0.00"), lineTotal);
        assertEquals(new BigDecimal("0.01"), aggregate);
    }

    /**
     * Rejects invalid arguments and inexact settlement when rounding is forbidden.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidArguments() {
        assertThrows(ArithmeticException.class,
                () -> MonetaryPrecision.roundAmount(new BigDecimal("12.345"), GBP, RoundingMode.UNNECESSARY));
        assertThrows(NullPointerException.class, () -> MonetaryPrecision.roundAmount(null, GBP, RoundingMode.DOWN));
        assertThrows(NullPointerException.class,
                () -> MonetaryPrecision.roundAmount(BigDecimal.ONE, null, RoundingMode.DOWN));
        assertThrows(NullPointerException.class, () -> MonetaryPrecision.roundAmount(BigDecimal.ONE, GBP, null));
        assertThrows(NullPointerException.class, () -> MonetaryPrecision.minorToMajor(null, GBP));
        assertThrows(NullPointerException.class, () -> MonetaryPrecision.majorToMinor(BigDecimal.ONE, null));
        var unsupported = Currency.getInstance("XXX");
        assertThrows(IllegalArgumentException.class,
                () -> MonetaryPrecision.roundAmount(BigDecimal.ONE, unsupported, RoundingMode.DOWN));
        assertThrows(IllegalArgumentException.class, () -> MonetaryPrecision.minorToMajor(BigDecimal.ONE, unsupported));
        assertThrows(IllegalArgumentException.class, () -> MonetaryPrecision.majorToMinor(BigDecimal.ONE, unsupported));
    }

    /**
     * Verifies simultaneous conversion and rounding do not share mutable policy.
     */
    @Test
    void convertsConcurrently() {
        IntStream.range(0, 500).parallel().forEach(index -> {
            var amount = BigDecimal.valueOf(index, 6);
            var currency = index % 2 == 0 ? GBP : CurrencyConstants.parseCode("KWD");
            var major = MonetaryPrecision.minorToMajor(amount, currency);
            assertEquals(amount, MonetaryPrecision.majorToMinor(major, currency));
            assertEquals(major.setScale(currency.getDefaultFractionDigits(), RoundingMode.HALF_UP),
                    MonetaryPrecision.roundAmount(major, currency, RoundingMode.HALF_UP));
        });
    }
}
