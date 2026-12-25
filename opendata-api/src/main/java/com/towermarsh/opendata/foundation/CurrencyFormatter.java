/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/**
 * Formats monetary amounts for human-readable OpenData output using UK
 * numeric conventions and the currency's default minor-unit digits.
 * Rounding is explicitly selected by the caller and affects display only.
 * This stateless utility does not convert currencies or units and must
 * not be used to format SQL parameters, persisted data or tariff rates.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class CurrencyFormatter {

    /**
     * Prevents instantiation of this utility class.
     */
    private CurrencyFormatter() {
        // Utility class.
    }

    /**
     * Formats an amount in major currency units using a fixed display label.
     * GBP, USD and EUR use £, US$ and € respectively; other currencies use
     * their ISO code followed by a space to avoid ambiguous symbols.
     * Negative amounts use a leading minus before the currency label.
     *
     * @param amount exact amount in major currency units
     * @param currency explicit currency
     * @param roundingMode caller-selected display rounding policy
     * @return UK-grouped monetary display with the currency's minor-unit digits
     * @throws NullPointerException if any argument is null
     * @throws IllegalArgumentException if currency minor-unit digits are undefined
     * @throws ArithmeticException if rounding is necessary but not permitted
     */
    public static String formatAmount(BigDecimal amount, Currency currency, RoundingMode roundingMode) {
        return format(amount, currency, roundingMode, false);
    }

    /**
     * Formats an amount with its ISO currency code and a separating space.
     * The code is retained for every currency, including GBP, USD and EUR.
     *
     * @param amount exact amount in major currency units
     * @param currency explicit currency
     * @param roundingMode caller-selected display rounding policy
     * @return UK-grouped monetary display with the currency's minor-unit digits
     * @throws NullPointerException if any argument is null
     * @throws IllegalArgumentException if currency minor-unit digits are undefined
     * @throws ArithmeticException if rounding is necessary but not permitted
     */
    public static String formatAmountWithCode(BigDecimal amount, Currency currency, RoundingMode roundingMode) {
        return format(amount, currency, roundingMode, true);
    }

    /**
     * Applies explicit monetary rounding once, then delegates exact grouping to NumberFormatter before
     * attaching the currency label. A value rounded to zero has no minus sign.
     *
     * @param amount exact amount in major currency units
     * @param currency explicit currency
     * @param roundingMode caller-selected display rounding policy
     * @param useCode whether to use the ISO currency code for every currency
     * @return formatted monetary display
     */
    private static String format(BigDecimal amount, Currency currency, RoundingMode roundingMode, boolean useCode) {
        var rounded = MonetaryPrecision.roundAmount(amount, currency, roundingMode);
        var numeric = NumberFormatter.formatDecimal(rounded, rounded.scale(), RoundingMode.UNNECESSARY);
        var label = useCode ? currency.getCurrencyCode() + " " : displayLabel(currency);
        return numeric.startsWith("-") ? "-" + label + numeric.substring(1) : label + numeric;
    }

    /**
     * Returns a deterministic and unambiguous label for the currency.
     *
     * @param currency validated currency
     * @return supported display symbol or ISO code followed by a space
     */
    private static String displayLabel(Currency currency) {
        return switch (currency.getCurrencyCode()) {
            case "GBP" -> "£";
            case "USD" -> "US$";
            case "EUR" -> "€";
            default -> currency.getCurrencyCode() + " ";
        };
    }
}
