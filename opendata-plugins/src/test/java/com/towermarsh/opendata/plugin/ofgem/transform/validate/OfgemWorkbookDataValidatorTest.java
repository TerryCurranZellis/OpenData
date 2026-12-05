/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform.validate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class OfgemWorkbookDataValidatorTest {
    private final OfgemWorkbookDataValidator validator = new OfgemWorkbookDataValidator();

    /**
     * Verifies that the implementation returns valid workbook data.
     *
     * @throws ImportException if returns valid workbook data fails
     */
    @Test
    void returnsValidWorkbookData() throws ImportException {
        var data = data(level("A1", "NORTH_WEST"));
        assertSame(data, validator.validate(data));
    }

    /**
     * Verifies that the implementation rejects duplicate business keys.
     */
    @Test
    void rejectsDuplicateBusinessKeys() {
        var data = data(
                level("A1", "NORTH_WEST"),
                level("A2", "NORTH_WEST"));
        assertThrows(ImportException.class, () -> validator.validate(data));
    }

    /**
     * Data.
     *
     * @param levels levels
     * @return result of data
     */
    private static OfgemPriceCapWorkbookData data(final OfgemPriceCapLevel... levels) {
        return new OfgemPriceCapWorkbookData(
                new OfgemPriceCapPeriod(
                        "January 2026 - March 2026",
                        LocalDate.of(2026, 1, 1),
                        LocalDate.of(2026, 3, 31),
                        1,
                        true),
                List.of(levels));
    }

    /**
     * Level.
     *
     * @param cell cell
     * @param region region
     * @return result of level
     */
    private static OfgemPriceCapLevel level(final String cell, final String region) {
        return new OfgemPriceCapLevel(
                region,
                "OTHER",
                "GAS",
                "NIL",
                BigDecimal.TEN,
                false,
                "1a Levelised DTC",
                cell);
    }
}
