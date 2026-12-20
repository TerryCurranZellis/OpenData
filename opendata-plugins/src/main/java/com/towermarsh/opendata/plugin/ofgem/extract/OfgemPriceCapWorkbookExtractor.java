/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.parsing.ExcelParserService;
import com.towermarsh.opendata.parsing.ExcelSheet;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPaymentMethod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemRegion;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import com.towermarsh.opendata.foundation.DataValues;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.OptionalInt;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Extracts the levelised annual default-tariff-cap values from Ofgem Annex 9.
 *
 * <p>The extractor locates structural labels instead of relying solely on fixed
 * row numbers, while retaining the known C:J output-column meanings.</p>
  *
 * @author Terry Curran
 * @version 4.5.1
 */
public class OfgemPriceCapWorkbookExtractor {

    /**
     *
     */
    public static final String OUTPUT_SHEET = "1a Levelised DTC";

    private static final DateTimeFormatter MONTH_YEAR =
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("MMMM uuuu")
                    .toFormatter(Locale.UK);



    /**
     * Extracts a typed period and all price-cap-level cells.
     *
     * @param parser framework Excel service
     * @param workbookFile Ofgem workbook
     * @return extracted data
     * @throws ImportException if the workbook structure or values are invalid
     */
    public OfgemPriceCapWorkbookData extract(ExcelParserService parser, Path workbookFile)
            throws ImportException {
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(workbookFile, "workbookFile");
        return parser.readSheet(workbookFile, OUTPUT_SHEET, 0, true, sheet -> {
            var periodName = findPeriodName(sheet);
            var period = parsePeriod(
                    periodName,
                    findSourceColumnReference(sheet));
            var levels = new ArrayList<OfgemPriceCapLevel>();

            for (var payment : OfgemPaymentMethod.values()) {
                var sectionRow = findRow(sheet, payment.heading());
                var regionHeaderRow = findFollowingRow(
                        sheet,
                        sectionRow,
                        "Charge Restriction Region");
                extractSection(
                        sheet,
                        regionHeaderRow + 2,
                        payment.code(),
                        levels);
            }

            if (levels.isEmpty()) {
                throw new ImportException("No Ofgem price-cap levels were extracted");
            }
            return new OfgemPriceCapWorkbookData(period, levels);
        });
    }

    /**
     * Extract section.
     *
     * @param sheet input sheet
     * @param firstDataRow input first data row
     * @param paymentMethodCode input payment method code
     * @param destination input destination
     * @throws ImportException if extract section fails
     */
    private static void extractSection(
            ExcelSheet sheet,
            int firstDataRow,
            String paymentMethodCode,
            List<OfgemPriceCapLevel> destination) throws ImportException {
        for (var rowIndex = firstDataRow; rowIndex <= sheet.lastRowIndex(); rowIndex++) {
            var regionText = sheet.text(rowIndex, 1).trim();
            if (regionText.isBlank()) {
                return;
            }

            var vatIncluded = regionText.toLowerCase(Locale.ROOT)
                    .contains("inc vat");
            var regionCode = OfgemRegion.fromDisplayName(regionText).code();
            for (var meaning : OfgemOutputColumn.values()) {
                var formatted = sheet.text(rowIndex, meaning.columnIndex()).trim();
                if (formatted.isBlank() || formatted.equals("-")) {
                    continue;
                }
                var address = sheet.cellAddress(rowIndex, meaning.columnIndex());
                var amount = parseAmount(formatted, address);
                destination.add(new OfgemPriceCapLevel(
                        regionCode,
                        paymentMethodCode,
                        meaning.tariffType().code(),
                        meaning.consumptionBasis().code(),
                        amount,
                        vatIncluded,
                        OUTPUT_SHEET,
                        address));
            }
        }
    }

    /**
     * Returns find period name.
     *
     * @param sheet input sheet
     * @return result of find period name
     * @throws ImportException if find period name fails
     */
    private static String findPeriodName(
            ExcelSheet sheet) throws ImportException {
        var rowIndex = findRow(
                sheet,
                "28AD Charge Restriction Period:");
        var periodName = sheet.text(rowIndex, 2).trim();
        if (periodName.isBlank()) {
            throw new ImportException("Ofgem charge-restriction period is blank");
        }
        return periodName;
    }

