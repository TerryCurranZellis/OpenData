/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.util.Currency;

/**
 * Resolved monetary currency with source/default provenance. This records
 * currency identity, not an amount, rate or exchange conversion.
 *
 * @param currency resolved currency with usable minor-unit metadata
 * @param defaulted true if an authorised dataset default supplied the currency;
 * false if the source supplied the currency
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public record CurrencyResolution(
        Currency currency, 
        boolean defaulted) {

    /**
     * Validates the resolved currency.
     *
     * @throws NullPointerException if currency is null
     * @throws IllegalArgumentException if minor-unit metadata is undefined
     */
    public CurrencyResolution {
        CurrencyConstants.requireSupported(currency);
    }
}
