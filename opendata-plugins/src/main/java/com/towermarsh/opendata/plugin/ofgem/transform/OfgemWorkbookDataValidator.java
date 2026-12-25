/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;

import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.foundation.DataValues;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Validates invariants that span multiple extracted Ofgem price-cap rows.
 *
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class OfgemWorkbookDataValidator {

    /** Creates the validator for cross-row price-cap workbook invariants. */
    public OfgemWorkbookDataValidator() {
    }

    /**
     * Validates the uniqueness of source cells and business keys.
     *
     * @param data extracted price-cap workbook data
     * @return validated workbook data
     * @throws ImportException when a source cell or business key is repeated
     */
    public OfgemPriceCapWorkbookData validate( OfgemPriceCapWorkbookData data)
            throws ImportException {
        Objects.requireNonNull(data, "data");
        Set<String> sourceCells = new HashSet<>();
        Set<String> businessKeys = new HashSet<>();
        for (var level : data.levels()) {
            var sourceCell = level.sourceSheet() + '!' + level.sourceCell();
            DataValues.requireUnique(sourceCells, sourceCell,
                    key -> new ImportException("Duplicate Ofgem source cell: " + key));
            var businessKey = String.join(
                    "|",
                    level.regionCode(),
                    level.paymentMethodCode(),
                    level.tariffTypeCode(),
                    level.consumptionBasisCode(),
                    Boolean.toString(level.vatIncluded()));
            DataValues.requireUnique(businessKeys, businessKey,
                    key -> new ImportException("Duplicate Ofgem price-cap row: " + key));
        }
        return data;
    }
}
