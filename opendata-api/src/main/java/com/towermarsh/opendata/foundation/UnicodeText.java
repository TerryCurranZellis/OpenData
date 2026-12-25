/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.text.Normalizer;
import java.util.Objects;

/**
 * Explicit Unicode validity, storage-capacity and comparison operations.
 * Valid source text is never implicitly normalised or truncated.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class UnicodeText {

    /** Prevents instantiation. */
    private UnicodeText() {
    }

    /**
     * Requires well-formed UTF-16, rejecting isolated high or low surrogates.
     * Preserves whitespace, combining marks and every valid scalar value.
     *
     * @param value required text
     * @param name safe diagnostic field name, not the input value
     * @return unchanged text
     */
    public static String requireWellFormed(String value, String name) {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(name, "name");
        for (var index = 0; index < value.length(); index++) {
            var unit = value.charAt(index);
            if (Character.isHighSurrogate(unit)) {
                if (index + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(index + 1))) {
                    throw new IllegalArgumentException(name + " contains an unpaired UTF-16 surrogate");
                }
                index++;
            } else if (Character.isLowSurrogate(unit)) {
                throw new IllegalArgumentException(name + " contains an unpaired UTF-16 surrogate");
            }
        }
        return value;
    }

    /**
     * Checks a national SQL character capacity in UTF-16 code units.
     * Trailing spaces count; a supplementary character uses two units.
     * No truncation or normalisation is performed.
     *
     * @param value required text
     * @param maximumUnits maximum UTF-16 units, non-negative
     * @param name safe diagnostic field name
     * @return unchanged text
     */
    public static String requireUtf16Capacity(String value, int maximumUnits, String name) {
        requireWellFormed(value, name);
        if (maximumUnits < 0) {
            throw new IllegalArgumentException("maximumUnits must not be negative");
        }
        if (value.length() > maximumUnits) {
            throw new IllegalArgumentException(name + " exceeds " + maximumUnits + " UTF-16 code units");
        }
        return value;
    }

    /**
     * Requires exact representability and byte capacity in a declared charset.
     * Neither best-fit substitutions nor non-round-tripping mappings are accepted.
     *
     * @param value required text
     * @param charset declared storage encoding
     * @param maximumBytes maximum encoded byte count, non-negative
     * @param name safe diagnostic field name
     * @return unchanged text
     */
    public static String requireEncodedCapacity(String value, Charset charset, int maximumBytes, String name) {
        requireWellFormed(value, name);
        Objects.requireNonNull(charset, "charset");
        if (maximumBytes < 0) {
            throw new IllegalArgumentException("maximumBytes must not be negative");
        }
        try {
            var bytes = TextEncoding.encode(value, charset);
            if (bytes.length > maximumBytes) {
                throw new IllegalArgumentException(name + " exceeds " + maximumBytes + " encoded bytes");
            }
            if (!value.equals(TextEncoding.decode(bytes, charset))) {
                throw new IllegalArgumentException(name + " cannot round-trip in " + charset.name());
            }
            return value;
        } catch (CharacterCodingException exception) {
            throw new IllegalArgumentException(name + " cannot be represented in " + charset.name(), exception);
        }
    }

    /**
     * Produces an NFC comparison representation. Call only for explicitly
     * selected comparison fields, never for raw source values or secrets.
     *
     * @param value required text
     * @return canonically composed comparison text
     */
    public static String nfcForComparison(String value) {
        return Normalizer.normalize(requireWellFormed(value, "comparison text"), Normalizer.Form.NFC);
    }

    /**
     * Bounds an already derived diagnostic message by UTF-16 capacity.
     * Never splits a valid surrogate pair. Isolated surrogates in exception
     * text are explicitly replaced by U+FFFD so reporting the original
     * failure cannot itself fail. This is not a source-data repair operation
     * or a grapheme-cluster truncation algorithm.
     *
     * @param value nullable diagnostic text
     * @param maximumUnits non-negative UTF-16 capacity
     * @return bounded diagnostic text, or null for null input
     */
    public static String diagnosticPrefix(String value, int maximumUnits) {
        if (maximumUnits < 0) {
            throw new IllegalArgumentException("maximumUnits must not be negative");
        }
        if (value == null) {
            return null;
        }
        var result = new StringBuilder(Math.min(value.length(), maximumUnits));
        for (var index = 0; index < value.length() && result.length() < maximumUnits; index++) {
            var unit = value.charAt(index);
            if (Character.isHighSurrogate(unit) && index + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(index + 1))) {
                if (maximumUnits - result.length() < 2) {
                    break;
                }
                result.append(unit).append(value.charAt(++index));
            } else {
                result.append(Character.isSurrogate(unit) ? '\uFFFD' : unit);
            }
        }
        return result.toString();
    }
}
