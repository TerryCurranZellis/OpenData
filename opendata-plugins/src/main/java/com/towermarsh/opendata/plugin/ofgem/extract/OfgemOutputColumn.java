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
 * @version 4.5.0
 */
enum OfgemOutputColumn {
    ELECTRICITY_SINGLE_RATE_NIL(2, TariffType.ELECTRICITY_SINGLE_RATE, OfgemConsumptionBasis.NIL),
    ELECTRICITY_SINGLE_RATE_BENCHMARK(3, TariffType.ELECTRICITY_SINGLE_RATE, OfgemConsumptionBasis.BENCHMARK),
    ELECTRICITY_MULTI_REGISTER_NIL(4, TariffType.ELECTRICITY_MULTI_REGISTER, OfgemConsumptionBasis.NIL),
    ELECTRICITY_MULTI_REGISTER_BENCHMARK(5, TariffType.ELECTRICITY_MULTI_REGISTER, OfgemConsumptionBasis.BENCHMARK),
    GAS_NIL(6, TariffType.GAS, OfgemConsumptionBasis.NIL),
    GAS_BENCHMARK(7, TariffType.GAS, OfgemConsumptionBasis.BENCHMARK),
    DUAL_FUEL_NIL(8, TariffType.DUAL_FUEL, OfgemConsumptionBasis.NIL),
    DUAL_FUEL_BENCHMARK(9, TariffType.DUAL_FUEL, OfgemConsumptionBasis.BENCHMARK);

    private final int columnIndex;
    private final TariffType tariffType;
    private final OfgemConsumptionBasis consumptionBasis;

    OfgemOutputColumn(int columnIndex, TariffType tariffType, OfgemConsumptionBasis consumptionBasis) {
        this.columnIndex = columnIndex;
        this.tariffType = tariffType;
        this.consumptionBasis = consumptionBasis;
    }

    /** @return zero-based worksheet column index */
    int columnIndex() {
        return columnIndex;
    }

    /** @return shared tariff classification */
    TariffType tariffType() {
        return tariffType;
    }

    /** @return provider-specific consumption basis */
    OfgemConsumptionBasis consumptionBasis() {
        return consumptionBasis;
    }
}
