/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.parsing.DataRow;
import com.towermarsh.opendata.parsing.ExcelParserOptions;
import com.towermarsh.opendata.parsing.ExcelParserService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests typed Excel parsing and structured worksheet access.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
class TypedExcelParserTest {

    /** Typed Excel parsing service under test. */
    private final ExcelParserService parser = new ExcelDataParser();

    /** Temporary directory for generated Excel documents. */
    @TempDir
    Path directory;

    /**
     * Tests both workbook formats using the same typed mapping.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void readsBothFormats() throws Exception {
        for (var extension : List.of("xls", "xlsx")) {
            var file = directory.resolve("values." + extension);
            createWorkbook(file, extension);
            List<Integer> values = parser.read(file, ExcelParserOptions.defaults(),
                    (DataRow row) -> Integer.valueOf(row.getString("Value")),
                    (Integer value) -> value >= 2);
            assertEquals(List.of(3, 2), values);
            assertThrows(UnsupportedOperationException.class, () -> values.add(4));
            Files.delete(file);
        }
    }

    /**
     * Tests worksheet coordinates, formula policy and missing cells.
     */
    @Test
    void readsStructuredSheet() throws Exception {
        var file = directory.resolve("structured.xlsx");
        createWorkbook(file, "xlsx");
        List<String> values = parser.readSheet(file, "Data", 0, true, sheet
                -> List.of(sheet.name(), sheet.text(1, 0), sheet.cellAddress(1, 0), sheet.text(2, 1)));
        assertEquals(List.of("Data", "3", "A2", ""), values);
        String cachedValue = parser.readSheet(file, "", 0, false, sheet -> sheet.text(1, 0));
        assertEquals("7", cachedValue);
        Files.delete(file);
    }

    /**
     * Tests row provenance and the existing blank-row option.
     */
    @Test
    void preservesWorksheetRowNumbers() throws Exception {
        var file = directory.resolve("rows.xlsx");
        createWorkbook(file, "xlsx");
        List<DataRow> rows = parser.read(file, ExcelParserOptions.defaults(), row -> row);
        assertEquals(List.of(2L, 4L), rows.stream().map(DataRow::rowNumber).toList());
        var options = new ExcelParserOptions("", 0, 0, 1, true, false);
        List<DataRow> includingBlank = parser.read(file, options, row -> row);
        assertEquals(3, includingBlank.size());
        assertEquals("", includingBlank.get(1).getString("Value"));
    }

    /**
     * Tests missing sheet and mapper failure diagnostics.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void reportsInvalidSource() throws Exception {
        var file = directory.resolve("invalid.xlsx");
        createWorkbook(file, "xlsx");
        assertThrows(ImportException.class,
                () -> parser.readSheet(file, "Missing", 0, true, sheet -> sheet.name()));
        var error = assertThrows(ImportException.class, () -> parser.<Integer>read(file,
                ExcelParserOptions.defaults(), row -> Integer.valueOf("invalid")));
        assertEquals(NumberFormatException.class, error.getCause().getClass());
    }

    /**
     * Creates a workbook containing a formula and typed test data.
     *
     * @param file destination workbook file
     * @param extension workbook format selector
     * @throws Exception if workbook creation or writing fails
     */
    private static void createWorkbook(Path file, String extension) throws Exception {
        try (Workbook workbook = "xls".equals(extension) ? new HSSFWorkbook() : new XSSFWorkbook()) {
            var sheet = workbook.createSheet("Data");
            sheet.createRow(0).createCell(0).setCellValue("Value");
            var formulaCell = sheet.createRow(1).createCell(0);
            formulaCell.setCellFormula("1+2");
            // Deliberately stale cached result to distinguish evaluation from cached reads.
            formulaCell.setCellValue(7.0);
            sheet.createRow(3).createCell(0).setCellValue(2);
            try (var output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }
    }
}
