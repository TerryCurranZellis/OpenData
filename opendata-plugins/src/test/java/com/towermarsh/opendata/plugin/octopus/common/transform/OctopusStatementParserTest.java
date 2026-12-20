/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Tests typed Octopus statement parsing helpers.
 *
 * @author Terry Curran
 * @version 4.5.1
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
        assertEquals(new BigDecimal("2257.0"), record.startReadingValue());
        assertEquals(new BigDecimal("42.78"), record.totalCostGbp());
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
}
