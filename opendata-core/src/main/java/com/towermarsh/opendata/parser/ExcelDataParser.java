/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.parsing.DataRow;
import com.towermarsh.opendata.parsing.ExcelParserOptions;
import com.towermarsh.opendata.parsing.ExcelParserService;
import com.towermarsh.opendata.parsing.ExcelSheet;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellReference;

/**
 * Single native Excel parsing engine for tabular and structured XLS/XLSX
 * sources. Workbook text is decoded by POI; no external charset or Unicode
 * normalisation is imposed.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExcelDataParser implements DataParser<Map<String, String>>, ExcelParserService {

    /**
     * Selects a worksheet by name or index.
     *
     * @param workbook source workbook
     * @param sheetName requested name
     * @param sheetIndex fallback index
     * @return selected worksheet
     * @throws ImportException if the sheet cannot be resolved
     */
    private static Sheet selectSheet(Workbook workbook, String sheetName, int sheetIndex) throws ImportException {
        if (!sheetName.isBlank()) {
            var sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new ImportException("Workbook does not contain sheet: " + sheetName);
            }
            return sheet;
        }
        if (sheetIndex >= workbook.getNumberOfSheets()) {
            throw new ImportException("Workbook contains " + workbook.getNumberOfSheets()
                    + " sheet(s); requested index " + sheetIndex);
        }
        return workbook.getSheetAt(sheetIndex);
    }

    /**
     * Reads normalised headers using the existing blank and duplicate naming
     * rules.
     *
     * @param sheet worksheet
     * @param rowIndex header row index
     * @return ordered column names
     * @throws ImportException if the header is empty
     */
    private static List<String> readHeaders(ExcelSheet sheet, int rowIndex) throws ImportException {
        var columnCount = sheet.columnCount(rowIndex);
        if (columnCount == 0) {
            throw new ImportException("Excel header row contains no cells");
        }
        var headers = new ArrayList<String>(columnCount);
        var occurrences = new HashMap<String, Integer>();
        for (var columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            var raw = sheet.text(rowIndex, columnIndex).trim();
            var base = raw.isEmpty() ? "COLUMN_" + (columnIndex + 1) : raw;
            var occurrence = occurrences.merge(base, 1, Integer::sum);
            headers.add(occurrence == 1 ? base : base + "_" + occurrence);
        }
        return List.copyOf(headers);
    }

    /**
     * Reads formatted cell text for a tabular row.
     *
     * @param sheet worksheet
     * @param rowIndex row index
     * @param headers ordered column names
     * @return values keyed by header
     */
    private static Map<String, String> readRow(ExcelSheet sheet, int rowIndex, List<String> headers) {
        var record = new LinkedHashMap<String, String>();
        for (var columnIndex = 0; columnIndex < headers.size(); columnIndex++) {
            record.put(headers.get(columnIndex), sheet.text(rowIndex, columnIndex));
        }
        return record;
    }

    /**
     * Default workbook and formula handling options for the framework parser.
     */
    private final ExcelParserOptions options;

    /**
     * Creates a parser with the default options.
     */
    public ExcelDataParser() {
        this(ExcelParserOptions.defaults());
    }

    /**
     * Creates a parser with the supplied tabular options.
     *
     * @param options parser options
     */
    public ExcelDataParser(ExcelParserOptions options) {
        this.options = Objects.requireNonNull(options, "options");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Map<String, String>> parse(Path file) throws ImportException {
        return read(file, options, row -> {
            Map<String, String> values = new LinkedHashMap<>();
            for (var header : row.headers()) {
                values.put(header, row.getString(header));
            }
            return values;
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> List<T> read(Path file, ExcelParserOptions dialect,
            Function<? super DataRow, ? extends T> mapper,
            Predicate<? super T> filter) throws ImportException {
        Objects.requireNonNull(dialect, "dialect");
        Objects.requireNonNull(mapper, "mapper");
        Objects.requireNonNull(filter, "filter");
        return readSheet(file, dialect.sheetName(), dialect.sheetIndex(),
                dialect.evaluateFormulas(), sheet -> {
            if (!sheet.hasRow(dialect.headerRowIndex())) {
                throw new ImportException("Header row " + dialect.headerRowIndex()
                        + " does not exist in sheet " + sheet.name());
            }
            var headers = readHeaders(sheet, dialect.headerRowIndex());
            var records = new ArrayList<T>();
            for (var rowIndex = dialect.firstDataRowIndex(); rowIndex <= sheet.lastRowIndex(); rowIndex++) {
                var values = readRow(sheet, rowIndex, headers);
                if (dialect.skipCompletelyBlankRows() && values.values().stream().allMatch(String::isBlank)) {
                    continue;
                }
                try {
                    T mapped = mapper.apply(new DataRow(rowIndex + 1L, headers, values));
                    if (filter.test(mapped)) {
                        records.add(mapped);
                    }
                } catch (RuntimeException exception) {
                    throw new ImportException("Unable to map Excel file " + file + ", sheet "
                            + sheet.name() + ", row " + (rowIndex + 1), exception);
                }
            }
            return Collections.unmodifiableList(records);
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> T readSheet(Path file, String sheetName, int sheetIndex,
            boolean evaluateFormulas, SheetReader<T> reader) throws ImportException {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sheetName, "sheetName");
        Objects.requireNonNull(reader, "reader");
        if (sheetIndex < 0) {
            throw new IllegalArgumentException("Excel sheet index must not be negative");
        }
        try (var input = Files.newInputStream(file); var workbook = WorkbookFactory.create(input)) {
            var sheet = selectSheet(workbook, sheetName, sheetIndex);
            var formatter = new DataFormatter(Locale.UK);
            // Retain POI 6 behaviour explicitly when no formula evaluator is supplied.
            formatter.setUseCachedValuesForFormulaCells(true);
            var evaluator = evaluateFormulas ? workbook.getCreationHelper().createFormulaEvaluator() : null;
            return reader.read(new PoiSheet(sheet, formatter, evaluator));
        } catch (ImportException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new ImportException("Unable to parse Excel file: " + file, exception);
        }
    }

    /**
     * Internal POI adapter scoped to the open workbook.
     */
    private static final class PoiSheet implements ExcelSheet {

        /**
         * POI worksheet owned by the open workbook.
         */
        private final Sheet sheet;
        /**
         * Formatter used to render cell values as displayed text.
         */
        private final DataFormatter formatter;
        /**
         * Optional formula evaluator; absent when formula evaluation is
         * disabled.
         */
        private final FormulaEvaluator evaluator;

        /**
         * Creates a worksheet adapter scoped to the open workbook.
         *
         * @param sheet underlying worksheet
         * @param formatter formatter for displayed values
         * @param evaluator formula evaluator, or null when disabled
         */
        private PoiSheet(Sheet sheet, DataFormatter formatter, FormulaEvaluator evaluator) {
            this.sheet = sheet;
            this.formatter = formatter;
            this.evaluator = evaluator;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String name() {
            return sheet.getSheetName();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int lastRowIndex() {
            return sheet.getLastRowNum();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public boolean hasRow(int rowIndex) {
            return sheet.getRow(rowIndex) != null;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public int columnCount(int rowIndex) {
            var row = sheet.getRow(rowIndex);
            return row == null ? 0 : Math.max(0, row.getLastCellNum());
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String text(int rowIndex, int columnIndex) {
            var row = sheet.getRow(rowIndex);
            var cell = row == null ? null : row.getCell(columnIndex);
            if (cell == null) {
                return "";
            }
            return evaluator == null ? formatter.formatCellValue(cell) : formatter.formatCellValue(cell, evaluator);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public Optional<BigDecimal> numericValue(int rowIndex, int columnIndex) {
            var row = sheet.getRow(rowIndex);
            var cell = row == null ? null : row.getCell(columnIndex);
            if (cell == null) {
                return Optional.empty();
            }
            double number;
            if (cell.getCellType() == CellType.FORMULA && evaluator != null) {
                var result = evaluator.evaluate(cell);
                if (result == null || result.getCellType() != CellType.NUMERIC) {
                    return Optional.empty();
                }
                number = result.getNumberValue();
            } else {
                var type = cell.getCellType() == CellType.FORMULA
                        ? cell.getCachedFormulaResultType() : cell.getCellType();
                if (type != CellType.NUMERIC) {
                    return Optional.empty();
                }
                number = cell.getNumericCellValue();
            }
            return Double.isFinite(number) ? Optional.of(BigDecimal.valueOf(number)) : Optional.empty();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public String cellAddress(int rowIndex, int columnIndex) {
            return new CellReference(rowIndex, columnIndex).formatAsString();
        }
    }
}
