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
 * @version 4.5.0
 */
public enum OctopusBillingTarget {
    STATEMENT("octopus.electric_data", "octopus.gas_data"),
    ADJUSTMENT("octopus.adjustment_electric_data", "octopus.adjustment_gas_data");

    private final String electricityTable;
    private final String gasTable;

    OctopusBillingTarget(String electricityTable, String gasTable) {
        this.electricityTable = electricityTable;
        this.gasTable = gasTable;
    }

    /**
     * @return fixed electricity table name
     */
    public String electricityTable() {
        return electricityTable;
    }

    /**
     * @return fixed gas table name
     */
    public String gasTable() {
        return gasTable;
    }
}
