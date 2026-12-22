/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Verifies UK number presentation, exact decimal handling and thread safety.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class NumberFormatterTest {

    /**
     * Checks grouped integers including the signed long boundaries.
     */
    @Test
    void formatsIntegerRange() {
        assertEquals("0", NumberFormatter.formatInteger(0));
        assertEquals("999", NumberFormatter.formatInteger(999));
        assertEquals("1,000", NumberFormatter.formatInteger(1000));
        assertEquals("298,032", NumberFormatter.formatInteger(298032));
        assertEquals("-1,234,567", NumberFormatter.formatInteger(-1234567));
        assertEquals("-9,223,372,036,854,775,808", NumberFormatter.formatInteger(Long.MIN_VALUE));
        assertEquals("9,223,372,036,854,775,807", NumberFormatter.formatInteger(Long.MAX_VALUE));
    }

    /**
     * Checks exact variable-scale decimals and plain notation.
     */
    @Test
    void preservesExactDecimals() {
        assertEquals("12,345", NumberFormatter.formatDecimal(new BigDecimal("12345.0")));
        assertEquals("12,345.6789", NumberFormatter.formatDecimal(new BigDecimal("12345.678900")));
        assertEquals("-1,234.56789", NumberFormatter.formatDecimal(new BigDecimal("-1234.567890")));
        assertEquals("0", NumberFormatter.formatDecimal(new BigDecimal("0.000")));
        assertEquals("1,000,000", NumberFormatter.formatDecimal(new BigDecimal("1E+6")));
        assertEquals("0.000000000000000000001", NumberFormatter.formatDecimal(new BigDecimal("1E-21")));
        assertEquals("12,345,678,901,234,567,890.1234567890123456789",
                NumberFormatter.formatDecimal(new BigDecimal("12345678901234567890.1234567890123456789")));
    }

    /**
     * Checks fixed-scale output and explicit rounding without mutating input.
     */
    @Test
    void appliesExplicitDisplayRounding() {
        var value = new BigDecimal("12345.675");
        assertEquals("12,345.68", NumberFormatter.formatDecimal(value, 2, RoundingMode.HALF_EVEN));
        assertEquals("12,345.67", NumberFormatter.formatDecimal(value, 2, RoundingMode.DOWN));
        assertEquals(new BigDecimal("12345.675"), value);
        assertEquals("12,345.00",
                NumberFormatter.formatDecimal(new BigDecimal("12345"), 2, RoundingMode.UNNECESSARY));
        assertEquals("1,000.00",
                NumberFormatter.formatDecimal(new BigDecimal("999.995"), 2, RoundingMode.HALF_UP));
        assertEquals("0.00", NumberFormatter.formatDecimal(new BigDecimal("-0.001"), 2, RoundingMode.DOWN));
        assertEquals("-1,235", NumberFormatter.formatDecimal(new BigDecimal("-1234.5"), 0, RoundingMode.HALF_UP));
    }

    /**
     * Checks explicit validation and refusal to round when not permitted.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> NumberFormatter.formatDecimal(null));
        assertThrows(NullPointerException.class, () -> NumberFormatter.formatDecimal(null, 2, RoundingMode.DOWN));
        assertThrows(NullPointerException.class, () -> NumberFormatter.formatDecimal(BigDecimal.ONE, 2, null));
        assertThrows(IllegalArgumentException.class,
                () -> NumberFormatter.formatDecimal(BigDecimal.ONE, -1, RoundingMode.DOWN));
        assertThrows(ArithmeticException.class,
                () -> NumberFormatter.formatDecimal(new BigDecimal("1.234"), 2, RoundingMode.UNNECESSARY));
    }

    /**
     * Checks UK conventions under a different default formatting locale.
     */
    @Test
    void usesFixedPresentationLocale() {
        var previous = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.GERMANY);
            assertEquals("298,032", NumberFormatter.formatInteger(298032));
            assertEquals("12,345.67", NumberFormatter.formatDecimal(new BigDecimal("12345.67")));
            assertEquals("read=298,032", MessageFormat.format("read={0}", NumberFormatter.formatInteger(298032)));
        }
        finally {
            Locale.setDefault(Locale.Category.FORMAT, previous);
        }
    }

    /**
     * Checks that concurrent calls do not share mutable formatting state.
     */
    @Test
    void formatsConcurrently() {
        IntStream.range(0, 500).parallel().forEach(index -> {
            assertEquals("1,234,567", NumberFormatter.formatInteger(1234567));
            assertEquals("12,345.60",
                    NumberFormatter.formatDecimal(new BigDecimal("12345.6"), 2, RoundingMode.UNNECESSARY));
        });
    }
}