    /**
     * Parses or formats period.
     *
     * @param periodName requested period name
     * @param sourceColumnReference input source column reference
     * @return result of parse period
     * @throws ImportException if parse period fails
     */
    private static OfgemPriceCapPeriod parsePeriod(
            String periodName,
            Integer sourceColumnReference) throws ImportException {
        var parts = periodName.split("\\s+-\\s+", 2);
        if (parts.length != 2) {
            throw new ImportException("Unrecognised Ofgem period: " + periodName);
        }
        try {
            var firstMonth = DateTimeParsers.parseYearMonth(parts[0].trim(), MONTH_YEAR);
            var lastMonth = DateTimeParsers.parseYearMonth(parts[1].trim(), MONTH_YEAR);
            var from = firstMonth.atDay(1);
            var to = lastMonth.atEndOfMonth();
            return new OfgemPriceCapPeriod(
                    periodName, from, to, sourceColumnReference, true);
        } catch (DateTimeParseException exception) {
            throw new ImportException("Unrecognised Ofgem period: " + periodName, exception);
        }
    }

    /**
     * Returns find source column reference.
     *
     * @param sheet input sheet
     * @return result of find source column reference
     * @throws ImportException if find source column reference fails
     */
    private static Integer findSourceColumnReference(
            ExcelSheet sheet) throws ImportException {
        var marker = "Column reference, current charging period:";
        for (var rowIndex = 0; rowIndex <= sheet.lastRowIndex(); rowIndex++) {
            var lastColumn = sheet.columnCount(rowIndex);
            for (var columnIndex = 0; columnIndex < lastColumn; columnIndex++) {
                var text = sheet.text(rowIndex, columnIndex).trim();
                if (!text.equalsIgnoreCase(marker)) {
                    continue;
                }
                var reference = sheet.text(rowIndex, columnIndex + 1).trim();
                if (reference.isBlank()) {
                    return null;
                }
                try {
                    return Integer.valueOf(reference.replace(",", ""));
                } catch (NumberFormatException exception) {
                    throw new ImportException(
                            "Invalid current Ofgem column reference: " + reference,
                            exception);
                }
            }
        }
        return null;
    }

    /**
     * Returns find following row.
     *
     * @param sheet input sheet
     * @param afterRow input after row
     * @param expectedText input expected text
     * @return result of find following row
     * @throws ImportException if find following row fails
     */
    private static int findFollowingRow(
            ExcelSheet sheet,
            int afterRow,
            String expectedText) throws ImportException {
        var match = findLabel(sheet, afterRow + 1, expectedText);
        if (match.isPresent()) {
            return match.getAsInt();
        }
        throw new ImportException(
                "Unable to locate '" + expectedText + "' after row " + (afterRow + 1));
    }

    /**
     * Returns find row.
     *
     * @param sheet input sheet
     * @param expectedText input expected text
     * @return result of find row
     * @throws ImportException if find row fails
     */
    private static int findRow(
            ExcelSheet sheet,
            String expectedText) throws ImportException {
        var match = findLabel(sheet, 0, expectedText);
        if (match.isPresent()) {
            return match.getAsInt();
        }
        throw new ImportException("Unable to locate Ofgem label: " + expectedText);
    }

    /**
     * Searches the label column from the supplied starting row.
     *
     * @param sheet worksheet
     * @param firstRow inclusive starting row
     * @param expectedText label
     * @return matching row, or empty if not found
     */
    private static OptionalInt findLabel(ExcelSheet sheet, int firstRow, String expectedText) {
        for (var rowIndex = firstRow; rowIndex <= sheet.lastRowIndex(); rowIndex++) {
            if (sheet.text(rowIndex, 1)
                    .trim().equalsIgnoreCase(expectedText)) {
                return OptionalInt.of(rowIndex);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Parses or formats amount.
     *
     * @param formatted input formatted
     * @param address source cell address
     * @return result of parse amount
     * @throws ImportException if parse amount fails
     */
    private static BigDecimal parseAmount( String formatted, String address)
            throws ImportException {
        var normalised = formatted
                .replace("£", "")
                .replace(",", "")
                .trim();
        return DataValues.parse(normalised, BigDecimal::new, exception -> {
            return new ImportException(
                    "Invalid Ofgem monetary value at " + address + ": " + formatted,
                    exception);
        });
    }

}
