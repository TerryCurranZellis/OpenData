/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies typed CSV mapping, filtering, ordering and error handling.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.4.0
 */
class CsvRecordReaderTest {

    @TempDir
    Path directory;

    /**
     * Verifies header-based mapping and filtering retain source order.
     *
     * @throws IOException if the test fixture cannot be read
     */
    @Test
    void mapsAndFiltersInSourceOrder() throws IOException {
        var file = directory.resolve("records.csv");
        Files.writeString(file, "value\n3\n1\n2\n");
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        var records = CsvRecordReader.read(file, format,
                row -> Integer.valueOf(row.get("value")), value -> value >= 2);
        assertEquals(List.of(3, 2), records);
        assertThrows(UnsupportedOperationException.class, () -> records.add(4));
    }

    /**
     * Verifies mapper failures retain their cause and are reported as I/O failures.
     *
     * @throws IOException if fixture creation fails
     */
    @Test
    void wrapsInvalidRecord() throws IOException {
        var file = directory.resolve("invalid.csv");
        Files.writeString(file, "value\nnot-a-number\n");
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        var error = assertThrows(IOException.class, () -> CsvRecordReader.read(file, format,
                row -> Integer.valueOf(row.get("value")), value -> true));
        assertEquals(NumberFormatException.class, error.getCause().getClass());
    }
}
