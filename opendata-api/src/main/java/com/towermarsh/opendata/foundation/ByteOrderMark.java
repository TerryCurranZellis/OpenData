/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.nio.charset.Charset;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

/**
 * Recognised Unicode byte-order marks at the start of a text stream. Longer
 * signatures are checked first: FF FE 00 00 is interpreted as UTF-32LE, not
 * UTF-16LE followed by a null character. Recognition is not general charset
 * detection and must only be used where the format permits a BOM.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public enum ByteOrderMark {

    /**
     * UTF-32 big-endian signature.
     */
    UTF_32_BE("0000feff", "UTF-32BE"),
    /**
     * UTF-32 little-endian signature.
     */
    UTF_32_LE("fffe0000", "UTF-32LE"),
    /**
     * UTF-8 signature.
     */
    UTF_8("efbbbf", "UTF-8"),
    /**
     * UTF-16 big-endian signature.
     */
    UTF_16_BE("feff", "UTF-16BE"),
    /**
     * UTF-16 little-endian signature.
     */
    UTF_16_LE("fffe", "UTF-16LE");

    /**
     * Maximum number of bytes required for signature recognition.
     */
    public static final int MAX_LENGTH = 4;

    /**
     * Lowercase hexadecimal signature, stored without mutable byte arrays.
     */
    private final String signature;

    /**
     * Canonical charset name, resolved only when needed.
     */
    private final String charsetName;

    /**
     * Defines a recognised signature and its charset.
     *
     * @param signature lowercase hexadecimal signature
     * @param charsetName JDK charset name
     */
    ByteOrderMark(String signature, String charsetName) {
        this.signature = signature;
        this.charsetName = charsetName;
    }

    /**
     * Returns the exact signature length.
     *
     * @return number of signature bytes
     */
    public int length() {
        return signature.length() / 2;
    }

    /**
     * Returns the charset identified by this signature.
     *
     * @return explicit charset, including endianness where applicable
     * @throws java.nio.charset.UnsupportedCharsetException if the JDK lacks the
     * charset
     */
    public Charset charset() {
        return Charset.forName(charsetName);
    }

    /**
     * Recognises a complete signature at the beginning of the supplied bytes.
     * Does not mutate the input or examine bytes beyond the longest signature.
     *
     * @param prefix initial bytes, possibly shorter than four bytes
     * @return recognised mark, or empty if no complete signature matches
     * @throws NullPointerException if prefix is null
     */
    public static Optional<ByteOrderMark> detect(byte[] prefix) {
        Objects.requireNonNull(prefix, "prefix");
        var hex = HexFormat.of().formatHex(prefix, 0, Math.min(prefix.length, MAX_LENGTH));
        for (var mark : values()) {
            if (hex.startsWith(mark.signature)) {
                return Optional.of(mark);
            }
        }
        return Optional.empty();
    }
}
