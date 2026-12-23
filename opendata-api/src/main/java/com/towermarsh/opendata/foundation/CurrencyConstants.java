/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Shared currency identities and explicit source-currency resolution. A missing
 * source code may use only a caller-authorised dataset default. No global
 * default, exchange-rate conversion or rounding is applied.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class CurrencyConstants {

    /**
     * Pound sterling.
     */
    public static final Currency GBP = Currency.getInstance("GBP");

    /**
     * United States dollar.
     */
    public static final Currency USD = Currency.getInstance("USD");

    /**
     * Euro.
     */
    public static final Currency EUR = Currency.getInstance("EUR");

    /**
     * ISO currency codes consist of exactly three ASCII letters.
     */
    private static final Pattern ISO_CODE = Pattern.compile("[A-Za-z]{3}");

    /**
     * Prevents instantiation of this utility class.
     */
    private CurrencyConstants() {
        // Utility class.
    }

    /**
     * Resolves a recognised ISO currency code with usable minor-unit metadata.
     * Surrounding whitespace and ASCII letter case are normalised; symbols and
     * currency names are not accepted as codes.
     *
     * @param code explicit ISO currency code
     * @return recognised currency
     * @throws IllegalArgumentException if the code is absent, invalid or
     * unsupported
     */
    public static Currency parseCode(String code) {
        if (code == null || !ISO_CODE.matcher(code.strip()).matches()) {
            throw new IllegalArgumentException("Currency must be a three-letter ISO code");
        }
        var normalised = code.strip().toUpperCase(Locale.ROOT);
        return requireSupported(Currency.getInstance(normalised));
    }

    /**
     * Requires a currency with non-negative JDK default fraction digits. This
     * rejects pseudo-currencies with undefined minor units, but does not
     * establish current legal tender status or provider support.
     *
     * @param currency currency to validate
     * @return the supplied currency
     * @throws NullPointerException if the currency is null
     * @throws IllegalArgumentException if minor-unit metadata is undefined
     */
    public static Currency requireSupported(Currency currency) {
        Objects.requireNonNull(currency, "currency");
        if (currency.getDefaultFractionDigits() < 0) {
            throw new IllegalArgumentException(
                    "Currency has undefined minor-unit digits: " + currency.getCurrencyCode());
        }
        return currency;
    }

    /**
     * Resolves source currency without losing whether a default was used. Null
     * or blank source codes are absent. An explicit code always takes
     * precedence over the default; invalid explicit codes are never treated as
     * missing. Provider-specific symbol interpretation belongs to the caller.
     *
     * @param sourceCode explicit ISO code, or null or blank if absent
     * @param datasetDefault authorised fallback currency, or null if none
     * @return resolved currency and its provenance
     * @throws IllegalArgumentException if no currency can be resolved or the
     * selected currency is unsupported
     */
    public static CurrencyResolution resolve(String sourceCode, Currency datasetDefault) {
        if (sourceCode != null && !sourceCode.isBlank()) {
            return new CurrencyResolution(parseCode(sourceCode), false);
        }
        if (datasetDefault == null) {
            throw new IllegalArgumentException("Currency is absent and no dataset default is authorised");
        }
        return new CurrencyResolution(datasetDefault, true);
    }

    /**
     * Checks that a resolved currency matches a fixed-currency destination. A
     * conflict fails rather than relabelling or converting the source amount.
     * Returns the original resolution so its provenance remains available.
     *
     * @param resolution resolved source currency
     * @param expected required destination currency
     * @return original compatible resolution
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if the expected currency is unsupported
     * or differs from the resolved currency
     */
    public static CurrencyResolution requireCurrency(CurrencyResolution resolution, Currency expected) {
        Objects.requireNonNull(resolution, "resolution");
        requireSupported(expected);
        if (!expected.equals(resolution.currency())) {
            throw new IllegalArgumentException("Currency " + resolution.currency().getCurrencyCode()
                    + " conflicts with destination currency " + expected.getCurrencyCode());
        }
        return resolution;
    }
}
