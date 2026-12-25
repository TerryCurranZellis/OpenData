/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Tests typed Octopus statement parsing helpers.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class OctopusStatementParserTest {

    /**
     * Verifies that the implementation builds typed electricity record from parsed section.
     */
    @Test
    void buildsTypedElectricityRecordFromParsedSection() {
        var record = OctopusStatementParser.newElectricityRecord(
                """
                Electricity Supply number 12345 2000012845052
                Energy Charges for Meter 20E5013326
                About Your Tariff Octopus Flexible Tariff (7th Dec. 2021 - 5th Jan. 2022)
                Unit Rate 15.51p/kWh
                7th Dec. 2021 2257.0 Smart meter reading
                5th Jan. 2022 2481.3 Actual reading
                Energy Used 224.3 kWh @ 15.51p/kWh
                Standing Charge 31 days @ 19.23p/day £5.96
                Total Electricity Charges £42.78
                """,
                "2022-01-05",
                "2021-12-07",
                "2022-01-05");

        assertEquals(LocalDate.of(2022, 1, 5), record.billDate());
        assertEquals("Octopus Flexible Tariff", record.tariffName());
        assertEquals(new BigDecimal("2257.000000"), record.startReadingValue());
        assertEquals(new BigDecimal("42.780000"), record.totalCostGbp());
    }

    /**
     * Verifies that the implementation rejects electricity section when required decimal is missing.
     */
    @Test
    void rejectsElectricitySectionWhenRequiredDecimalIsMissing() {
        assertThrows(IllegalArgumentException.class, () -> OctopusStatementParser.newElectricityRecord(
                """
                Electricity Supply number 12345 2000012845052
                Energy Charges for Meter 20E5013326
                Octopus Flexible Tariff (7th Dec. 2021 - 5th Jan. 2022)
                7th Dec. 2021 2257.0 Smart meter reading
                5th Jan. 2022 2481.3 Actual reading
                Energy Used 224.3 kWh @ 15.51p/kWh
                Standing Charge 31 days @ 19.23p/day £5.96
                Total Electricity Charges
                """,
                "2022-01-05",
                "2021-12-07",
                "2022-01-05"));
    }

    /** Verifies ordinal dates and English month variants. */
    @Test
    void parsesBillDateVariants() {
        assertEquals("2024-02-29", OctopusStatementParser.convertOctopusDate("29th February 2024"));
        assertEquals("2026-09-01", OctopusStatementParser.convertOctopusDate("1st Sept. 2026"));
        assertEquals("2026-09-02", OctopusStatementParser.convertOctopusDate("2nd Sept 2026"));
        assertEquals("2026-12-03", OctopusStatementParser.convertOctopusDate(" 3rd DEC 2026 "));
    }

    /** Verifies invalid or incomplete dates are not silently accepted. */
    @Test
    void rejectsInvalidBillDates() {
        assertEquals("", OctopusStatementParser.convertOctopusDate("29th Feb. 2023"));
        assertEquals("", OctopusStatementParser.convertOctopusDate("31st April 2026"));
        assertEquals("", OctopusStatementParser.convertOctopusDate("1st Jan. 2026 trailing"));
        assertEquals("", OctopusStatementParser.convertOctopusDate(null));
        assertEquals("", OctopusStatementParser.convertOctopusDate(" "));
    }
    /** Verifies that the parser cannot be constructed without a PDF service. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMissingPdfService() {
        var failure = assertThrows(NullPointerException.class,
                () -> new OctopusStatementParser(Path.of("samples"), null));
        assertEquals("pdfTextExtractor", failure.getMessage());
    }

    /** Verifies full grouped amounts and signed electricity adjustments are preserved. */
    @Test
    void parsesSignedGroupedElectricityAmounts() {
        var record = OctopusStatementParser.newElectricityRecord(electricitySection(),
                "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("2481.300000"), record.endReadingValue());
        assertEquals(new BigDecimal("-224.300000"), record.energyUsedKwh());
        assertEquals(new BigDecimal("15.123456"), record.unitRatePKwh());
        assertEquals(new BigDecimal("-5.960000"), record.standingChargeTotalGbp());
        assertEquals(new BigDecimal("-1234.567891"), record.totalCostGbp());
    }

    /** Verifies section extraction retains a complete amount after long whitespace. */
    @Test
    void extractsEntireChargeToken() {
        var text = electricitySection().replace("Total Electricity Charges -£1,234.567891",
                "Total Electricity Charges" + " ".repeat(35) + "-£1,234.567891");
        var sections = OctopusStatementParser.getElectricitySections(text);
        assertEquals(1, sections.size());
        var record = OctopusStatementParser.newElectricityRecord(sections.get(0),
                "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("-1234.567891"), record.totalCostGbp());
    }

    /** Verifies required values with excessive scale or invalid grouping fail. */
    @Test
    void rejectsInexactAndMalformedAmounts() {
        var excessScale = assertThrows(IllegalArgumentException.class,
                () -> OctopusStatementParser.newElectricityRecord(
                        electricitySection().replace("1,234.567891", "1,234.5678912"),
                        "2022-01-05", "2021-12-07", "2022-01-05"));
        assertTrue(excessScale.getMessage().contains("totalCostGbp"));
        var invalidGrouping = assertThrows(IllegalArgumentException.class,
                () -> OctopusStatementParser.newElectricityRecord(
                        electricitySection().replace("1,234.567891", "12,34.56"),
                        "2022-01-05", "2021-12-07", "2022-01-05"));
        assertTrue(invalidGrouping.getMessage().contains("digit grouping"));
    }

    /** Verifies signed gas quantities and charge corrections. */
    @Test
    void parsesSignedGasAmounts() {
        var record = OctopusStatementParser.newGasRecord("""
                Gas Meter Point Reference: 3343444302
                Energy Charges for Meter E6E01319111907
                About Your Tariff Octopus Flexible Tariff (7th Dec. 2021 - 5th Jan. 2022)
                Unit Rate 2.98p/kWh
                7th Dec. 2021 1,839.9 Smart meter reading
                5th Jan. 2022 1,664.2 Actual reading
                Consumption -175.7 Units (m3)
                Energy Used* -1,952.1 kWh @ 2.98p/kWh
                Standing Charge 31 days @ 17.00p/day £-5.27
                Total Gas Charges £-66.61
                """, "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("-175.700000"), record.consumptionM3());
        assertEquals(new BigDecimal("-1952.100000"), record.energyUsedKwh());
        assertEquals(new BigDecimal("-5.270000"), record.standingChargeTotalGbp());
        assertEquals(new BigDecimal("-66.610000"), record.totalCostGbp());
    }

    /** Checks explicit GBP codes, signed amounts and section boundary preservation. */
    @Test
    void acceptsExplicitGbpCodes() {
        var text = electricitySection().replace("-£5.96", "GBP -5.96")
                .replace("-£1,234.567891", "-GBP 1,234.567891");
        var sections = OctopusStatementParser.getElectricitySections(text);
        assertEquals(1, sections.size());
        var record = OctopusStatementParser.newElectricityRecord(sections.get(0),
                "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("-5.960000"), record.standingChargeTotalGbp());
        assertEquals(new BigDecimal("-1234.567891"), record.totalCostGbp());
        assertEquals(new BigDecimal("15.123456"), record.unitRatePKwh());
    }

    /** Rejects foreign or ambiguous prefixes in either charge, even after section extraction. */
    @Test
    void rejectsConflictingChargeCurrencies() {
        for (var prefix : java.util.List.of("USD ", "EUR ", "JPY ", "ZZZ ", "US$", "$", "€")) {
            var text = electricitySection().replace("-£1,234.567891", "-" + prefix + "1,234.567891");
            var section = OctopusStatementParser.getElectricitySections(text).get(0);
            var failure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(section,
                            "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(failure.getMessage().contains("totalCostGbp"));
            assertTrue(failure.getMessage().contains("currency") || failure.getMessage().contains("Currency"));
            var standing = electricitySection().replace("-£5.96", "-" + prefix + "5.96");
            var standingFailure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(standing,
                            "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(standingFailure.getMessage().contains("standingChargeTotalGbp"));
        }
    }

    /** Rejects recognised suffix conflicts without mistaking the VAT heading for currency. */
    @Test
    void validatesTrailingCurrencyMarkers() {
        for (var suffix : java.util.List.of(" USD", " EUR", " JPY", " XXX", " €", " $")) {
            var text = electricitySection().replace("-£1,234.567891", "-£1,234.567891" + suffix);
            var failure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.getElectricitySections(text));
            assertTrue(failure.getMessage().contains("totalCostGbp"));
            var direct = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(text, "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(direct.getMessage().contains("totalCostGbp"));
            var standing = electricitySection().replace("-£5.96", "-£5.96" + suffix);
            var standingFailure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(standing,
                            "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(standingFailure.getMessage().contains("standingChargeTotalGbp"));
        }
        var text = electricitySection().replace("-£1,234.567891", "-£1,234.567891 VAT");
        var section = OctopusStatementParser.getElectricitySections(text).get(0);
        var record = OctopusStatementParser.newElectricityRecord(section, "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("-1234.567891"), record.totalCostGbp());
    }

    /** A missing primary rate may fall back, but an invalid explicit rate may not. */
    @Test
    void rejectsIncorrectPrimaryTariffUnits() {
        var fallback = OctopusStatementParser.newElectricityRecord(
                electricitySection().replace("Unit Rate 15.123456p/kWh", ""),
                "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("15.123456"), fallback.unitRatePKwh());
        for (var rate : java.util.List.of("USD 15.123456/kWh", "15.123456c/kWh", "£0.15123456/kWh", "15.123456")) {
            var text = electricitySection().replace("Unit Rate 15.123456p/kWh", "Unit Rate " + rate);
            var failure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(text,
                            "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(failure.getMessage().contains("unitRatePKwh"));
        }
    }

    /** Octopus totals must have explicit currency prefixes; duplicate signs are invalid. */
    @Test
    void rejectsUnlabelledAndDoubleSignedTotals() {
        for (var value : java.util.List.of("1234.567891", "-£-1234.567891")) {
            var text = electricitySection().replace("-£1,234.567891", value);
            var failure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(text,
                            "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(failure.getMessage().contains("totalCostGbp"));
        }
    }

    /** Checks gas currency and unit validation uses the same contract as electricity. */
    @Test
    void validatesGasCurrencyAndRateUnits() {
        var text = """
                Gas Meter Point Reference: 3343444302
                Energy Charges for Meter E6E01319111907
                About Your Tariff Octopus Flexible Tariff (7th Dec. 2021 - 5th Jan. 2022)
                Unit Rate 2.98p/kWh
                7th Dec. 2021 1,839.9 Smart meter reading
                5th Jan. 2022 1,664.2 Actual reading
                Consumption -175.7 Units (m3)
                Energy Used* -1,952.1 kWh @ 2.98p/kWh
                Standing Charge 31 days @ 17.00p/day GBP -5.27
                Total Gas Charges GBP -66.61
                """;
        var record = OctopusStatementParser.newGasRecord(text, "2022-01-05", "2021-12-07", "2022-01-05");
        assertEquals(new BigDecimal("-66.610000"), record.totalCostGbp());
        assertEquals(new BigDecimal("2.980000"), record.unitRatePKwh());
        var failure = assertThrows(IllegalArgumentException.class,
                () -> OctopusStatementParser.newGasRecord(text.replace("GBP -66.61", "EUR -66.61"),
                        "2022-01-05", "2021-12-07", "2022-01-05"));
        assertTrue(failure.getMessage().contains("totalCostGbp"));
        var rateFailure = assertThrows(IllegalArgumentException.class,
                () -> OctopusStatementParser.newGasRecord(text.replace("Unit Rate 2.98p/kWh", "Unit Rate USD 2.98/kWh"),
                        "2022-01-05", "2021-12-07", "2022-01-05"));
        assertTrue(rateFailure.getMessage().contains("unitRatePKwh"));
    }

    /** Checks that variations of an explicit rate label cannot bypass unit validation. */
    @Test
    void validatesPrimaryRateLabelVariants() {
        for (var label : java.util.List.of("Unit rate", "UNIT RATE", "Unit  Rate")) {
            var valid = electricitySection().replace("Unit Rate", label);
            var record = OctopusStatementParser.newElectricityRecord(valid, "2022-01-05", "2021-12-07", "2022-01-05");
            assertEquals(new BigDecimal("15.123456"), record.unitRatePKwh());
            var invalid = valid.replace(label + " 15.123456p/kWh", label + " USD 15.123456/kWh");
            var failure = assertThrows(IllegalArgumentException.class,
                    () -> OctopusStatementParser.newElectricityRecord(invalid, "2022-01-05", "2021-12-07", "2022-01-05"));
            assertTrue(failure.getMessage().contains("unitRatePKwh"));
        }
    }

    /**
     * Returns a representative signed statement section with grouped numbers.
     *
     * @return fixture section
     */
    private static String electricitySection() {
        return """
                Electricity Supply number 12345 2000012845052
                Energy Charges for Meter 20E5013326
                About Your Tariff Octopus Flexible Tariff (7th Dec. 2021 - 5th Jan. 2022)
                Unit Rate 15.123456p/kWh
                7th Dec. 2021 2,257.0 Smart meter reading
                5th Jan. 2022 2,481.3 Actual reading
                Energy Used -224.3 kWh @ 15.123456p/kWh
                Standing Charge 31 days @ 19.23p/day -£5.96
                Total Electricity Charges -£1,234.567891
                """;
    }
}
