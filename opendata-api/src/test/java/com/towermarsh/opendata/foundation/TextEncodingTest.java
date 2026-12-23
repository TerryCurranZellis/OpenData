/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_16;
import static java.nio.charset.StandardCharsets.UTF_16BE;
import static java.nio.charset.StandardCharsets.UTF_16LE;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PushbackInputStream;
import java.io.StringWriter;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Verifies strict charset conversion and opt-in, bounded BOM handling.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class TextEncodingTest {

    /** Text containing combining marks, supplementary characters and an embedded FEFF. */
    private static final String MULTILINGUAL = "Llŷn café cafe\u0301 Ελληνικά 中文 \uD83D\uDE80 £€\uFEFF";

    /** Tests exact byte/text round trips without normalisation or a host default. */
    @Test
    void roundTripsUnicode() throws CharacterCodingException {
        for (var charset : List.of(UTF_8, UTF_16, UTF_16LE, UTF_16BE)) {
            var encoded = TextEncoding.encode(MULTILINGUAL, charset);
            assertArrayEquals(MULTILINGUAL.getBytes(charset), encoded);
            assertEquals(MULTILINGUAL, TextEncoding.decode(encoded, charset));
        }
        assertEquals("\uFEFFhello", TextEncoding.decode(bytes("efbbbf68656c6c6f"), UTF_8));
    }

    /** Distinguishes legacy encodings whose byte repertoires overlap. */
    @Test
    void preservesLegacyCharsetDifferences() throws CharacterCodingException {
        var windows = Charset.forName("windows-1252");
        var sample = bytes("8093949697");
        assertEquals("€“”–—", TextEncoding.decode(sample, windows));
        assertEquals("\u0080\u0093\u0094\u0096\u0097", TextEncoding.decode(sample, ISO_8859_1));
        assertArrayEquals(sample, TextEncoding.encode("€“”–—", windows));
        var central = Charset.forName("windows-1250");
        var text = "Łódź Žilina";
        assertEquals(text, TextEncoding.decode(TextEncoding.encode(text, central), central));
    }

    /** Rejects malformed byte sequences, unmappable characters and unpaired surrogates. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidInput() {
        for (var hex : List.of("c0af", "e282", "eda080", "f4908080", "ff")) {
            assertThrows(CharacterCodingException.class, () -> TextEncoding.decode(bytes(hex), UTF_8));
        }
        assertThrows(CharacterCodingException.class, () -> TextEncoding.decode(bytes("00"), UTF_16BE));
        assertThrows(CharacterCodingException.class, () -> TextEncoding.decode(bytes("d800"), UTF_16BE));
        assertThrows(CharacterCodingException.class, () -> TextEncoding.decode(bytes("80"), US_ASCII));
        assertThrows(CharacterCodingException.class, () -> TextEncoding.encode("€", ISO_8859_1));
        assertThrows(CharacterCodingException.class, () -> TextEncoding.encode("é", US_ASCII));
        for (var invalid : List.of("\uD800", "\uDC00", "prefix\uD800suffix")) {
            assertThrows(CharacterCodingException.class, () -> TextEncoding.encode(invalid, UTF_8));
        }
    }

    /** Each caller receives a separate, strict decoder or encoder. */
    @Test
    void createsIndependentCodecs() {
        var decoder = TextEncoding.decoder(UTF_8);
        var encoder = TextEncoding.encoder(UTF_8);
        assertEquals(CodingErrorAction.REPORT, decoder.malformedInputAction());
        assertEquals(CodingErrorAction.REPORT, decoder.unmappableCharacterAction());
        assertEquals(CodingErrorAction.REPORT, encoder.malformedInputAction());
        assertEquals(CodingErrorAction.REPORT, encoder.unmappableCharacterAction());
        assertNotSame(decoder, TextEncoding.decoder(UTF_8));
        assertNotSame(encoder, TextEncoding.encoder(UTF_8));
    }

    /** Recognises complete signatures and gives the longer UTF-32 signature precedence. */
    @Test
    void recognisesBomSignatures() {
        assertEquals(Optional.of(ByteOrderMark.UTF_8), ByteOrderMark.detect(bytes("efbbbf61")));
        assertEquals(Optional.of(ByteOrderMark.UTF_16_BE), ByteOrderMark.detect(bytes("feff")));
        assertEquals(Optional.of(ByteOrderMark.UTF_16_LE), ByteOrderMark.detect(bytes("fffe")));
        assertEquals(Optional.of(ByteOrderMark.UTF_32_BE), ByteOrderMark.detect(bytes("0000feff")));
        assertEquals(Optional.of(ByteOrderMark.UTF_32_LE), ByteOrderMark.detect(bytes("fffe0000")));
        for (var hex : List.of("", "ef", "efbb", "fe", "00", "0000fe", "61efbbbf")) {
            assertTrue(ByteOrderMark.detect(bytes(hex)).isEmpty());
        }
    }

    /** Consumes only a leading BOM and preserves all non-signature bytes. */
    @Test
    void preservesBytesDuringBomConsumption() throws IOException {
        for (var hex : List.of("", "61", "6162636465", "efbb", "61efbbbf")) {
            var original = bytes(hex);
            try (var input = pushback(original)) {
                assertTrue(TextEncoding.consumeBom(input).isEmpty());
                assertArrayEquals(original, input.readAllBytes());
            }
        }
        try (var input = pushback(bytes("efbbbf61efbbbf62"))) {
            assertEquals(Optional.of(ByteOrderMark.UTF_8), TextEncoding.consumeBom(input));
            assertArrayEquals(bytes("61efbbbf62"), input.readAllBytes());
        }
        try (var input = pushback(bytes("fffe6100"))) {
            assertEquals(Optional.of(ByteOrderMark.UTF_16_LE), TextEncoding.consumeBom(input));
            assertArrayEquals(bytes("6100"), input.readAllBytes());
        }
        try (var input = pushback(bytes("fffe0000"))) {
            assertEquals(Optional.of(ByteOrderMark.UTF_32_LE), TextEncoding.consumeBom(input));
            assertEquals(-1, input.read());
        }
    }

    /** Resolves declared, BOM-selected and fallback encodings without guessing. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void resolvesCharsetOrRejectsConflicts() {
        assertEquals(UTF_8, TextEncoding.resolveCharset(Optional.empty(), null, UTF_8));
        assertEquals(ISO_8859_1, TextEncoding.resolveCharset(Optional.empty(), ISO_8859_1, UTF_8));
        assertEquals(UTF_8, TextEncoding.resolveCharset(Optional.of(ByteOrderMark.UTF_8), null, ISO_8859_1));
        assertEquals(UTF_16LE, TextEncoding.resolveCharset(Optional.of(ByteOrderMark.UTF_16_LE), UTF_16, null));
        assertEquals(UTF_16BE, TextEncoding.resolveCharset(Optional.of(ByteOrderMark.UTF_16_BE), UTF_16BE, null));
        assertThrows(IllegalArgumentException.class, () -> TextEncoding.resolveCharset(Optional.empty(), null, null));
        assertThrows(IllegalArgumentException.class,
                () -> TextEncoding.resolveCharset(Optional.of(ByteOrderMark.UTF_8), ISO_8859_1, null));
        assertThrows(IllegalArgumentException.class,
                () -> TextEncoding.resolveCharset(Optional.of(ByteOrderMark.UTF_16_LE), UTF_16BE, null));
        if (Charset.isSupported("UTF-32")) {
            assertEquals(Charset.forName("UTF-32LE"),
                    TextEncoding.resolveCharset(Optional.of(ByteOrderMark.UTF_32_LE), Charset.forName("UTF-32"), null));
        }
    }

    /** Tests streaming Unicode across small writes and reader buffer boundaries. */
    @Test
    void streamsWithoutLoss() throws IOException {
        var text = ("a".repeat(8191) + MULTILINGUAL).repeat(3);
        var output = new ByteArrayOutputStream();
        try (var writer = TextEncoding.writer(output, UTF_8)) {
            for (var index = 0; index < text.length(); index++) {
                writer.write(text.charAt(index));
            }
        }
        assertArrayEquals(text.getBytes(UTF_8), output.toByteArray());
        try (var reader = TextEncoding.reader(new ByteArrayInputStream(output.toByteArray()), UTF_8)) {
            var decoded = new StringWriter();
            reader.transferTo(decoded);
            assertEquals(text, decoded.toString());
        }
    }

    /** Tests BOM resolution with a source that returns just one byte per read. */
    @Test
    void preservesEmbeddedFeffAcrossSplitReads() throws IOException {
        var source = new ByteArrayInputStream(bytes("efbbbf61efbbbf62")) {
            /** {@inheritDoc} */
            @Override
            public synchronized int read(byte[] buffer, int offset, int length) {
                return super.read(buffer, offset, Math.min(length, 1));
            }
        };
        try (var input = new PushbackInputStream(source, ByteOrderMark.MAX_LENGTH)) {
            var mark = TextEncoding.consumeBom(input);
            assertEquals(Optional.of(ByteOrderMark.UTF_8), mark);
            var charset = TextEncoding.resolveCharset(mark, UTF_8, null);
            try (var reader = TextEncoding.reader(input, charset)) {
                var text = new StringWriter();
                reader.transferTo(text);
                assertEquals("a\uFEFFb", text.toString());
            }
        }
    }

    /** Coding errors remain visible in streaming reads and final writer close. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void reportsStreamingErrors() throws IOException {
        try (var reader = TextEncoding.reader(new ByteArrayInputStream(bytes("61e282")), UTF_8)) {
            assertThrows(CharacterCodingException.class, () -> reader.transferTo(new StringWriter()));
        }
        assertThrows(CharacterCodingException.class, () -> {
            try (var writer = TextEncoding.writer(new ByteArrayOutputStream(), UTF_8)) {
                writer.write("valid\uD800");
            }
        });
        assertThrows(CharacterCodingException.class, () -> {
            try (var writer = TextEncoding.writer(new ByteArrayOutputStream(), US_ASCII)) {
                writer.write("£");
            }
        });
    }

    /**
     * Creates the bounded pushback stream required by consumeBom.
     *
     * @param value fixture bytes
     * @return pushback stream owned by the test
     */
    private static PushbackInputStream pushback(byte[] value) {
        return new PushbackInputStream(new ByteArrayInputStream(value), ByteOrderMark.MAX_LENGTH);
    }

    /**
     * Converts fixture hexadecimal bytes without a text decoder.
     *
     * @param hex hexadecimal fixture
     * @return corresponding bytes
     */
    private static byte[] bytes(String hex) {
        return HexFormat.of().parseHex(hex);
    }

    /**
     * Fixed UTF-8 document policy accepts a single optional signature only.
     *
     * @throws IOException if valid input cannot be read
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesFixedUtf8Documents() throws IOException {
        for (var hex : List.of("61efbbbf62", "efbbbf61efbbbf62")) {
            var input = bytes(hex);
            assertEquals("a\uFEFFb", TextEncoding.decodeUtf8(input));
            try (var reader = TextEncoding.utf8Reader(new ByteArrayInputStream(input))) {
                var result = new StringWriter();
                reader.transferTo(result);
                assertEquals("a\uFEFFb", result.toString());
            }
            assertArrayEquals(bytes(hex), input);
        }
        assertEquals("", TextEncoding.decodeUtf8(bytes("efbbbf")));
        assertEquals("", TextEncoding.decodeUtf8(bytes("")));
        assertEquals("\uFEFFa", TextEncoding.decodeUtf8(bytes("efbbbfefbbbf61")));
        for (var hex : List.of("fffe6100", "feff0061", "fffe0000", "0000feff", "e282", "efbbbfff")) {
            assertThrows(IOException.class, () -> TextEncoding.decodeUtf8(bytes(hex)));
            assertThrows(IOException.class, () -> {
                try (var reader = TextEncoding.utf8Reader(new ByteArrayInputStream(bytes(hex)))) {
                    reader.transferTo(new StringWriter());
                }
            });
        }
    }

    /**
     * Checks explicit Unicode document readers, including generic endian
     * resolution and preservation of a second FEFF as meaningful text.
     *
     * @throws IOException if valid encoded input cannot be read
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void readsExplicitDocumentCharsets() throws IOException {
        for (var name : List.of("UTF-8", "UTF-16LE", "UTF-16BE", "UTF-32LE", "UTF-32BE")) {
            if (!Charset.isSupported(name)) {
                continue;
            }
            var charset = Charset.forName(name);
            var input = TextEncoding.encode("\uFEFF\uFEFF" + MULTILINGUAL, charset);
            try (var source = new ByteArrayInputStream(input); var reader = TextEncoding.documentReader(source, charset)) {
                var text = new StringWriter();
                reader.transferTo(text);
                assertEquals("\uFEFF" + MULTILINGUAL, text.toString());
            }
        }
        try (var source = new ByteArrayInputStream(bytes("fffe6100"));
                var reader = TextEncoding.documentReader(source, UTF_16)) {
            assertEquals("a", reader.readLine());
        }
        try (var source = new ByteArrayInputStream(bytes("efbbbf61"))) {
            assertThrows(IOException.class, () -> TextEncoding.documentReader(source, ISO_8859_1));
        }
    }
}
