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
 * @version 4.5.0
 */
public enum TariffType {
    ELECTRICITY_SINGLE_RATE,
    ELECTRICITY_MULTI_REGISTER,
    GAS,
    DUAL_FUEL
}
