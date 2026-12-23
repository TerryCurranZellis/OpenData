/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.towermarsh.opendata.parsing.JsonParserService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests typed JSON binding and dynamic source navigation.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class TypedJsonParserTest {

    /** Typed JSON parsing service under test. */
    private final JsonParserService parser = new JsonDataParser();

    /** Temporary directory for JSON document fixtures. */
    @TempDir
    Path directory;

    /**
     * Verifies typed document and list binding from files and strings.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void readsTypedDocumentsAndArrays() throws IOException {
        var json
                = """
                [{"name":"Alpha","value":3},{"name":"Beta","value":2}]
                """;
        var file = directory.resolve("records.json");
        Files.writeString(file, json);
        var expected = List.of(new Sample("Alpha", 3), new Sample("Beta", 2));
        List<Sample> records = parser.readList(file, Sample.class);
        assertEquals(expected, records);
        assertEquals(expected, parser.readList(json, Sample.class));
        assertThrows(UnsupportedOperationException.class, () -> records.add(new Sample("Other", 1)));
        var document
                = """
                {"name":"Alpha","value":3}
                """;
        Files.writeString(file, document);
        assertEquals(expected.get(0), parser.readDocument(file, Sample.class));
        assertEquals(expected.get(0), parser.readDocument(document, Sample.class));
        Files.delete(file);
    }

    /**
     * Verifies nested values, scalar conversion and absent fields.
     */
    @Test
    void readsDynamicTree() throws IOException {
        var root = parser.readTree("""
                {"success":true,"result":{"resources":[{"name":"CSV","active":1},{"name":null}]}}
                """);
        assertTrue(root.field("success").booleanValue(false));
        var resources = root.field("result").field("resources").elements();
        assertEquals(2, resources.size());
        assertEquals("CSV", resources.get(0).field("name").text(""));
        assertTrue(resources.get(0).field("active").booleanValue(false));
        assertEquals("fallback", resources.get(1).field("name").text("fallback"));
        assertFalse(root.field("missing").booleanValue(false));
        assertTrue(root.field("missing").elements().isEmpty());
    }

    /**
     * Verifies malformed JSON and non-array roots are rejected.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidJson() {
        assertThrows(IOException.class, () -> parser.readDocument("{", Sample.class));
        assertThrows(IOException.class, () -> parser.readList("{}", Sample.class));
        assertThrows(IOException.class, () -> parser.readList("null", Sample.class));
        assertThrows(IOException.class, () -> parser.readTree("{"));
    }

    /**
     * Target record for typed binding tests.
     */
    public record Sample(String name, int value) {

    }

    /**
     * Checks that file and string bindings preserve valid Unicode, including an embedded FEFF.
     *
     * @throws IOException if valid JSON cannot be written or read
     */
    @Test
    void preservesUnicodeJson() throws IOException {
        var file = directory.resolve("unicode.json");
        var name = "Llŷn cafe\u0301 中文 \uD83D\uDE80 £€ a\uFEFFb";
        var json = "{\"name\":\"" + name + "\",\"value\":1}";
        for (var prefix : List.of("", "\uFEFF")) {
            Files.writeString(file, prefix + json);
            assertEquals(new Sample(name, 1), parser.readDocument(file, Sample.class));
            Files.writeString(file, prefix + "[" + json + "]");
            assertEquals(List.of(new Sample(name, 1)), parser.readList(file, Sample.class));
        }
        assertEquals(name, parser.readTree(json).field("name").text(""));
        assertEquals(new Sample(name, 1), parser.readDocument(json, Sample.class));
    }

    /**
     * Enforces the fixed UTF-8 file contract and complete-document parsing.
     *
     * @throws IOException if the fixture cannot be written
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidJsonEncodingAndTrailingDocuments() throws IOException {
        var file = directory.resolve("invalid-encoding.json");
        for (var hex : List.of("fffe7b007d00", "7b226e616d65223a22ff227d", "7b7dff")) {
            Files.write(file, java.util.HexFormat.of().parseHex(hex));
            assertThrows(IOException.class, () -> parser.readDocument(file, Sample.class));
        }
        assertThrows(IOException.class, () -> parser.readTree("{} {}"));
        assertThrows(IOException.class, () -> parser.readList("[] []", Sample.class));
    }

    /**
     * Rejects escaped surrogate errors in field names and values for all binding paths.
     *
     * @throws IOException if the fixture cannot be written
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMalformedDecodedUnicode() throws IOException {
        var file = directory.resolve("invalid-escape.json");
        for (var json : List.of("{\"name\":\"\\uD800\",\"value\":1}",
                "{\"name\":\"\\uDC00\",\"value\":1}", "{\"\\uD800\":\"value\"}",
                "{\"name\":\"\uD800\",\"value\":1}")) {
            assertThrows(IOException.class, () -> parser.readTree(json));
            assertThrows(IOException.class, () -> parser.readDocument(json, Sample.class));
            assertThrows(IOException.class, () -> parser.readList("[" + json + "]", Sample.class));
        }
        Files.writeString(file, "[{\"name\":\"\\uD800\",\"value\":1}]");
        assertThrows(IOException.class, () -> parser.readList(file, Sample.class));
        Files.writeString(file, "{\"name\":\"\\uDC00\",\"value\":1}");
        assertThrows(IOException.class, () -> parser.readDocument(file, Sample.class));
        Files.writeString(file, "[{\"name\":\"\\uD800\",\"value\":\"1\"}]");
        assertThrows(com.towermarsh.opendata.exception.ImportException.class,
                () -> new JsonDataParser().parse(file));
    }

    /** Unknown nested values must still be validated when typed binding skips them. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesSkippedNestedJsonAndExactNumbers() throws IOException {
        var malformed = "{\"name\":\"ok\",\"value\":1,\"ignored\":{\"nested\":[\"\\uD800\"]}}";
        assertThrows(IOException.class, () -> parser.readDocument(malformed, IgnoredFields.class));
        var valid = "{\"name\":\"cafe\\u0301 \\uD83D\\uDE80\",\"value\":1}";
        assertEquals(new Sample("cafe\u0301 \uD83D\uDE80", 1), parser.readDocument(valid, Sample.class));
        var numeric = "{\"amount\":1234567890123.123456}";
        assertEquals(new java.math.BigDecimal("1234567890123.123456"),
                parser.readDocument(numeric, ExactAmount.class).amount());
    }

    /** Typed fixture with deliberately ignored unknown fields. */
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record IgnoredFields(String name, int value) {
    }

    /** Typed fixture whose precision must survive validation. */
    public record ExactAmount(java.math.BigDecimal amount) {
    }
}
