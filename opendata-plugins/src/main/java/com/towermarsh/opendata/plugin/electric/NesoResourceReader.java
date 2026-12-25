/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.CsvParserOptions;
import com.towermarsh.opendata.parsing.DataRow;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Applies the shared NESO CSV dialect and inclusive date range to typed
 * observations.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.6.0
 */
public final class NesoResourceReader {

    /** Shared UTF-8 comma-separated CSV parsing options for NESO resources. */
    private static final CsvParserOptions FORMAT
            = new CsvParserOptions(StandardCharsets.UTF_8, ',', false, true, true);

    /**
     * Creates a neso resource reader instance.
     */
    private NesoResourceReader() {
        // Utility class.
    }

    /**
     * Reads each downloaded resource in order.
     *
     * @param <T> observation type
     * @param parser framework CSV service
     * @param extraction downloaded resources
     * @param settings inclusive date window
     * @param mapper source-specific row mapper
     * @param dateOf observation date extractor
     * @return unmodifiable matching observations
     * @throws IOException if a resource cannot be parsed
     */
    public static <T> List<T> read(CsvParserService parser, NesoExtraction extraction, NesoSettings settings,
            Function<DataRow, T> mapper, Function<? super T, LocalDate> dateOf)
            throws IOException {
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(extraction, "extraction");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(dateOf, "dateOf");
        var records = new ArrayList<T>();
        for (var resource : extraction.resources()) {
            records.addAll(parser.read(resource.file(), FORMAT, mapper, record -> {
                var date = dateOf.apply(record);
                return !date.isBefore(settings.startDate()) && !date.isAfter(settings.endDate());
            }));
        }
        return List.copyOf(records);
    }
}
