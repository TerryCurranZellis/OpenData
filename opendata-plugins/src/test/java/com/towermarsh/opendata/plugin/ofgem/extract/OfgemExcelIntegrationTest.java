/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import com.towermarsh.opendata.parser.ExcelDataParser;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Consumer;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies Ofgem workbook extraction using the real Core Excel parser.
 * @author Terry Curran
 * @version 4.6.0
 */
class OfgemExcelIntegrationTest {

    /** Temporary directory for generated Annex 9 workbook fixtures. */
    @TempDir
    Path tempDirectory;

    /**
     * Verifies that the implementation extracts period and all mapped dimensions.
     *
     * @throws Exception if extracts period and all mapped dimensions fails
     */
    @Test
    void extractsPeriodAndAllMappedDimensions() throws Exception {
        Path workbookFile = tempDirectory.resolve("annex-9.xlsx");
        createWorkbook(workbookFile);

        OfgemPriceCapWorkbookData result =
                new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), workbookFile);

        assertEquals(LocalDate.of(2026, 7, 1), result.period().effectiveFrom());
        assertEquals(LocalDate.of(2026, 9, 30), result.period().effectiveTo());
        assertEquals(48, result.levels().size());
        var paymentCodes = java.util.List.of("OTHER", "STANDARD_CREDIT", "PPM");
        var tariffCodes = java.util.List.of("ELECTRICITY_SINGLE_RATE", "ELECTRICITY_MULTI_REGISTER",
                "GAS", "DUAL_FUEL");
        var basisCodes = java.util.List.of("NIL", "BENCHMARK");
        for (var section = 0; section < 3; section++) {
            for (var row = 0; row < 2; row++) {
                for (var column = 0; column < 8; column++) {
                    var level = result.levels().get(section * 16 + row * 8 + column);
                    assertEquals(paymentCodes.get(section), level.paymentMethodCode());
                    assertEquals(tariffCodes.get(column / 2), level.tariffTypeCode());
                    assertEquals(basisCodes.get(column % 2), level.consumptionBasisCode());
                    assertEquals(row == 0 ? "NORTH_WEST" : "GB_AVERAGE", level.regionCode());
                    assertEquals(row == 1, level.vatIncluded());
                    assertEquals(0, BigDecimal.valueOf(100L * (section + 1) + row * 50L + column + 2)
                            .compareTo(level.amountGbp()));
                    assertEquals(OfgemPriceCapWorkbookExtractor.OUTPUT_SHEET, level.sourceSheet());
                    assertEquals(String.valueOf((char) ('C' + column)) + (13 + section * 8 + row),
                            level.sourceCell());
                }
            }
        }
        assertTrue(result.levels().stream().anyMatch(level ->
                level.paymentMethodCode().equals("PPM")
                && level.regionCode().equals("GB_AVERAGE")
                && level.tariffTypeCode().equals("GAS")
                && level.consumptionBasisCode().equals("BENCHMARK")
                && level.vatIncluded()));
    }

    /**
     * Create workbook.
     *
     * @param target target
     * @throws Exception if create workbook fails
     */
    private static void createWorkbook( Path target) throws Exception {
        createWorkbook(target, sheet -> { });
    }

    /**
     * Creates a fixture with optional changes to its numeric output cells.
     * @param target workbook path
     * @param customise fixture changes
     * @throws Exception if fixture creation fails
     */
    private static void createWorkbook(Path target, Consumer<Sheet> customise) throws Exception {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(OfgemPriceCapWorkbookExtractor.OUTPUT_SHEET);
            Row period = sheet.createRow(5);
            period.createCell(1).setCellValue("28AD Charge Restriction Period:");
            period.createCell(2).setCellValue("July 2026 - September 2026");

            int rowIndex = 8;
            rowIndex = addSection(sheet, rowIndex, "Other Payment Method", 100.0);
            rowIndex = addSection(sheet, rowIndex, "Standard Credit", 200.0);
            addSection(sheet, rowIndex, "PPM", 300.0);
            customise.accept(sheet);

            try (OutputStream output = Files.newOutputStream(target)) {
                workbook.write(output);
            }
        }
    }

    /**
     * Add section.
     *
     * @param sheet sheet
     * @param startRow start row
     * @param title title
     * @param baseValue base value
     * @return result of add section
     */
    private static int addSection(
            Sheet sheet,
            int startRow,
            String title,
            double baseValue) {
        sheet.createRow(startRow).createCell(1).setCellValue(title);
        sheet.createRow(startRow + 1);
        Row header = sheet.createRow(startRow + 2);
        header.createCell(1).setCellValue("Charge Restriction Region");
        sheet.createRow(startRow + 3);

        Row region = sheet.createRow(startRow + 4);
        region.createCell(1).setCellValue("North West");
        fillValues(region, baseValue);

        Row vatAverage = sheet.createRow(startRow + 5);
        vatAverage.createCell(1).setCellValue("GB average, inc VAT (at 5%)");
        fillValues(vatAverage, baseValue + 50.0);

        sheet.createRow(startRow + 6);
        return startRow + 8;
    }

    /**
     * Fill values.
     *
     * @param row row
     * @param baseValue base value
     */
    private static void fillValues( Row row, double baseValue) {
        for (int column = 2; column <= 9; column++) {
            row.createCell(column).setCellFormula(baseValue + "+" + column);
        }
    }

    /**
     * Preserves the published display rather than silently substituting the
     * unformatted formula result, and retains explicit zero and missing semantics.
     *
     * @throws Exception if fixture creation or extraction fails
     */
    @Test
    void preservesPublishedDisplayAmounts() throws Exception {
        var file = tempDirectory.resolve("formatted-annex-9.xlsx");
        createWorkbook(file, sheet -> {
            var workbook = sheet.getWorkbook();
            var row = sheet.getRow(12);
            var currency = workbook.createCellStyle();
            currency.setDataFormat(workbook.createDataFormat().getFormat("£#,##0.00"));
            row.getCell(2).setCellFormula("1234.567891");
            row.getCell(2).setCellStyle(currency);
            row.getCell(3).setCellFormula("0");
            row.getCell(4).setBlank();
            row.getCell(4).setCellValue("-");
            var sixPlaces = workbook.createCellStyle();
            sixPlaces.setDataFormat(workbook.createDataFormat().getFormat("0.000000"));
            row.getCell(5).setCellFormula("12.123456");
            row.getCell(5).setCellStyle(sixPlaces);
        });

        var data = new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file);
        assertEquals(47, data.levels().size());
        assertEquals(new BigDecimal("1234.570000"), data.levels().get(0).amountGbp());
        assertEquals("C13", data.levels().get(0).sourceCell());
        assertEquals(new BigDecimal("0.000000"), data.levels().get(1).amountGbp());
        assertEquals("D13", data.levels().get(1).sourceCell());
        assertEquals("F13", data.levels().get(2).sourceCell());
        assertEquals(new BigDecimal("12.123456"), data.levels().get(2).amountGbp());
    }

    /**
     * Rejects invalid display values with worksheet and cell diagnostics.
     *
     * @throws Exception if fixture creation fails
     */
    @Test
    void rejectsInvalidDisplayedAmounts() throws Exception {
        for (var value : java.util.List.of("£12,34.56", "0.1234567", "-0.01", "10000000000000", "#DIV/0!")) {
            var file = tempDirectory.resolve("invalid-annex-9.xlsx");
            createWorkbook(file, sheet -> {
                var cell = sheet.getRow(12).getCell(2);
                cell.setBlank();
                cell.setCellValue(value);
            });
            var failure = assertThrows(ImportException.class,
                    () -> new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file));
            assertTrue(failure.getMessage().contains("1a Levelised DTC!C13"));
        }
    }

    /**
     * Verifies integral source-column references without truncation or display rounding.
     *
     * @throws Exception if fixture creation or extraction fails
     */
    @Test
    void extractsExactSourceColumnReference() throws Exception {
        var file = tempDirectory.resolve("column-reference.xlsx");
        createWorkbook(file, sheet -> {
            var row = sheet.createRow(6);
            row.createCell(1).setCellValue("Column reference, current charging period:");
            row.createCell(2).setCellFormula("4");
        });
        var result = new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file);
        assertEquals(Integer.valueOf(4), result.period().sourceColumnReference());
    }

    /**
     * Rejects malformed or fractional column references, including rounded displays.
     *
     * @throws Exception if fixture creation fails
     */
    @Test
    void rejectsInvalidSourceColumnReferences() throws Exception {
        for (var value : java.util.List.of("12,34", "0", "-1", "2147483648", "4.5")) {
            var file = tempDirectory.resolve("invalid-column-reference.xlsx");
            createWorkbook(file, sheet -> {
                var row = sheet.createRow(6);
                row.createCell(1).setCellValue("Column reference, current charging period:");
                row.createCell(2).setCellValue(value);
            });
            var failure = assertThrows(ImportException.class,
                    () -> new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file));
            assertTrue(failure.getMessage().contains("1a Levelised DTC!C7"));
        }
        var file = tempDirectory.resolve("rounded-column-reference.xlsx");
        createWorkbook(file, sheet -> {
            var row = sheet.createRow(6);
            row.createCell(1).setCellValue("Column reference, current charging period:");
            var cell = row.createCell(2);
            cell.setCellFormula("4.5");
            var style = sheet.getWorkbook().createCellStyle();
            style.setDataFormat(sheet.getWorkbook().createDataFormat().getFormat("0"));
            cell.setCellStyle(style);
        });
        var failure = assertThrows(ImportException.class,
                () -> new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file));
        assertTrue(failure.getMessage().contains("Numeric and displayed column references differ"));
    }

    /**
     * Checks explicitly labelled GBP and dataset-default amounts retain exact values.
     *
     * @throws Exception if the workbook cannot be created or extracted
     */
    @Test
    void acceptsExplicitAndDefaultedGbpAmounts() throws Exception {
        var file = tempDirectory.resolve("gbp-annex-9.xlsx");
        createWorkbook(file, sheet -> {
            var row = sheet.getRow(12);
            var tokens = java.util.List.of("GBP 1,234.567891", "£1,234.567891", "1234.567891");
            for (var index = 0; index < tokens.size(); index++) {
                var cell = row.getCell(index + 2);
                cell.setBlank();
                cell.setCellValue(tokens.get(index));
            }
        });
        var data = new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file);
        for (var index = 0; index < 3; index++) {
            assertEquals(new BigDecimal("1234.567891"), data.levels().get(index).amountGbp());
        }
    }

    /**
     * Rejects foreign currency, ambiguous symbols and contradictory cell text.
     *
     * @throws Exception if the fixture cannot be created
     */
    @Test
    void rejectsConflictingCurrenciesWithCellContext() throws Exception {
        for (var token : java.util.List.of("USD 12.34", "EUR 12.34", "US$12.34", "€12.34",
                "$12.34", "ZZZ 12.34", "£12.34 USD", "GBP €12.34")) {
            var file = tempDirectory.resolve("foreign-currency-annex-9.xlsx");
            createWorkbook(file, sheet -> {
                var cell = sheet.getRow(12).getCell(2);
                cell.setBlank();
                cell.setCellValue(token);
            });
            var failure = assertThrows(ImportException.class,
                    () -> new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file));
            assertTrue(failure.getMessage().contains("1a Levelised DTC!C13"));
        }
    }

    /**
     * Rejects a foreign currency visibly rendered by an Excel cell number format.
     *
     * @throws Exception if the fixture cannot be created
     */
    @Test
    void rejectsRenderedForeignCurrencyFormat() throws Exception {
        var file = tempDirectory.resolve("foreign-format-annex-9.xlsx");
        createWorkbook(file, sheet -> {
            var cell = sheet.getRow(12).getCell(2);
            var style = sheet.getWorkbook().createCellStyle();
            style.setDataFormat(sheet.getWorkbook().createDataFormat().getFormat("\"USD \"0.00"));
            cell.setCellFormula("12.34");
            cell.setCellStyle(style);
        });
        var failure = assertThrows(ImportException.class,
                () -> new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file));
        assertTrue(failure.getMessage().contains("1a Levelised DTC!C13"));
    }

    /**
     * Exercises the classified diagnostic summary and verifies that even a
     * significant difference never substitutes the underlying numeric value.
     *
     * @throws Exception if the fixture cannot be written or parsed
     */
    @Test
    void classifiesWorkbookDiagnosticsWithoutChangingImportedAmounts() throws Exception {
        var file = tempDirectory.resolve("diagnostics.xlsx");
        createWorkbook(file, sheet -> {
            var workbook = sheet.getWorkbook();
            var row = sheet.getRow(12);
            var pennies = workbook.createCellStyle();
            pennies.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
            var wholePounds = workbook.createCellStyle();
            wholePounds.setDataFormat(workbook.createDataFormat().getFormat("0"));
            var hidden = workbook.createCellStyle();
            hidden.setDataFormat(workbook.createDataFormat().getFormat("0.00;-0.00;\"-\""));
            row.getCell(2).setCellFormula("2198.0200000000004");
            row.getCell(2).setCellStyle(pennies);
            row.getCell(3).setCellFormula("199.89928571428572");
            row.getCell(3).setCellStyle(pennies);
            row.getCell(4).setCellFormula("0");
            row.getCell(4).setCellStyle(hidden);
            row.getCell(5).setCellFormula("1234.25");
            row.getCell(5).setCellStyle(wholePounds);
        });
        var messages = new java.util.ArrayList<java.util.logging.LogRecord>();
        var handler = new java.util.logging.Handler() {
            /** {@inheritDoc} */
            @Override
            public void publish(java.util.logging.LogRecord record) {
                messages.add(record);
            }

            /** {@inheritDoc} */
            @Override
            public void flush() {
                // No buffered output.
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
                // No owned resources.
            }
        };
        var logger = OfgemPriceCapWorkbookExtractor.LOGGER;
        var previous = logger.getLevel();
        logger.addHandler(handler);
        logger.setLevel(java.util.logging.Level.ALL);
        try {
            var result = new OfgemPriceCapWorkbookExtractor().extract(new ExcelDataParser(), file);
            assertEquals(47, result.levels().size());
            assertEquals(new BigDecimal("2198.020000"), result.levels().get(0).amountGbp());
            assertEquals(new BigDecimal("199.900000"), result.levels().get(1).amountGbp());
            assertEquals(new BigDecimal("1234.000000"), result.levels().get(2).amountGbp());
            var summary = messages.stream()
                    .filter(record -> record.getMessage().startsWith("Ofgem workbook: floating-point artefacts="))
                    .findFirst().orElseThrow();
            // POI versions may resolve the tiny floating-point literal exactly
            // at display precision; the substantive categories are invariant.
            assertEquals("1", summary.getParameters()[1]);
            assertEquals("1", summary.getParameters()[2]);
            assertEquals("1", summary.getParameters()[3]);
            assertEquals(java.util.logging.Level.INFO, summary.getLevel());
            assertTrue(messages.stream().anyMatch(record -> record.getLevel() == java.util.logging.Level.WARNING
                    && record.getMessage().contains("blank or dash display")));
        } finally {
            logger.removeHandler(handler);
            logger.setLevel(previous);
        }
    }
}
