/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks Unicode scalar validity, storage capacities and comparison policy.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class UnicodeTextTest {

    /** Valid source values remain unchanged, including whitespace and FEFF. */
    @Test
    void preservesWellFormedText() {
        var value = " Llŷn cafe\u0301 中文 \uD83D\uDE80 a\uFEFFb ";
        assertSame(value, UnicodeText.requireWellFormed(value, "value"));
        assertSame(value, UnicodeText.requireUtf16Capacity(value, value.length(), "value"));
        assertEquals(value, DataValues.requireNonBlank(value, "required"));
        assertEquals("", UnicodeText.requireUtf16Capacity("", 0, "value"));
    }

    /** All isolated surrogate forms fail without exposing source contents. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMalformedSurrogates() {
        for (var invalid : List.of("\uD800", "\uDC00", "secret\uD800x", "\uD800\uD800", "\uDC00\uD800")) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> UnicodeText.requireWellFormed(invalid, "value"));
            assertEquals("value contains an unpaired UTF-16 surrogate", error.getMessage());
            assertThrows(IllegalArgumentException.class, () -> DataValues.requireNonBlank(invalid, "required"));
        }
    }

    /** NVARCHAR capacity uses code units, not code points or SQL LEN. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void checksStorageCapacity() {
        assertEquals("\uD83D\uDE80", UnicodeText.requireUtf16Capacity("\uD83D\uDE80", 2, "value"));
        assertThrows(IllegalArgumentException.class,
                () -> UnicodeText.requireUtf16Capacity("\uD83D\uDE80", 1, "value"));
        assertThrows(IllegalArgumentException.class,
                () -> UnicodeText.requireUtf16Capacity("a ", 1, "value"));
        assertThrows(IllegalArgumentException.class, () -> UnicodeText.requireUtf16Capacity("", -1, "value"));
    }

    /** Rejects lossy legacy best-fit conversions while accepting CP1252 text. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void requiresLosslessEncodedBytes() {
        var legacy = Charset.forName("windows-1252");
        assertEquals("café £€", UnicodeText.requireEncodedCapacity("café £€", legacy, 7, "value"));
        for (var value : List.of("Llŷn", "cafe\u0301", "中文", "\uD83D\uDE80")) {
            assertThrows(IllegalArgumentException.class,
                    () -> UnicodeText.requireEncodedCapacity(value, legacy, 100, "value"));
        }
        assertThrows(IllegalArgumentException.class,
                () -> UnicodeText.requireEncodedCapacity("café £€", legacy, 6, "value"));
        assertEquals("中文", UnicodeText.requireEncodedCapacity("中文", StandardCharsets.UTF_8, 6, "value"));
        assertThrows(IllegalArgumentException.class,
                () -> UnicodeText.requireEncodedCapacity("中文", StandardCharsets.UTF_8, 5, "value"));
    }

    /** NFC is an explicitly derived view; no compatibility folding is applied. */
    @Test
    void composesOnlyComparisonText() {
        var original = "cafe\u0301 \uFB01 Ａ";
        assertEquals("café \uFB01 Ａ", UnicodeText.nfcForComparison(original));
        assertEquals("cafe\u0301 \uFB01 Ａ", original);
        assertEquals("café", UnicodeText.nfcForComparison("cafe\u0301"));
    }

    /** Derived diagnostics preserve pairs and safely replace malformed units. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void boundsDiagnosticsWithoutSplittingPairs() {
        var value = "a\uD83D\uDE80b";
        assertEquals("", UnicodeText.diagnosticPrefix(value, 0));
        assertEquals("a", UnicodeText.diagnosticPrefix(value, 1));
        assertEquals("a", UnicodeText.diagnosticPrefix(value, 2));
        assertEquals("a\uD83D\uDE80", UnicodeText.diagnosticPrefix(value, 3));
        assertEquals(value, UnicodeText.diagnosticPrefix(value, 4));
        assertEquals("a\uFFFDb\uFFFD", UnicodeText.diagnosticPrefix("a\uD800b\uDC00", 10));
        assertNull(UnicodeText.diagnosticPrefix(null, 10));
        assertThrows(IllegalArgumentException.class, () -> UnicodeText.diagnosticPrefix(value, -1));
    }
}
