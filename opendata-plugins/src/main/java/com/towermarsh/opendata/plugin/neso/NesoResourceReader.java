/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.neso;

import com.towermarsh.opendata.common.csv.CsvRecordReader;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

/**
 * Applies the shared NESO CSV dialect and inclusive date range to typed observations.
 *
 * @author Terry Curran
 * @since 4.4.0
 * @version 4.4.0
 */
public final class NesoResourceReader {

    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader().setSkipHeaderRecord(true).setIgnoreSurroundingSpaces(true)
            .setIgnoreEmptyLines(true).get();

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
     * @param extraction downloaded resources
     * @param settings inclusive date window
     * @param mapper source-specific row mapper
     * @param dateOf observation date extractor
     * @return unmodifiable matching observations
     * @throws IOException if a resource cannot be parsed
     */
    public static <T> List<T> read(final NesoExtraction extraction, final NesoSettings settings,
            final Function<CSVRecord, T> mapper, final Function<? super T, LocalDate> dateOf)
            throws IOException {
        Objects.requireNonNull(extraction, "extraction");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(dateOf, "dateOf");
        List<T> records = new ArrayList<>();
        for (var resource : extraction.resources()) {
            records.addAll(CsvRecordReader.read(resource.file(), FORMAT, mapper, record -> {
                var date = dateOf.apply(record);
                return !date.isBefore(settings.startDate()) && !date.isAfter(settings.endDate());
            }));
        }
        return List.copyOf(records);
    }
}
