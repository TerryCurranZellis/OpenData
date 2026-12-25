/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.extract;

import com.towermarsh.opendata.domain.energy.TariffType;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemConsumptionBasis;

/**
 * Annex 9 Levelised DTC output columns, in original worksheet order.
 * Column indexes are explicit and zero-based, not derived from enum ordinals.
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
enum OfgemOutputColumn {
    /** Single-rate electricity cap at nil consumption, worksheet column C. */
    ELECTRICITY_SINGLE_RATE_NIL(2, TariffType.ELECTRICITY_SINGLE_RATE, OfgemConsumptionBasis.NIL),
    /** Single-rate electricity cap at benchmark consumption, worksheet column D. */
    ELECTRICITY_SINGLE_RATE_BENCHMARK(3, TariffType.ELECTRICITY_SINGLE_RATE, OfgemConsumptionBasis.BENCHMARK),
    /** Multi-register electricity cap at nil consumption, worksheet column E. */
    ELECTRICITY_MULTI_REGISTER_NIL(4, TariffType.ELECTRICITY_MULTI_REGISTER, OfgemConsumptionBasis.NIL),
    /** Multi-register electricity cap at benchmark consumption, worksheet column F. */
    ELECTRICITY_MULTI_REGISTER_BENCHMARK(5, TariffType.ELECTRICITY_MULTI_REGISTER, OfgemConsumptionBasis.BENCHMARK),
    /** Gas cap at nil consumption, worksheet column G. */
    GAS_NIL(6, TariffType.GAS, OfgemConsumptionBasis.NIL),
    /** Gas cap at benchmark consumption, worksheet column H. */
    GAS_BENCHMARK(7, TariffType.GAS, OfgemConsumptionBasis.BENCHMARK),
    /** Dual-fuel cap at nil consumption, worksheet column I. */
    DUAL_FUEL_NIL(8, TariffType.DUAL_FUEL, OfgemConsumptionBasis.NIL),
    /** Dual-fuel cap at benchmark consumption, worksheet column J. */
    DUAL_FUEL_BENCHMARK(9, TariffType.DUAL_FUEL, OfgemConsumptionBasis.BENCHMARK);

    /** Explicit zero-based workbook column index. */
    private final int columnIndex;
    /** Shared tariff classification of the column. */
    private final TariffType tariffType;
    /** Provider-specific consumption basis represented by the column. */
    private final OfgemConsumptionBasis consumptionBasis;

    /**
     * Associates an output column with its tariff and consumption classifications.
     *
     * @param columnIndex zero-based workbook column index
     * @param tariffType shared tariff classification
     * @param consumptionBasis provider-specific consumption basis
     */
    OfgemOutputColumn(int columnIndex, TariffType tariffType, OfgemConsumptionBasis consumptionBasis) {
        this.columnIndex = columnIndex;
        this.tariffType = tariffType;
        this.consumptionBasis = consumptionBasis;
    }

    /**
     * Returns the worksheet position of this output column.
     *
     * @return zero-based worksheet column index
     */
    int columnIndex() {
        return columnIndex;
    }

    /**
     * Returns the tariff category of this output column.
     *
     * @return shared tariff classification
     */
    TariffType tariffType() {
        return tariffType;
    }

    /**
     * Returns the consumption classification of this output column.
     *
     * @return provider-specific consumption basis
     */
    OfgemConsumptionBasis consumptionBasis() {
        return consumptionBasis;
    }
}
