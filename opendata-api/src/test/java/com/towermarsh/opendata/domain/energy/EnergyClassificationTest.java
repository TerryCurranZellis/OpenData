/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.domain.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 * Guards persisted energy classification codes.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class EnergyClassificationTest {

    /** Verifies existing payment codes. */
    @Test
    void preservesPaymentCodes() {
        assertEquals("OTHER", PaymentMethod.OTHER.code());
        assertEquals("STANDARD_CREDIT", PaymentMethod.STANDARD_CREDIT.code());
        assertEquals("PPM", PaymentMethod.PPM.code());
    }

    /** Verifies existing tariff codes. */
    @Test
    void preservesTariffCodes() {
        assertEquals("ELECTRICITY_SINGLE_RATE", TariffType.ELECTRICITY_SINGLE_RATE.name());
        assertEquals("ELECTRICITY_MULTI_REGISTER", TariffType.ELECTRICITY_MULTI_REGISTER.name());
        assertEquals("GAS", TariffType.GAS.name());
        assertEquals("DUAL_FUEL", TariffType.DUAL_FUEL.name());
    }
}
