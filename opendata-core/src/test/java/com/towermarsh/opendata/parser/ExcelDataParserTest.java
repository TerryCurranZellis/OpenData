/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.parsing.ExcelParserOptions;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * @author Terry Curran
 * @version 4.6.0
 */
class ExcelDataParserTest {

    /** Temporary directory for generated workbook fixtures. */
    @TempDir
    Path tempDirectory;

    /**
     * Verifies that the implementation parses named sheet and evaluates
     * formula.
     *
     * @throws Exception if parses named sheet and evaluates formula fails
     */
    @Test
    void parsesNamedSheetAndEvaluatesFormula() throws Exception {
        Path file = tempDirectory.resolve("sample.xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Data");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Name");
            header.createCell(1).setCellValue("Amount");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue("Alpha");
            data.createCell(1).setCellFormula("10+5");
            try (OutputStream output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }

        ExcelParserOptions options = new ExcelParserOptions(
                "Data", 0, 0, 1, true, true);
        List<Map<String, String>> records = new ExcelDataParser(options).parse(file);

        assertEquals(1, records.size());
        assertEquals("Alpha", records.get(0).get("Name"));
        assertEquals("15", records.get(0).get("Amount"));
    }

    /**
     * Verifies that the implementation makes blank and duplicate headers
     * usable.
     *
     * @throws Exception if makes blank and duplicate headers usable fails
     */
    @Test
    void makesBlankAndDuplicateHeadersUsable() throws Exception {
        Path file = tempDirectory.resolve("headers.xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet();
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Name");
            header.createCell(1).setCellValue("");
            header.createCell(2).setCellValue("Name");
            Row data = sheet.createRow(1);
            data.createCell(0).setCellValue("A");
            data.createCell(1).setCellValue("B");
            data.createCell(2).setCellValue("C");
            try (OutputStream output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }

        Map<String, String> record = new ExcelDataParser().parse(file).get(0);
        assertEquals(List.of("Name", "COLUMN_2", "Name_2"),
                List.copyOf(record.keySet()));
    }

    /**
     * Checks unformatted numeric access separately from display text, using
     * both the evaluated and cached formula policies.
     *
     * @throws Exception if the workbook cannot be created or read
     */
    @Test
    void distinguishesNumericValuesFromFormattedText() throws Exception {
        var file = tempDirectory.resolve("precision.xlsx");
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("Data");
            var row = sheet.createRow(0);
            var style = workbook.createCellStyle();
            style.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
            var numeric = row.createCell(0);
            numeric.setCellValue(1234.567891);
            numeric.setCellStyle(style);
            var formula = row.createCell(1);
            formula.setCellFormula("1234.567891");
            formula.setCellStyle(style);
            row.createCell(2).setCellValue("1234.567891");
            row.createCell(3).setCellValue(true);
            row.createCell(4).setCellValue(0);
            row.createCell(5).setCellFormula("1/0");
            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            try (var output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }

        var parser = new ExcelDataParser();
        for (var evaluate : List.of(true, false)) {
            var amount = parser.readSheet(file, "Data", 0, evaluate, sheet -> {
                assertEquals("1234.57", sheet.text(0, 0));
                assertEquals("1234.57", sheet.text(0, 1));
                assertEquals(new BigDecimal("1234.567891"), sheet.numericValue(0, 0).orElseThrow());
                assertTrue(sheet.numericValue(0, 2).isEmpty());
                assertTrue(sheet.numericValue(0, 3).isEmpty());
                assertEquals(0, BigDecimal.ZERO.compareTo(sheet.numericValue(0, 4).orElseThrow()));
                assertTrue(sheet.numericValue(0, 5).isEmpty());
                assertTrue(sheet.numericValue(0, 6).isEmpty());
                assertTrue(sheet.numericValue(1, 0).isEmpty());
                return sheet.numericValue(0, 1).orElseThrow();
            });
            assertEquals(new BigDecimal("1234.567891"), amount);
        }
    }

    /**
     * Confirms native XLS and XLSX text and string formula handling without transcoding.
     *
     * @throws Exception if workbook creation or reading fails
     */
    @Test
    void preservesUnicodeWorkbookText() throws Exception {
        var value = "Llŷn cafe\u0301 中文 \uD83D\uDE80 £€";
        for (var extension : List.of("xls", "xlsx")) {
            var file = tempDirectory.resolve("unicode." + extension);
            try (org.apache.poi.ss.usermodel.Workbook workbook = extension.equals("xls")
                    ? new org.apache.poi.hssf.usermodel.HSSFWorkbook() : new XSSFWorkbook()) {
                var row = workbook.createSheet("Café 中文").createRow(0);
                row.createCell(0).setCellValue(value);
                row.createCell(1).setCellFormula("\"" + value + "\"");
                workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
                try (var output = Files.newOutputStream(file)) {
                    workbook.write(output);
                }
            }
            for (var evaluate : List.of(true, false)) {
                var parsed = new ExcelDataParser().readSheet(file, "Café 中文", 0, evaluate, sheet -> {
                    assertEquals(value, sheet.text(0, 1));
                    return sheet.text(0, 0);
                });
                assertEquals(value, parsed);
            }
        }
    }
}
