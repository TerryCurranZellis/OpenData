/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Framework service for mapping CSV records into caller-selected Java types.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public interface CsvParserService {

    /**
     * Reads a header-based CSV file, maps records and filters mapped values.
     *
     * @param <T> output record type
     * @param file source file
     * @param options source dialect
     * @param mapper source row mapping
     * @param filter predicate evaluated after mapping
     * @return unmodifiable records in source order
     * @throws IOException on I/O, parsing or mapping failure
     */
    <T> List<T> read(Path file, CsvParserOptions options,
            Function<? super DataRow, ? extends T> mapper,
            Predicate<? super T> filter) throws IOException;

    /**
     * Reads and maps every record.
     *
     * @param <T> output record type
     * @param file source file
     * @param options source dialect
     * @param mapper source row mapping
     * @return unmodifiable records in source order
     * @throws IOException on I/O, parsing or mapping failure
     */
    default <T> List<T> read(Path file, CsvParserOptions options,
            Function<? super DataRow, ? extends T> mapper) throws IOException {
        return read(file, options, mapper, record -> true);
    }

    /**
     * Supplies an explicit unavailable service for contexts that do not parse
     * files.
     *
     * @return service that fails if invoked without a framework implementation
     */
    @SuppressWarnings("Convert2Lambda")
    static CsvParserService unavailable() {
        return new CsvParserService() {
            /**
             * {@inheritDoc}
             */
            @Override
            public <T> List<T> read(Path file, CsvParserOptions options,
                    Function<? super DataRow, ? extends T> mapper,
                    Predicate<? super T> filter) throws IOException {
                throw new IOException("CSV parser service is not configured");
            }
        };
    }
}
