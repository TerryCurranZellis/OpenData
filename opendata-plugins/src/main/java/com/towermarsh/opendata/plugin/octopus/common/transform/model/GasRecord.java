/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform.model;

import java.math.BigDecimal;
import com.towermarsh.opendata.foundation.DataValues;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable record holding one row of extracted gas billing data, matching the
 * column layout of {@code gas_data.csv}.
 *
 * <h2>Example</h2>
 * <pre>
 *   GasRecord r = new GasRecord(
 *       LocalDate.of(2022, 1, 5), LocalDate.of(2021, 12, 7), LocalDate.of(2022, 1, 5),
 *       "Octopus Exclusive 12M Fixed", LocalDate.of(2021, 12, 4), LocalDate.of(2022, 1, 3),
 *       "3343444302", "E6E01319111907",
 *       LocalDate.of(2021, 12, 4), new BigDecimal("1664.2"), "Smart meter reading",
 *       LocalDate.of(2022, 1, 4), new BigDecimal("1839.9"), "Smart meter reading",
 *       new BigDecimal("175.8"), new BigDecimal("1952.1"), new BigDecimal("2.98"),
 *       new BigDecimal("17.00"), new BigDecimal("5.27"), new BigDecimal("66.61"));
 * </pre>
 *
 * @param billDate statement date in {@code yyyy-MM-dd} format
 * @param billPeriodStart overall bill period start in {@code yyyy-MM-dd}
 * @param billPeriodEnd overall bill period end in {@code yyyy-MM-dd}
 * @param tariffName Octopus tariff name
 * @param tariffPeriodStart tariff sub-period start in {@code yyyy-MM-dd}
 * @param tariffPeriodEnd tariff sub-period end in {@code yyyy-MM-dd}
 * @param mprn Meter Point Reference Number (gas supply point ID)
 * @param meterId physical meter serial number
 * @param startReadingDate opening meter reading date in {@code yyyy-MM-dd}
 * @param startReadingValue opening meter reading (m³)
 * @param startReadingType how the opening reading was obtained
 * @param endReadingDate closing meter reading date in {@code yyyy-MM-dd}
 * @param endReadingValue closing meter reading (m³)
 * @param endReadingType how the closing reading was obtained
 * @param consumptionM3 signed gas consumption in cubic metres
 * @param energyUsedKwh energy equivalent in kWh; may be negative
 * @param unitRatePKwh unit rate in pence per kWh
 * @param standingChargeRatePDay standing charge rate in pence per day
 * @param standingChargeTotalGbp signed billed standing charge total (£)
 * @param totalCostGbp signed total gas charge including VAT (£)
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 *
 */
public record GasRecord(
        LocalDate billDate,
        LocalDate billPeriodStart,
        LocalDate billPeriodEnd,
        String tariffName,
        LocalDate tariffPeriodStart,
        LocalDate tariffPeriodEnd,
        String mprn,
        String meterId,
        LocalDate startReadingDate,
        BigDecimal startReadingValue,
        String startReadingType,
        LocalDate endReadingDate,
        BigDecimal endReadingValue,
        String endReadingType,
        BigDecimal consumptionM3,
        BigDecimal energyUsedKwh,
        BigDecimal unitRatePKwh,
        BigDecimal standingChargeRatePDay,
        BigDecimal standingChargeTotalGbp,
        BigDecimal totalCostGbp) {

    /**
     * Validates record components and normalises exact decimals to six fractional digits.
     * Readings and rates must be non-negative; signed consumption and charges are retained.
     *
     * @throws IllegalArgumentException if a value violates the billing or SQL decimal contract
     * @throws NullPointerException if a required component is null
     */
    public GasRecord {
        Objects.requireNonNull(billDate, "billDate");
        Objects.requireNonNull(billPeriodStart, "billPeriodStart");
        Objects.requireNonNull(billPeriodEnd, "billPeriodEnd");
        tariffName = BillingRecordValidation.normaliseText(tariffName, "tariffName", false);
        tariffName = BillingRecordValidation.nationalText(tariffName, 200, "tariffName");
        Objects.requireNonNull(tariffPeriodStart, "tariffPeriodStart");
        Objects.requireNonNull(tariffPeriodEnd, "tariffPeriodEnd");
        mprn = BillingRecordValidation.normaliseText(mprn, "mprn", true);
        mprn = BillingRecordValidation.legacyText(mprn, 20, "mprn");
        meterId = BillingRecordValidation.normaliseText(meterId, "meterId", true);
        meterId = BillingRecordValidation.legacyText(meterId, 100, "meterId");
        Objects.requireNonNull(startReadingDate, "startReadingDate");
        startReadingValue = BillingRecordValidation.reading(startReadingValue, "startReadingValue");
        startReadingType = BillingRecordValidation.normaliseText(startReadingType, "startReadingType", false);
        startReadingType = BillingRecordValidation.nationalText(startReadingType, 100, "startReadingType");
        Objects.requireNonNull(endReadingDate, "endReadingDate");
        endReadingValue = BillingRecordValidation.reading(endReadingValue, "endReadingValue");
        endReadingType = BillingRecordValidation.normaliseText(endReadingType, "endReadingType", false);
        endReadingType = BillingRecordValidation.nationalText(endReadingType, 100, "endReadingType");
        consumptionM3 = BillingRecordValidation.quantity(consumptionM3, "consumptionM3");
        energyUsedKwh = BillingRecordValidation.quantity(energyUsedKwh, "energyUsedKwh");
        unitRatePKwh = BillingRecordValidation.rate(unitRatePKwh, "unitRatePKwh");
        standingChargeRatePDay = BillingRecordValidation.rate(standingChargeRatePDay, "standingChargeRatePDay");
        standingChargeTotalGbp = BillingRecordValidation.amount(standingChargeTotalGbp, "standingChargeTotalGbp");
        totalCostGbp = BillingRecordValidation.amount(totalCostGbp, "totalCostGbp");
        DataValues.require(billPeriodStart, date -> !date.isAfter(billPeriodEnd),
                "billPeriodStart must not be after billPeriodEnd");
        DataValues.require(tariffPeriodStart, date -> !date.isAfter(tariffPeriodEnd),
                "tariffPeriodStart must not be after tariffPeriodEnd");
        DataValues.require(startReadingDate, date -> !date.isAfter(endReadingDate),
                "startReadingDate must not be after endReadingDate");
        if (!mprn.isBlank() && !mprn.matches("\\d+")) {
            throw new IllegalArgumentException("mprn must be blank or numeric");
        }
    }

}
