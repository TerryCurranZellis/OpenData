/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.domain.energy;

/**
 * Energy tariff categories by fuel and electricity register arrangement.
 *
 * @author Terry Curran
 * @since 4.2.0
 * @version 4.6.0
 */
public enum TariffType {
    /** Electricity tariff with a single rate. */
    ELECTRICITY_SINGLE_RATE,
    /** Electricity tariff with multiple registers. */
    ELECTRICITY_MULTI_REGISTER,
    /** Gas-only tariff. */
    GAS,
    /** Combined electricity and gas tariff. */
    DUAL_FUEL;

    /**
     * Returns the existing persisted classification code.
     *
     * @return classification code
     * @since 4.5.0
     */
    public String code() {
        return name();
    }
}
