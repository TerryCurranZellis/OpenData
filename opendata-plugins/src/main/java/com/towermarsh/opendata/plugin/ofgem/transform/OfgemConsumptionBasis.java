/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;

/**
 * Consumption bases represented by Ofgem Annex 9 value columns.
 *
 * @author Terry Curran
 * @since 4.2.0
 * @version 4.6.0
 */
public enum OfgemConsumptionBasis {
    /** Price-cap level at zero consumption. */
    NIL,
    /** Price-cap level at the published benchmark consumption. */
    BENCHMARK;

    /**
     * Returns the existing persisted classification code.
     * @return classification code
     * @since 4.5.0
     */
    public String code() {
        return name();
    }
}
