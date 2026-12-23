/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.domain.energy;

import static com.towermarsh.opendata.foundation.CurrencyConstants.GBP;
import static com.towermarsh.opendata.foundation.CurrencyConstants.USD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.foundation.CurrencyResolution;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Verifies the fixed GBP parsing contract shared by UK energy providers.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class GbpAmountTest {

    /** Checks explicit labels and exact signed decimal values. */
    @Test
    void parsesExplicitGbp() {
        for (var token : List.of("£1,234.567891", "GBP 1,234.567891", "gbp 1234.567891", "+£1234.567891")) {
            var result = GbpAmount.parse(token, false);
            assertEquals(new BigDecimal("1234.567891"), result.amount());
            assertEquals(GBP, result.resolution().currency());
            assertFalse(result.resolution().defaulted());
        }
        for (var token : List.of("-£1,234.50", "£-1,234.50", "-GBP 1234.50", "GBP -1234.50")) {
            assertEquals(new BigDecimal("-1234.50"), GbpAmount.parse(token, false).amount());
        }
    }

    /** Checks explicit authorisation and retention of default provenance. */
    @Test
    void permitsOnlyAuthorisedDefaults() {
        var result = GbpAmount.parse("1234.500000", true);
        assertEquals(new BigDecimal("1234.500000"), result.amount());
        assertTrue(result.resolution().defaulted());
        assertEquals(GBP, result.resolution().currency());
        assertFalse(GbpAmount.parse("£1234.50", true).resolution().defaulted());
        assertThrows(IllegalArgumentException.class, () -> GbpAmount.parse("1234.50", false));
    }

    /** Rejects conflicting or ambiguous currency rather than falling back to GBP. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsConflictingCurrency() {
        for (var token : List.of("USD 1", "EUR 1", "JPY 1", "US$1", "$1", "€1", "¥1", "ZZZ 1",
                "XXX 1", "£1 USD", "GBP €1")) {
            assertThrows(IllegalArgumentException.class, () -> GbpAmount.parse(token, true), token);
            assertThrows(IllegalArgumentException.class, () -> GbpAmount.parse(token, false), token);
        }
        assertThrows(IllegalArgumentException.class,
                () -> new GbpAmount(BigDecimal.ONE, new CurrencyResolution(USD, false)));
    }

    /** Rejects malformed values without removing significant digits or signs. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMalformedAmounts() {
        for (var token : List.of("-£-1", "+£-1", "£12,34.56", "£", "", "£NaN", "£1.2.3")) {
            assertThrows(IllegalArgumentException.class, () -> GbpAmount.parse(token, true), token);
        }
        assertThrows(NullPointerException.class, () -> GbpAmount.parse(null, true));
        assertThrows(NullPointerException.class, () -> new GbpAmount(null, new CurrencyResolution(GBP, false)));
    }

    /** Checks the extraction fragment captures complete labelled candidates. */
    @Test
    void capturesFullExplicitToken() {
        var pattern = Pattern.compile("Total Charges\\s+(" + GbpAmount.EXPLICIT_TOKEN + ")(?=\\s|$)");
        for (var token : List.of("-£1,234.567891", "GBP -1,234.567891", "US$1,234.567891", "€1,234.567891")) {
            var matcher = pattern.matcher("Total Charges " + token + " Next section");
            assertTrue(matcher.find());
            assertEquals(token, matcher.group(1));
        }
    }
}
