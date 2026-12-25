/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;

import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * One annual cap level from the Ofgem "1a Levelised DTC" worksheet.
 * @param regionCode price-cap region code
 * @param paymentMethodCode payment method code
 * @param tariffTypeCode tariff type code
 * @param consumptionBasisCode consumption basis code
 * @param amountGbp published displayed price-cap amount in pounds sterling, exact to SQL storage scale
 * @param vatIncluded whether the amount includes VAT
 * @param sourceSheet source worksheet name
 * @param sourceCell source cell reference
  *
 * @author Terry Curran
 * @version 4.6.0
 */
public record OfgemPriceCapLevel(
        String regionCode,
        String paymentMethodCode,
        String tariffTypeCode,
        String consumptionBasisCode,
        BigDecimal amountGbp,
        boolean vatIncluded,
        String sourceSheet,
        String sourceCell) {

    /** SQL precision for the annual cap amount. */
    private static final int AMOUNT_PRECISION = 19;

    /** SQL fractional digits for the annual cap amount. */
    private static final int AMOUNT_SCALE = 6;

    /**
     * Validates and normalises record components.
     * @throws IllegalArgumentException if the amount or a required field is invalid
     * @throws NullPointerException if the amount is null
     */

    public OfgemPriceCapLevel {
        regionCode = requireCode(regionCode, "regionCode", 40);
        paymentMethodCode = requireCode(paymentMethodCode, "paymentMethodCode", 30);
        tariffTypeCode = requireCode(tariffTypeCode, "tariffTypeCode", 40);
        consumptionBasisCode = requireCode(consumptionBasisCode, "consumptionBasisCode", 20);
        amountGbp = validateAmount(amountGbp);
        sourceSheet = DataValues.requireText(sourceSheet, "sourceSheet", 128);
        sourceCell = requireCode(sourceCell, "sourceCell", 20);
    }

    /**
     * Validates an annual cap amount without rounding, matching DECIMAL(19,6)
     * and the non-negative level constraint. Shared with the workbook extractor
     * so invalid cells can be reported with their original sheet and address.
     *
     * @param amountGbp published amount in pounds
     * @return exact non-negative amount at storage scale
     * @throws IllegalArgumentException if negative or not exactly representable
     * @throws NullPointerException if null
     * @since 4.6.0
     */
    public static BigDecimal validateAmount(BigDecimal amountGbp) {
        var exact = DataValues.requirePrecisionAndScale(
                Objects.requireNonNull(amountGbp, "amountGbp"), AMOUNT_PRECISION, AMOUNT_SCALE, "amountGbp");
        if (exact.signum() < 0) {
            throw new IllegalArgumentException("amountGbp cannot be negative");
        }
        return exact;
    }

    /**
     * Validates fixed provider codes and generated cell references as ASCII.
     *
     * @param value value of value
     * @param name requested name
     * @param maximumBytes destination VARCHAR capacity
     * @return validated code
     */
    private static String requireCode(String value, String name, int maximumBytes) {
        return UnicodeText.requireEncodedCapacity(DataValues.requireTrimmedNonBlank(value, name + " cannot be blank"),
                StandardCharsets.US_ASCII, maximumBytes, name);
    }
}
