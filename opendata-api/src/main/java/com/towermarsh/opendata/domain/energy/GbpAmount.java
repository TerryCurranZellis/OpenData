/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.domain.energy;

import static com.towermarsh.opendata.foundation.CurrencyConstants.GBP;

import com.towermarsh.opendata.foundation.CurrencyConstants;
import com.towermarsh.opendata.foundation.CurrencyResolution;
import com.towermarsh.opendata.foundation.DataValues;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An exact major-unit amount parsed under a UK energy dataset's GBP contract.
 * The transient resolution preserves explicit versus dataset-default provenance.
 * This is not a generic money type and performs neither rounding nor conversion.
 *
 * @param amount exact amount in pounds
 * @param resolution validated GBP currency and its provenance
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public record GbpAmount(BigDecimal amount, CurrencyResolution resolution) {

    /** Currency marker: an ISO code or a currency symbol with an optional ASCII prefix. */
    private static final String MARKER = "(?:[A-Za-z]{0,3}\\p{Sc}|[A-Za-z]{3})";

    /** Decimal candidate; grouping is validated by DataValues after capture. */
    private static final String NUMBER = "[0-9.,]+(?:[eE][+-]?[0-9]+)?";

    /**
     * Explicit prefix-labelled amount candidate for extraction from statement text.
     * This non-capturing fragment must be followed by a token boundary; matching
     * it alone does not establish that the marker or amount is valid.
     */
    public static final String EXPLICIT_TOKEN = "[+-]?\\s*" + MARKER + "\\s*[+-]?" + NUMBER;

    /** Anchored parsing grammar with an optional currency prefix. */
    private static final Pattern AMOUNT = Pattern.compile(
            "([+-]?)\\s*(" + MARKER + ")?\\s*([+-]?)(" + NUMBER + ")");

    /**
     * Validates the amount and the fixed GBP contract.
     *
     * @throws NullPointerException if a component is null
     * @throws IllegalArgumentException if the resolved currency is not GBP
     */
    public GbpAmount {
        Objects.requireNonNull(amount, "amount");
        CurrencyConstants.requireCurrency(resolution, GBP);
    }

    /**
     * Parses an entire amount token with optional sign before or after a currency
     * prefix. The UK dataset identifies the pound symbol as GBP. Bare amounts
     * are accepted only when the caller explicitly authorises the GBP default.
     * Other codes and symbols are rejected, not silently relabelled.
     *
     * @param text complete monetary token
     * @param allowDatasetDefault whether a bare number may mean GBP
     * @return exact GBP amount and currency provenance
     * @throws IllegalArgumentException if the token, currency or grouping is invalid
     * @throws NullPointerException if text is null
     */
    public static GbpAmount parse(String text, boolean allowDatasetDefault) {
        var matcher = AMOUNT.matcher(Objects.requireNonNull(text, "text").strip());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid GBP monetary token");
        }
        var before = matcher.group(1);
        var after = matcher.group(3);
        if (!before.isEmpty() && !after.isEmpty()) {
            throw new IllegalArgumentException("Repeated monetary sign");
        }
        var code = currencyCode(matcher.group(2));
        var resolution = CurrencyConstants.requireCurrency(
                CurrencyConstants.resolve(code, allowDatasetDefault ? GBP : null), GBP);
        return new GbpAmount(DataValues.parseGroupedDecimal(before + after + matcher.group(4)), resolution);
    }

    /**
     * Maps explicit unambiguous markers in this domain to currency codes.
     * Other symbols are ambiguous or unsupported and must not become defaults.
     *
     * @param marker captured currency prefix, or null if absent
     * @return explicit ISO code, or null if absent
     */
    private static String currencyCode(String marker) {
        if (marker == null) {
            return null;
        }
        return switch (marker) {
            case "£" -> "GBP";
            case "€" -> "EUR";
            case "US$" -> "USD";
            default -> {
                if (!marker.matches("[A-Za-z]{3}")) {
                    throw new IllegalArgumentException("Ambiguous or unsupported currency symbol");
                }
                yield marker;
            }
        };
    }
}
