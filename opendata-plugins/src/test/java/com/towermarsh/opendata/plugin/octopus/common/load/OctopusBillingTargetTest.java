/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.load;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * Guards isolation between ordinary and adjustment billing tables.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class OctopusBillingTargetTest {

    /** Verifies the four fixed destinations. */
    @Test
    void preservesTableFamilies() {
        assertEquals("octopus.electric_data", OctopusBillingTarget.STATEMENT.electricityTable());
        assertEquals("octopus.gas_data", OctopusBillingTarget.STATEMENT.gasTable());
        assertEquals("octopus.adjustment_electric_data", OctopusBillingTarget.ADJUSTMENT.electricityTable());
        assertEquals("octopus.adjustment_gas_data", OctopusBillingTarget.ADJUSTMENT.gasTable());
    }
}
