/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import com.towermarsh.opendata.exception.ImportException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Typed tabular parsing and scoped access to structured Excel worksheets.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public interface ExcelParserService {

    /**
     * Maps header-based rows into caller-selected record types.
     *
     * @param <T> record type
     * @param file source workbook
     * @param options tabular parsing options
     * @param mapper row mapping
     * @param filter predicate applied after mapping
     * @return unmodifiable list in worksheet order
     * @throws ImportException if reading or mapping fails
     */
    <T> List<T> read(Path file, ExcelParserOptions options,
            Function<? super DataRow, ? extends T> mapper,
            Predicate<? super T> filter) throws ImportException;

    /**
     * Maps all selected rows without additional filtering.
     *
     * @param <T> record type
     * @param file source workbook
     * @param options tabular parsing options
     * @param mapper row mapping
     * @return unmodifiable list in worksheet order
     * @throws ImportException if reading or mapping fails
     */
    default <T> List<T> read(Path file, ExcelParserOptions options,
            Function<? super DataRow, ? extends T> mapper) throws ImportException {
        return read(file, options, mapper, record -> true);
    }

    /**
     * Opens a sheet for structured extraction and closes the workbook before
     * returning. The reader must return detached data, not the worksheet view.
     *
     * @param <T> result type
     * @param file source workbook
     * @param sheetName name, or blank to select by index
     * @param sheetIndex fallback zero-based index
     * @param evaluateFormulas whether to recalculate formulas; false uses
     * cached results when available
     * @param reader scoped worksheet callback
     * @return detached callback result
     * @throws ImportException if the workbook or callback fails
     */
    <T> T readSheet(Path file, String sheetName, int sheetIndex,
            boolean evaluateFormulas, SheetReader<T> reader) throws ImportException;

    /**
     * Supplies an explicit unavailable service for contexts not using Excel.
     *
     * @return service that rejects Excel operations
     */
    static ExcelParserService unavailable() {
        return new ExcelParserService() {
            /**
             * {@inheritDoc}
             */
            @Override
            public <T> List<T> read(Path file, ExcelParserOptions options,
                    Function<? super DataRow, ? extends T> mapper,
                    Predicate<? super T> filter) throws ImportException {
                throw new ImportException("Excel parser service is not configured");
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public <T> T readSheet(Path file, String sheetName, int sheetIndex,
                    boolean evaluateFormulas, SheetReader<T> reader) throws ImportException {
                throw new ImportException("Excel parser service is not configured");
            }
        };
    }

    /**
     * Reads a worksheet within the workbook lifetime.
     *
     * @param <T> detached result type
     */
    @FunctionalInterface
    interface SheetReader<T> {

        /**
         * Extracts structured data.
         *
         * @param sheet scoped read-only worksheet view
         * @return detached result
         * @throws ImportException if source data is invalid
         */
        T read(ExcelSheet sheet) throws ImportException;
    }
}
