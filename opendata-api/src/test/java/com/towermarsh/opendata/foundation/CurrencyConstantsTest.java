/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/**
 * Tests currency identity, authorised defaults, provenance and conflict rejection.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class CurrencyConstantsTest {

    /**
     * Checks the common constants and extensible JDK currency support.
     */
    @Test
    void supportsCurrenciesAndMinorUnitMetadata() {
        assertEquals("GBP", CurrencyConstants.GBP.getCurrencyCode());
        assertEquals("USD", CurrencyConstants.USD.getCurrencyCode());
        assertEquals("EUR", CurrencyConstants.EUR.getCurrencyCode());
        for (var currency : List.of(CurrencyConstants.GBP, CurrencyConstants.USD, CurrencyConstants.EUR)) {
            assertEquals(2, currency.getDefaultFractionDigits());
            assertSame(currency, CurrencyConstants.parseCode(currency.getCurrencyCode()));
        }
        assertEquals(0, CurrencyConstants.parseCode("JPY").getDefaultFractionDigits());
        assertEquals(3, CurrencyConstants.parseCode("KWD").getDefaultFractionDigits());
    }

    /**
     * Verifies normalisation is independent of the host locale.
     */
    @Test
    void normalisesCodesIndependentlyOfLocale() {
        var previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertSame(CurrencyConstants.GBP, CurrencyConstants.parseCode(" gbp "));
            assertSame(CurrencyConstants.USD, CurrencyConstants.parseCode("uSd"));
            assertEquals("INR", CurrencyConstants.parseCode("inr").getCurrencyCode());
        }
        finally {
            Locale.setDefault(previous);
        }
    }

    /**
     * Confirms explicit source identity takes precedence and retains provenance.
     */
    @Test
    void prefersExplicitCurrency() {
        var explicit = CurrencyConstants.resolve("eur", CurrencyConstants.GBP);
        assertSame(CurrencyConstants.EUR, explicit.currency());
        assertFalse(explicit.defaulted());
        var withoutDefault = CurrencyConstants.resolve("USD", null);
        assertSame(CurrencyConstants.USD, withoutDefault.currency());
        assertFalse(withoutDefault.defaulted());
        assertFalse(CurrencyConstants.resolve("GBP", CurrencyConstants.GBP).defaulted());
    }

    /**
     * Checks that fallback is authorised and marked rather than silently assumed.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void requiresAnAuthorisedDefault() {
        for (var missing : new String[]{null, "", " ", "\t\n"}) {
            var result = CurrencyConstants.resolve(missing, CurrencyConstants.GBP);
            assertSame(CurrencyConstants.GBP, result.currency());
            assertTrue(result.defaulted());
            assertThrows(IllegalArgumentException.class, () -> CurrencyConstants.resolve(missing, null));
        }
        assertEquals(new CurrencyResolution(CurrencyConstants.USD, true),
                CurrencyConstants.resolve(null, CurrencyConstants.USD));
    }

    /**
     * Rejects invalid explicit codes, ambiguous symbols and undefined minor units.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidExplicitCurrencyWithoutFallback() {
        for (var code : List.of("GB", "GBPP", "G1P", "ZZZ", "US$", "$", "£", "€", "pound", "ＧＢＰ",
                "uſd", "XXX", "XAU", "XTS")) {
            assertThrows(IllegalArgumentException.class, () -> CurrencyConstants.parseCode(code), code);
            assertThrows(IllegalArgumentException.class, () -> CurrencyConstants.resolve(code, CurrencyConstants.GBP), code);
        }
        assertThrows(IllegalArgumentException.class, () -> CurrencyConstants.parseCode(null));
        assertThrows(IllegalArgumentException.class, () -> CurrencyConstants.parseCode(" "));
        assertThrows(IllegalArgumentException.class,
                () -> CurrencyConstants.resolve(null, Currency.getInstance("XXX")));
        assertThrows(IllegalArgumentException.class, () -> new CurrencyResolution(Currency.getInstance("XXX"), false));
        assertThrows(NullPointerException.class, () -> new CurrencyResolution(null, false));
        assertThrows(NullPointerException.class, () -> CurrencyConstants.requireSupported(null));
    }

    /**
     * Checks fixed-currency destination validation and provenance preservation.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsDestinationConflicts() {
        var explicit = CurrencyConstants.resolve("GBP", null);
        var defaulted = CurrencyConstants.resolve(null, CurrencyConstants.GBP);
        assertSame(explicit, CurrencyConstants.requireCurrency(explicit, CurrencyConstants.GBP));
        assertSame(defaulted, CurrencyConstants.requireCurrency(defaulted, CurrencyConstants.GBP));
        assertFalse(explicit.defaulted());
        assertTrue(defaulted.defaulted());
        var foreign = CurrencyConstants.resolve("USD", CurrencyConstants.GBP);
        var conflict = assertThrows(IllegalArgumentException.class,
                () -> CurrencyConstants.requireCurrency(foreign, CurrencyConstants.GBP));
        assertEquals("Currency USD conflicts with destination currency GBP", conflict.getMessage());
        assertThrows(NullPointerException.class, () -> CurrencyConstants.requireCurrency(null, CurrencyConstants.GBP));
        assertThrows(NullPointerException.class, () -> CurrencyConstants.requireCurrency(explicit, null));
        assertThrows(IllegalArgumentException.class,
                () -> CurrencyConstants.requireCurrency(explicit, Currency.getInstance("XXX")));
    }

    /**
     * Verifies immutable resolution can be used concurrently without shared policy.
     */
    @Test
    void resolvesConcurrently() {
        IntStream.range(0, 500).parallel().forEach(index -> {
            var result = CurrencyConstants.resolve(index % 2 == 0 ? "usd" : null, CurrencyConstants.GBP);
            assertEquals(index % 2 == 0 ? CurrencyConstants.USD : CurrencyConstants.GBP, result.currency());
            assertEquals(index % 2 != 0, result.defaulted());
        });
    }
}
