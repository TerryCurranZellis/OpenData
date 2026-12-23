/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.domain.energy.GbpAmount;
import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.parsing.ExcelParserService;
import com.towermarsh.opendata.parsing.ExcelSheet;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPaymentMethod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemRegion;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Extracts the levelised annual default-tariff-cap values from Ofgem Annex 9.
 *
 * <p>The extractor locates structural labels instead of relying solely on fixed
 * row numbers, while retaining the known C:J output-column meanings.</p>
  *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OfgemPriceCapWorkbookExtractor {

    /** Creates an extractor for the published Annex 9 workbook structure. */
    public OfgemPriceCapWorkbookExtractor() {
    }

    /** Logger for source-value diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(OfgemPriceCapWorkbookExtractor.class.getName());

    /**
     * Worksheet containing the published levelised annual cap values.
     */
    public static final String OUTPUT_SHEET = "1a Levelised DTC";

    /** Case-insensitive UK formatter for full month names and years in period headings. */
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
            var diagnostics = new EnumMap<OfgemDisplayDifference, Long>(OfgemDisplayDifference.class);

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
                        levels, diagnostics);
            }

            if (levels.isEmpty()) {
                throw new ImportException("No Ofgem price-cap levels were extracted");
            }
            LOGGER.log(Level.INFO, "Ofgem workbook: floating-point artefacts={0}; display rounding={1};"
                    + " hidden numeric cells={2}; significant discrepancies={3}; published display values retained",
                    new Object[]{formatInteger(diagnostics.getOrDefault(OfgemDisplayDifference.FLOATING_POINT, 0L)),
                        formatInteger(diagnostics.getOrDefault(OfgemDisplayDifference.DISPLAY_ROUNDING, 0L)),
                        formatInteger(diagnostics.getOrDefault(OfgemDisplayDifference.HIDDEN_NUMERIC, 0L)),
                        formatInteger(diagnostics.getOrDefault(OfgemDisplayDifference.SIGNIFICANT, 0L))});
            return new OfgemPriceCapWorkbookData(period, levels);
        });
    }

    /**
     * Extracts published display amounts, comparing numeric cells for diagnostics only.
     *
     * @param sheet input sheet
     * @param firstDataRow input first data row
     * @param paymentMethodCode input payment method code
     * @param destination extracted price-cap levels
     * @param diagnostics per-workbook diagnostic counts
     * @throws ImportException if extraction or exact amount validation fails
     */
    private static void extractSection(
            ExcelSheet sheet,
            int firstDataRow,
            String paymentMethodCode,
            List<OfgemPriceCapLevel> destination,
            Map<OfgemDisplayDifference, Long> diagnostics) throws ImportException {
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
                var address = sheet.cellAddress(rowIndex, meaning.columnIndex());
                var numeric = sheet.numericValue(rowIndex, meaning.columnIndex());
                if (formatted.isBlank() || formatted.equals("-")) {
                    if (numeric.isPresent()) {
                        diagnostics.merge(OfgemDisplayDifference.HIDDEN_NUMERIC, 1L, Long::sum);
                        LOGGER.log(Level.WARNING, "Ofgem {0}: numeric cell {1} has a blank or dash display; omitted",
                                new Object[]{address, numeric.get().toPlainString()});
                    }
                    continue;
                }
                var amount = parseAmount(formatted, address);
                if (numeric.isPresent() && numeric.get().compareTo(amount) != 0) {
                    var difference = OfgemDisplayDifference.classify(numeric.orElseThrow(), amount);
                    diagnostics.merge(difference, 1L, Long::sum);
                    LOGGER.log(difference.logLevel(), "Ofgem {0}: {1}; numeric value {2}; displayed amount {3} retained",
                            new Object[]{address, difference.name(), numeric.get().toPlainString(), amount.toPlainString()});
                }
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
     * Reads the optional positive, exact integer column reference.
     * Rejects underlying numeric values hidden by display rounding.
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
                    var displayed = DataValues.parseGroupedDecimal(reference);
                    var index = DataValues.requireRange(displayed.intValueExact(), 1, Integer.MAX_VALUE,
                            "sourceColumnReference");
                    var numeric = sheet.numericValue(rowIndex, columnIndex + 1);
                    if (numeric.isPresent() && numeric.get().compareTo(displayed) != 0) {
                        throw new IllegalArgumentException("Numeric and displayed column references differ");
                    }
                    return index;
                }
                catch (IllegalArgumentException | ArithmeticException exception) {
                    throw new ImportException("Invalid current Ofgem column reference at "
                            + sheet.name() + "!" + sheet.cellAddress(rowIndex, columnIndex + 1)
                            + ": " + exception.getMessage(), exception);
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
     * Parses a published display amount without silently rounding or removing invalid grouping.
     *
     * @param formatted formatted workbook cell text
     * @param address source cell address
     * @return exact non-negative GBP amount at SQL scale six
     * @throws ImportException if the amount is malformed, negative or inexact
     */
    private static BigDecimal parseAmount(String formatted, String address)
            throws ImportException {
        try {
            var parsed = GbpAmount.parse(formatted, true);
            if (parsed.resolution().defaulted()) {
                LOGGER.log(Level.FINE, "Ofgem {0}: GBP supplied by the fixed dataset contract", address);
            }
            return OfgemPriceCapLevel.validateAmount(parsed.amount());
        }
        catch (IllegalArgumentException exception) {
            throw new ImportException("Invalid Ofgem monetary value at " + OUTPUT_SHEET + "!" + address
                    + ": " + exception.getMessage(), exception);
        }
    }

}
