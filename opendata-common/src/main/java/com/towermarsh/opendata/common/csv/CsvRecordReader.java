/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.csv;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import static java.nio.file.Files.newBufferedReader;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

/**
 * Reads CSV files with header-aware mapping and optional record filtering.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.4.0
 */
public final class CsvRecordReader {

    /**
     * Creates a csv record reader instance.
     */
    private CsvRecordReader() {
        // Utility class.
    }

    /**
     * Reads UTF-8 records in source order and closes the parser before
     * returning.
     *
     * @param <T> mapped record type
     * @param file input CSV file
     * @param format CSV dialect and header policy
     * @param mapper provider-specific record mapping
     * @param filter predicate applied to mapped records
     * @return unmodifiable list of matching records
     * @throws IOException if reading or parsing fails
     */
    public static <T> List<T> read(Path file, CSVFormat format,
            Function<? super CSVRecord, ? extends T> mapper,
            Predicate<? super T> filter) throws IOException {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(filter, "filter");
        try (var reader
                = newBufferedReader(file, StandardCharsets.UTF_8); var csv
                = format.parse(reader)) {
            return csv.stream().<T>map(mapper).filter(filter).toList();
        } catch (RuntimeException exception) {
            throw new IOException("Unable to parse CSV file " + file + ": "
                    + exception.getMessage(), exception);
        }
    }
}
