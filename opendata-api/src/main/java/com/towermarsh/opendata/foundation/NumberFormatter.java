/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

/**
 * Formats numbers for human-readable OpenData output using UK conventions.
 * These methods do not change source values and must not be used for SQL,
 * identifiers, configuration values or machine-readable serialisation.
 * All operations are stateless and thread-safe.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class NumberFormatter {

    /**
     * Prevents instantiation of this utility class.
     */
    private NumberFormatter() {
        // Utility class.
    }

    /**
     * Formats an integer using comma-separated groups of three digits.
     * Supports the complete signed long range, including int values.
     *
     * @param value integer to display
     * @return grouped integer with a leading minus sign when negative
     */
    public static String formatInteger(long value) {
        return String.format(Locale.UK, "%,d", value);
    }

    /**
     * Formats an exact decimal without rounding, scientific notation or
     * insignificant trailing fractional zeros.
     *
     * @param value exact decimal to display
     * @return grouped decimal with a full stop as decimal separator
     * @throws NullPointerException if the value is null
     */
    public static String formatDecimal(BigDecimal value) {
        return groupDecimal(Objects.requireNonNull(value, "value").stripTrailingZeros());
    }

    /**
     * Formats an exact decimal with the specified number of fractional digits.
     * Rounding is explicitly selected by the caller and affects display only.
     *
     * @param value exact decimal to display
     * @param scale non-negative number of fractional digits
     * @param roundingMode rounding policy for display
     * @return grouped decimal with exactly the requested fractional digits
     * @throws NullPointerException if the value or rounding mode is null
     * @throws IllegalArgumentException if the scale is negative
     * @throws ArithmeticException if rounding is necessary but not permitted
     */
    public static String formatDecimal(BigDecimal value, int scale, RoundingMode roundingMode) {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(roundingMode, "roundingMode");
        if (scale < 0) {
            throw new IllegalArgumentException("scale must not be negative");
        }
        return groupDecimal(value.setScale(scale, roundingMode));
    }

    /**
     * Inserts grouping separators into the integral part of an exact decimal.
     * Plain notation preserves all requested fractional digits without a
     * mutable DecimalFormat or any conversion to binary floating point.
     *
     * @param value decimal with the desired display scale
     * @return decimal with UK grouping and decimal separators
     */
    private static String groupDecimal(BigDecimal value) {
        var plain = value.toPlainString();
        var start = plain.charAt(0) == '-' ? 1 : 0;
        var decimal = plain.indexOf('.');
        var end = decimal < 0 ? plain.length() : decimal;
        var result = new StringBuilder();
        if (start != 0) {
            result.append('-');
        }
        for (var index = start; index < end; index++) {
            if (index > start && (end - index) % 3 == 0) {
                result.append(',');
            }
            result.append(plain.charAt(index));
        }
        return result.append(plain, end, plain.length()).toString();
    }
}
