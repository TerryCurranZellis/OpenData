/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.foundation.TextEncoding;
import com.towermarsh.opendata.parsing.CsvParserOptions;
import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.DataRow;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import org.apache.commons.csv.CSVFormat;

/**
 * Single CSV parsing implementation for framework and plugin consumers. Apache
 * Commons CSV handles quoting, delimiters and multiline records. Source charset
 * is explicit; compatible initial BOMs are accepted and malformed bytes
 * rejected.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class CsvDataParser implements DataParser<Map<String, String>>, CsvParserService {

    /**
     * Default source dialect and decoding options for the framework parser.
     */
    private final CsvParserOptions options;

    /**
     * Creates a parser with default framework options.
     */
    public CsvDataParser() {
        this(CsvParserOptions.defaults());
    }

    /**
     * Creates a framework parser with the specified options.
     *
     * @param options source dialect
     */
    public CsvDataParser(CsvParserOptions options) {
        this.options = Objects.requireNonNull(options, "options");
    }

    /**
     * Retains the existing map-based framework contract.
     *
     * @param file source file
     * @return records in source order, with mutable ordered maps
     * @throws ImportException when parsing fails
     */
    @Override
    public List<Map<String, String>> parse(Path file) throws ImportException {
        try {
            return read(file, options, row -> {
                Map<String, String> record = new LinkedHashMap<>();
                for (var header : row.headers()) {
                    record.put(header, row.getString(header));
                }
                return record;
            });
        } catch (IOException exception) {
            throw new ImportException("Unable to parse CSV file: " + file, exception);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> List<T> read(Path file, CsvParserOptions dialect,
            Function<? super DataRow, ? extends T> mapper,
            Predicate<? super T> filter) throws IOException {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(dialect, "dialect");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(filter, "filter");
        var format = CSVFormat.DEFAULT.builder()
                .setDelimiter(dialect.delimiter())
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(dialect.trim())
                .setIgnoreSurroundingSpaces(dialect.ignoreSurroundingSpaces())
                .setIgnoreEmptyLines(dialect.ignoreEmptyLines())
                .get();

        long rowNumber = 0;
        try (var input
                = Files.newInputStream(file); var reader
                = TextEncoding.documentReader(input, dialect.charset()); var parser
                = format.parse(reader)) {
            var headers = List.copyOf(parser.getHeaderNames());
            var records = new ArrayList<T>();
            for (var csvRecord : parser) {
                rowNumber = csvRecord.getRecordNumber();
                var values = new LinkedHashMap<String, String>();
                for (var header : headers) {
                    if (csvRecord.isSet(header)) {
                        values.put(header, csvRecord.get(header));
                    }
                }
                var row = new DataRow(rowNumber, headers, values);
                T mapped = mapper.apply(row);
                if (filter.test(mapped)) {
                    records.add(mapped);
                }
            }
            return Collections.unmodifiableList(records);
        } catch (RuntimeException exception) {
            throw new IOException("Unable to parse CSV file " + file + " near record " + rowNumber
                    + ": " + exception.getMessage(), exception);
        }
    }
}
