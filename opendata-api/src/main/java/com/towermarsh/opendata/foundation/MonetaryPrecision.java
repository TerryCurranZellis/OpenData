/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Explicit monetary rounding and exact major/minor unit conversion.
 * The caller owns the currency identity, rounding policy and calculation
 * stage. No operation changes the currency, applies an exchange rate,
 * or imposes a storage scale. Preserve source amounts and tariff rates
 * unless a domain contract explicitly requires a conversion or rounding.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class MonetaryPrecision {

    /**
     * Prevents instantiation of this utility class.
     */
    private MonetaryPrecision() {
        // Utility class.
    }

    /**
     * Rounds an amount in major units to the currency's default minor-unit
     * precision. Use only at an explicitly chosen display or settlement
     * boundary. This is not a default for tariffs or intermediate arithmetic.
     * Use UNNECESSARY to require an exact fit without discarding digits.
     *
     * @param amount amount in major currency units
     * @param currency explicit currency
     * @param roundingMode caller-selected rounding policy
     * @return amount at the currency's default fractional scale
     * @throws NullPointerException if any argument is null
     * @throws IllegalArgumentException if currency minor-unit digits are undefined
     * @throws ArithmeticException if required rounding is not permitted or the scale cannot be represented
     */
    public static BigDecimal roundAmount(BigDecimal amount, Currency currency, RoundingMode roundingMode) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(roundingMode, "roundingMode");
        return amount.setScale(minorUnitDigits(currency), roundingMode);
    }

    /**
     * Converts a quantity of minor currency units into major units exactly.
     * Fractional minor units are permitted, for example a rate expressed
     * in pence per kWh. This conversion does not round to settlement scale.
     * The rate denominator, if present, is unchanged.
     *
     * @param minorUnits amount or rate in minor units
     * @param currency explicit currency of both input and output
     * @return exact equivalent in major units
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if currency minor-unit digits are undefined
     * @throws ArithmeticException if the resulting decimal scale cannot be represented
     */
    public static BigDecimal minorToMajor(BigDecimal minorUnits, Currency currency) {
        Objects.requireNonNull(minorUnits, "minorUnits");
        return minorUnits.scaleByPowerOfTen(-minorUnitDigits(currency));
    }

    /**
     * Converts a quantity of major currency units into minor units exactly.
     * The result may contain fractional minor units; this method is not a
     * conversion to an integral payment amount. No rounding is performed.
     *
     * @param majorUnits amount or rate in major units
     * @param currency explicit currency of both input and output
     * @return exact equivalent in minor units
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if currency minor-unit digits are undefined
     * @throws ArithmeticException if the resulting decimal scale cannot be represented
     */
    public static BigDecimal majorToMinor(BigDecimal majorUnits, Currency currency) {
        Objects.requireNonNull(majorUnits, "majorUnits");
        return majorUnits.scaleByPowerOfTen(minorUnitDigits(currency));
    }

    /**
     * Obtains the default minor-unit precision of a supported currency.
     *
     * @param currency explicit currency
     * @return non-negative default fractional digits
     */
    private static int minorUnitDigits(Currency currency) {
        return CurrencyConstants.requireSupported(currency).getDefaultFractionDigits();
    }
}
