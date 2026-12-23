/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.load;

/**
 * Fixed SQL table families for statement and adjustment billing records.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public enum OctopusBillingTarget {
    /** Persistence target for ordinary electricity and gas statements. */
    STATEMENT("octopus.electric_data", "octopus.gas_data"),
    /** Persistence target for electricity and gas billing adjustments. */
    ADJUSTMENT("octopus.adjustment_electric_data", "octopus.adjustment_gas_data");

    /** Fixed qualified electricity billing table name. */
    private final String electricityTable;
    /** Fixed qualified gas billing table name. */
    private final String gasTable;

    /**
     * Associates the billing target with its fixed electricity and gas tables.
     *
     * @param electricityTable qualified electricity table name
     * @param gasTable qualified gas table name
     */
    OctopusBillingTarget(String electricityTable, String gasTable) {
        this.electricityTable = electricityTable;
        this.gasTable = gasTable;
    }

    /**
     * Returns the qualified electricity table name for this target.
     *
     * @return fixed electricity table name
     */
    public String electricityTable() {
        return electricityTable;
    }

    /**
     * Returns the qualified gas table name for this target.
     *
     * @return fixed gas table name
     */
    public String gasTable() {
        return gasTable;
    }
}
