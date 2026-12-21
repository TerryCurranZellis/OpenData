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
 * @version 4.5.1
 */
class TypedJsonParserTest {

    private final JsonParserService parser = new JsonDataParser();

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
}
