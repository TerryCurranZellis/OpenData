/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.towermarsh.opendata.parsing.CsvParserOptions;
import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.DataRow;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Regression tests for typed CSV parsing and former Common functionality.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class TypedCsvParserTest {

    /** Typed CSV parsing service under test. */
    private final CsvParserService parser = new CsvDataParser();

    /** Temporary directory for CSV document fixtures. */
    @TempDir
    Path directory;

    /**
     * Verifies typed mapping, filtering, ordering and list immutability.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void mapsAndFiltersInSourceOrder() throws IOException {
        var file = directory.resolve("records.csv");
        Files.writeString(file, "value\n3\n1\n2\n");
        List<Integer> records = parser.read(file, CsvParserOptions.defaults(),
                (DataRow row) -> Integer.valueOf(row.getString("value")),
                (Integer value) -> value >= 2);
        assertEquals(List.of(3, 2), records);
        assertThrows(UnsupportedOperationException.class, () -> records.add(4));
    }

    /**
     * Verifies that detached rows retain headers and typed conversion.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void convertsTypedFields() throws IOException {
        var file = directory.resolve("fields.csv");
        Files.writeString(file, "first,second,empty\n 1.2300 ,2,\n");
        List<DataRow> rows = parser.read(file, CsvParserOptions.defaults(), value -> value);
        DataRow row = rows.get(0);
        assertEquals(new BigDecimal("1.2300"),
                row.nullable(String::isBlank, BigDecimal::new, "first", "second"));
        assertEquals(Integer.valueOf(2), row.nullable(String::isBlank, Integer::valueOf, "missing", "second"));
        assertNull(row.nullable(String::isBlank, Integer::valueOf, "empty"));
        assertThrows(IllegalArgumentException.class, () -> row.field("missing"));
    }

    /**
     * Verifies charset, delimiter, whitespace and quoted fields.
     */
    @Test
    void respectsDialectAndEncoding() throws IOException {
        var file = directory.resolve("dialect.csv");
        Files.writeString(file, "name;value\n café ;\"  quoted  \"\n\n", StandardCharsets.ISO_8859_1);
        var options = new CsvParserOptions(StandardCharsets.ISO_8859_1, ';', false, true, true);
        List<DataRow> rows = parser.read(file, options, row -> row);
        assertEquals(1, rows.size());
        assertEquals("café", rows.get(0).getString("name"));
        assertEquals("  quoted  ", rows.get(0).getString("value"));
    }

    /**
     * Verifies short rows retain mapped headers without inventing values.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void distinguishesShortRowsFromEmptyFields() throws IOException {
        var file = directory.resolve("short.csv");
        Files.writeString(file, "first,second\n1\n2,\n");
        List<DataRow> rows = parser.read(file, CsvParserOptions.defaults(), row -> row);
        assertTrue(rows.get(0).contains("second"));
        assertThrows(IllegalArgumentException.class, () -> rows.get(0).getString("second"));
        assertEquals("", rows.get(1).getString("second"));
    }

    /**
     * Verifies mapper exceptions retain their original cause.
     */
    @Test
    void wrapsInvalidRecord() throws IOException {
        var file = directory.resolve("invalid.csv");
        Files.writeString(file, "value\nnot-a-number\n");
        var error = assertThrows(IOException.class, () -> parser.<Integer>read(file,
                CsvParserOptions.defaults(), row -> Integer.valueOf(row.getString("value"))));
        assertEquals(NumberFormatException.class, error.getCause().getClass());
    }

    /**
     * Preserves Unicode fields and accepts compatible BOMs without contaminating headers.
     *
     * @throws IOException if the fixture cannot be written or parsed
     */
    @Test
    void acceptsCompatibleCsvSignatures() throws IOException {
        var file = directory.resolve("unicode.csv");
        var value = "Llŷn cafe\u0301 中文 \uD83D\uDE80 £€ a\uFEFFb";
        var text = "\uFEFFname,value\r\nexample,\"" + value + "\"\r\n";
        for (var charset : List.of(StandardCharsets.UTF_8, StandardCharsets.UTF_16LE, StandardCharsets.UTF_16BE)) {
            Files.writeString(file, text, charset);
            var options = new CsvParserOptions(charset, ',', false, true);
            var records = parser.read(file, options, row -> row);
            assertEquals(List.of("name", "value"), records.get(0).headers());
            assertEquals(value, records.get(0).getString("value"));
        }
        var windows = java.nio.charset.Charset.forName("windows-1252");
        Files.writeString(file, "name,value\nexample,€ “café”\n", windows);
        var options = new CsvParserOptions(windows, ',', false, true);
        assertEquals("€ “café”", parser.read(file, options, row -> row.getString("value")).get(0));
    }

    /**
     * Conflicting signatures and malformed bytes fail rather than produce replacement text.
     *
     * @throws IOException if the fixture cannot be written
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidCsvEncoding() throws IOException {
        var file = directory.resolve("invalid-encoding.csv");
        Files.writeString(file, "\uFEFFname\nexample\n", StandardCharsets.UTF_16LE);
        assertThrows(IOException.class, () -> parser.read(file, CsvParserOptions.defaults(), row -> row));
        Files.write(file, java.util.HexFormat.of().parseHex("6e616d650aff0a"));
        assertThrows(IOException.class, () -> parser.read(file, CsvParserOptions.defaults(), row -> row));
    }
}
