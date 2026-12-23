/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform.model;

import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.nio.charset.Charset;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Shared text and exact decimal validation for both Octopus billing ledgers.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
final class BillingRecordValidation {

    /** SQL storage scale for consumption, rates and amounts. */
    private static final int SCALE = 6;

    /** SQL precision for readings and consumption. */
    private static final int QUANTITY_PRECISION = 18;

    /** SQL precision for tariff rates in pence. */
    private static final int RATE_PRECISION = 12;

    /** SQL precision for monetary amounts in pounds. */
    private static final int AMOUNT_PRECISION = 19;

    /** Prevents instantiation of this utility class. */
    private BillingRecordValidation() {
    }

    /**
     * Normalises a non-null billing field.
     *
     * @param value field value
     * @param fieldName field name
     * @param blankAllowed whether empty text is permitted
     * @return normalised text
     */
    static String normaliseText(String value, String fieldName, boolean blankAllowed) {
        var result = UnicodeText.requireWellFormed(Objects.requireNonNull(value, fieldName), fieldName).trim();
        return DataValues.require(result, text -> blankAllowed || !text.isBlank(),
                fieldName + " must not be blank");
    }

    /**
     * Validates a national billing field against its audited storage capacity.
     *
     * @param value normalised text
     * @param maximumUnits NVARCHAR capacity
     * @param fieldName safe field name
     * @return unchanged text
     */
    static String nationalText(String value, int maximumUnits, String fieldName) {
        return UnicodeText.requireUtf16Capacity(value, maximumUnits, fieldName);
    }

    /**
     * Validates an existing legacy VARCHAR identifier under the agreed
     * Latin1_General_CI_AS code page without imposing an ASCII-only rule.
     *
     * @param value normalised identifier
     * @param maximumBytes VARCHAR capacity
     * @param fieldName safe field name
     * @return unchanged identifier
     */
    static String legacyText(String value, int maximumBytes, String fieldName) {
        return UnicodeText.requireEncodedCapacity(value, Charset.forName("windows-1252"), maximumBytes, fieldName);
    }

    /**
     * Validates a non-negative meter reading against DECIMAL(18,6).
     *
     * @param value meter reading
     * @param fieldName diagnostic field name
     * @return exact reading at the destination scale
     * @throws IllegalArgumentException if the reading is negative or cannot fit exactly
     * @throws NullPointerException if the reading is null
     */
    static BigDecimal reading(BigDecimal value, String fieldName) {
        return nonNegative(quantity(value, fieldName), fieldName);
    }

    /**
     * Validates signed consumption or energy against DECIMAL(18,6).
     * Negative adjustments are deliberately retained.
     *
     * @param value quantity in the field's documented unit
     * @param fieldName diagnostic field name
     * @return exact quantity at the destination scale
     * @throws IllegalArgumentException if the quantity cannot fit exactly
     * @throws NullPointerException if the quantity is null
     */
    static BigDecimal quantity(BigDecimal value, String fieldName) {
        return exact(value, QUANTITY_PRECISION, fieldName);
    }

    /**
     * Validates a non-negative tariff rate in pence against DECIMAL(12,6).
     *
     * @param value rate
     * @param fieldName diagnostic field name
     * @return exact rate at the destination scale
     * @throws IllegalArgumentException if the rate is negative or cannot fit exactly
     * @throws NullPointerException if the rate is null
     */
    static BigDecimal rate(BigDecimal value, String fieldName) {
        return nonNegative(exact(value, RATE_PRECISION, fieldName), fieldName);
    }

    /**
     * Validates a signed amount in pounds against DECIMAL(19,6).
     * No currency display rounding or two-decimal storage policy is applied.
     *
     * @param value monetary amount
     * @param fieldName diagnostic field name
     * @return exact amount at the destination scale
     * @throws IllegalArgumentException if the amount cannot fit exactly
     * @throws NullPointerException if the amount is null
     */
    static BigDecimal amount(BigDecimal value, String fieldName) {
        return exact(value, AMOUNT_PRECISION, fieldName);
    }

    /**
     * Applies the shared SQL decimal fitting contract, preserving required-field
     * null rejection and never rounding significant digits.
     *
     * @param value required decimal
     * @param precision destination precision
     * @param fieldName diagnostic field name
     * @return exact decimal at storage scale
     */
    private static BigDecimal exact(BigDecimal value, int precision, String fieldName) {
        return DataValues.requirePrecisionAndScale(
                Objects.requireNonNull(value, fieldName), precision, SCALE, fieldName);
    }

    /**
     * Enforces the SQL non-negative constraint for readings and tariff rates.
     *
     * @param value validated decimal
     * @param fieldName diagnostic field name
     * @return validated non-negative decimal
     * @throws IllegalArgumentException if the value is negative
     */
    private static BigDecimal nonNegative(BigDecimal value, String fieldName) {
        if (value.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " must not be negative");
        }
        return value;
    }
}
