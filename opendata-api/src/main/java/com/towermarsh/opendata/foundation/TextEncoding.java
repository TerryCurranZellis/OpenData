/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PushbackInputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;

/**
 * Strict, explicit byte/text conversions and bounded Unicode BOM handling.
 * Charset selection and format-specific policy belong to the caller. No
 * host-default encoding, heuristic detection or Unicode normalisation is
 * applied. The decoder and encoder instances are never shared.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public final class TextEncoding {

    /**
     * Prevents instantiation.
     */
    private TextEncoding() {
        // Utility class.
    }

    /**
     * Creates a fresh decoder that reports malformed and unmappable input.
     *
     * @param charset explicit source charset
     * @return new strict decoder
     */
    public static CharsetDecoder decoder(Charset charset) {
        return Objects.requireNonNull(charset, "charset").newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
    }

    /**
     * Creates a fresh encoder that reports malformed and unmappable input.
     *
     * @param charset explicit destination charset
     * @return new strict encoder
     */
    public static CharsetEncoder encoder(Charset charset) {
        return Objects.requireNonNull(charset, "charset").newEncoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
    }

    /**
     * Decodes the entire byte array using the specified charset. BOM behaviour
     * is that of the selected charset; no extra stripping.
     *
     * @param bytes source bytes, unchanged
     * @param charset explicit source charset
     * @return decoded text
     * @throws CharacterCodingException if input is malformed or unmappable
     */
    public static String decode(byte[] bytes, Charset charset) throws CharacterCodingException {
        return decoder(charset).decode(ByteBuffer.wrap(Objects.requireNonNull(bytes, "bytes"))).toString();
    }

    /**
     * Encodes the entire string without substituting characters. The selected
     * charset controls whether a signature is emitted. For BOM-free UTF-8
     * output use StandardCharsets.UTF_8.
     *
     * @param text source text
     * @param charset explicit destination charset
     * @return newly allocated encoded bytes
     * @throws CharacterCodingException if input is malformed or unmappable
     */
    public static byte[] encode(String text, Charset charset) throws CharacterCodingException {
        var buffer = encoder(charset).encode(CharBuffer.wrap(Objects.requireNonNull(text, "text")));
        var result = new byte[buffer.remaining()];
        buffer.get(result);
        return result;
    }

    /**
     * Creates a strict buffered reader without additional BOM processing.
     * Closing the reader closes the supplied input stream.
     *
     * @param input source stream
     * @param charset explicit source charset
     * @return buffered reader owned by the caller
     */
    public static BufferedReader reader(InputStream input, Charset charset) {
        return new BufferedReader(new InputStreamReader(Objects.requireNonNull(input, "input"), decoder(charset)));
    }

    /**
     * Creates a strict buffered writer using the selected charset's own
     * signature behaviour. Closing the writer closes the output stream. Coding
     * failures may surface when flushing or closing; publish output only after
     * a successful close.
     *
     * @param output destination stream
     * @param charset explicit destination charset
     * @return buffered writer owned by the caller
     */
    public static BufferedWriter writer(OutputStream output, Charset charset) {
        return new BufferedWriter(new OutputStreamWriter(Objects.requireNonNull(output, "output"), encoder(charset)));
    }

    /**
     * Decodes a UTF-8 document, accepting one optional initial UTF-8 BOM.
     * Conflicting Unicode signatures and malformed input fail. The input
     * bytes are unchanged and an embedded FEFF is preserved.
     *
     * @param bytes complete document bytes
     * @return decoded document text
     * @throws IOException if the signature conflicts or the input is malformed
     * @since 4.6.0
     */
    public static String decodeUtf8(byte[] bytes) throws IOException {
        Objects.requireNonNull(bytes, "bytes");
        var mark = ByteOrderMark.detect(bytes);
        requireUtf8Bom(mark);
        var offset = mark.map(ByteOrderMark::length).orElse(0);
        return decoder(StandardCharsets.UTF_8).decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset)).toString();
    }

    /**
     * Opens a strict UTF-8 document reader, accepting one optional initial
     * UTF-8 BOM. A conflicting signature fails. Closing a returned reader
     * closes the source. If opening fails, the caller owns source cleanup.
     *
     * @param input source positioned at the start of the document
     * @return buffered UTF-8 reader
     * @throws IOException if signature inspection or validation fails
     * @since 4.6.0
     */
    public static BufferedReader utf8Reader(InputStream input) throws IOException {
        var source = new PushbackInputStream(Objects.requireNonNull(input, "input"), ByteOrderMark.MAX_LENGTH);
        requireUtf8Bom(consumeBom(source));
        return reader(source, StandardCharsets.UTF_8);
    }

    /**
     * Opens a document reader with an explicit source charset and optional
     * compatible BOM. Native UTF-32 decoders consume their own signature.
     * The caller closes the input if opening fails.
     *
     * @param input source at its beginning
     * @param charset declared source charset
     * @return strict reader
     * @throws IOException if a BOM conflicts or inspection fails
     * @since 4.6.0
     */
    public static BufferedReader documentReader(InputStream input, Charset charset) throws IOException {
        Objects.requireNonNull(charset, "charset");
        var source = new java.io.BufferedInputStream(Objects.requireNonNull(input, "input"));
        source.mark(ByteOrderMark.MAX_LENGTH);
        var mark = ByteOrderMark.detect(source.readNBytes(ByteOrderMark.MAX_LENGTH));
        source.reset();
        try {
            var resolved = resolveCharset(mark, charset, null);
            if (mark.isPresent() && !resolved.name().startsWith("UTF-32")) {
                source.skipNBytes(mark.orElseThrow().length());
            }
            return reader(source, resolved);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Document BOM conflicts with declared charset " + charset.name(), exception);
        }
    }

    /**
     * Rejects Unicode signatures inconsistent with a fixed UTF-8 contract.
     *
     * @param mark observed signature, or empty
     * @throws IOException if a non-UTF-8 signature is present
     */
    private static void requireUtf8Bom(Optional<ByteOrderMark> mark) throws IOException {
        if (mark.isPresent() && mark.orElseThrow() != ByteOrderMark.UTF_8) {
            throw new IOException("Unicode BOM conflicts with required UTF-8 encoding: " + mark.orElseThrow().name());
        }
    }

    /**
     * Reads and consumes only a recognised leading Unicode signature. All other
     * inspected bytes are pushed back in their original order. The stream must
     * have at least four bytes of free pushback capacity and be positioned at
     * the start of the text. No stream is closed here. Use only when the format
     * permits removing a signature. Some native decoders, notably JDK UTF-32
     * decoders, also consume a leading FEFF; retain the original signature for
     * those decoders when a subsequent leading FEFF is meaningful text. After
     * an I/O failure the caller must not assume the position is intact.
     *
     * @param input pushback stream with at least four bytes of free capacity
     * @return recognised mark, or empty with all inspected bytes restored
     * @throws IOException if reading or restoring bytes fails
     */
    public static Optional<ByteOrderMark> consumeBom(PushbackInputStream input) throws IOException {
        Objects.requireNonNull(input, "input");
        var prefix = input.readNBytes(ByteOrderMark.MAX_LENGTH);
        var mark = ByteOrderMark.detect(prefix);
        var consumed = mark.map(ByteOrderMark::length).orElse(0);
        input.unread(prefix, consumed, prefix.length - consumed);
        return mark;
    }

    /**
     * Resolves a charset from an optional leading signature, explicit
     * declaration and authorised fallback. A matching BOM selects explicit
     * endianness for a generic UTF-16 or UTF-32 declaration. A conflicting
     * declaration fails. The fallback is used only if no BOM or declaration
     * exists, and may be null when no fallback is authorised.
     *
     * @param mark observed signature, or empty
     * @param declared explicitly declared charset, or null if absent
     * @param fallback authorised default, or null if absent
     * @return effective charset
     * @throws IllegalArgumentException if the declaration conflicts or no
     * charset can be resolved
     */
    public static Charset resolveCharset(Optional<ByteOrderMark> mark, Charset declared, Charset fallback) {
        Objects.requireNonNull(mark, "mark");
        if (mark.isEmpty()) {
            if (declared != null) {
                return declared;
            }
            if (fallback != null) {
                return fallback;
            }
            throw new IllegalArgumentException("No charset declaration, BOM or authorised default");
        }
        var observed = mark.orElseThrow().charset();
        if (declared != null && !declared.equals(observed) && !matchesUnicodeFamily(declared, observed)) {
            throw new IllegalArgumentException("Charset " + declared.name() + " conflicts with BOM " + observed.name());
        }
        return observed;
    }

    /**
     * Checks generic Unicode declarations against BOM-selected endianness.
     *
     * @param declared declared charset
     * @param observed signature-selected charset
     * @return true only for the matching generic Unicode family
     */
    private static boolean matchesUnicodeFamily(Charset declared, Charset observed) {
        var name = declared.name();
        var actual = observed.name();
        return ("UTF-16".equals(name) && ("UTF-16BE".equals(actual) || "UTF-16LE".equals(actual)))
                || ("UTF-32".equals(name) && ("UTF-32BE".equals(actual) || "UTF-32LE".equals(actual)));
    }
}
