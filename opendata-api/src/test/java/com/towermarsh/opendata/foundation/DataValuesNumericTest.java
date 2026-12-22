/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.math.BigInteger;
import org.junit.jupiter.api.Test;

/**
 * Verifies exact SQL decimal validation and reusable numeric bounds.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class DataValuesNumericTest {

    /**
     * Checks exact decimal boundaries and scale normalisation.
     */
    @Test
    void acceptsExactDecimalValues() {
        assertEquals(new BigDecimal("999999999999999.999"),
                DataValues.requirePrecisionAndScale(new BigDecimal("999999999999999.999"), 18, 3, "measure"));
        assertEquals(new BigDecimal("-999999999999999.999"),
                DataValues.requirePrecisionAndScale(new BigDecimal("-999999999999999.999"), 18, 3, "measure"));
        assertEquals(new BigDecimal("1234.560"),
                DataValues.requirePrecisionAndScale(new BigDecimal("1234.56000"), 18, 3, "measure"));
        assertEquals(new BigDecimal("123.000"),
                DataValues.requirePrecisionAndScale(new BigDecimal("123"), 18, 3, "measure"));
        assertEquals(new BigDecimal("1000"),
                DataValues.requirePrecisionAndScale(new BigDecimal("1E+3"), 4, 0, "measure"));
        assertEquals(new BigDecimal("0.000001"),
                DataValues.requirePrecisionAndScale(new BigDecimal("1E-6"), 6, 6, "measure"));
        assertEquals(new BigDecimal("0.000"),
                DataValues.requirePrecisionAndScale(new BigDecimal("0.0000000"), 18, 3, "measure"));
        assertEquals(new BigDecimal("0.000"),
                DataValues.requirePrecisionAndScale(new BigDecimal(BigInteger.ZERO, Integer.MAX_VALUE), 18, 3, "zero"));
        var maximum = new BigDecimal("9".repeat(38));
        assertEquals(maximum, DataValues.requirePrecisionAndScale(maximum, 38, 0, "maximum"));
    }

    /**
     * Checks precision overflow and fractional loss, including extreme exponents.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInexactDecimalValues() {
        var failure = assertThrows(IllegalArgumentException.class,
                () -> DataValues.requirePrecisionAndScale(new BigDecimal("1.2345"), 18, 3, "measure"));
        assertEquals("measure exceeds DECIMAL(18,3) scale", failure.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requirePrecisionAndScale(new BigDecimal("-1.2345"), 18, 3, "measure"));
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requirePrecisionAndScale(new BigDecimal("1000000000000000"), 18, 3, "measure"));
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requirePrecisionAndScale(BigDecimal.ONE, 3, 3, "measure"));
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requirePrecisionAndScale(new BigDecimal(BigInteger.ONE, Integer.MAX_VALUE), 18, 3, "tiny"));
        assertThrows(IllegalArgumentException.class,
                () -> DataValues.requirePrecisionAndScale(new BigDecimal(BigInteger.ONE, Integer.MIN_VALUE), 18, 3, "huge"));
    }

    /**
     * Checks SQL precision and scale definitions and null handling.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidDefinitionsAndNull() {
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireDecimalDefinition(0, 0));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireDecimalDefinition(39, 0));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireDecimalDefinition(18, -1));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireDecimalDefinition(3, 4));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requirePrecisionAndScale(null, 18, 3, "measure"));
    }

    /**
     * Checks finite numbers and signed long range validation.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesFiniteNumbersAndLongRanges() {
        assertEquals(-12.5, DataValues.requireFinite(-12.5, "temperature"));
        assertEquals(Double.MAX_VALUE, DataValues.requireFinite(Double.MAX_VALUE, "value"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireFinite(Double.NaN, "value"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireFinite(Double.POSITIVE_INFINITY, "value"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireFinite(Double.NEGATIVE_INFINITY, "value"));
        assertEquals(Long.MAX_VALUE, DataValues.requireRange(Long.MAX_VALUE, 0L, Long.MAX_VALUE, "count"));
        assertEquals(Long.MIN_VALUE, DataValues.requireRange(Long.MIN_VALUE, Long.MIN_VALUE, 0L, "value"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireRange(-1L, 0L, 10L, "count"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireRange(1L, 2L, 1L, "invalid bounds"));
        assertThrows(IllegalArgumentException.class, () -> DataValues.requireRange(Double.NaN, -90.0, 90.0, "latitude"));
    }
}
