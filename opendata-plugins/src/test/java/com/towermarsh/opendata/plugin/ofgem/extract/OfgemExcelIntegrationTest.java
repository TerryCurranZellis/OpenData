/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import com.towermarsh.opendata.parser.ExcelDataParser;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies Ofgem workbook extraction using the real Core Excel parser.
 * @author Terry Curran
 * @version 4.5.1
 */
class OfgemExcelIntegrationTest {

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
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(OfgemPriceCapWorkbookExtractor.OUTPUT_SHEET);
            Row period = sheet.createRow(5);
            period.createCell(1).setCellValue("28AD Charge Restriction Period:");
            period.createCell(2).setCellValue("July 2026 - September 2026");

            int rowIndex = 8;
            rowIndex = addSection(sheet, rowIndex, "Other Payment Method", 100.0);
            rowIndex = addSection(sheet, rowIndex, "Standard Credit", 200.0);
            addSection(sheet, rowIndex, "PPM", 300.0);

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
}
