/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;

import com.towermarsh.opendata.domain.energy.PaymentMethod;

/**
 * Workbook payment-method headings and their persisted database codes.
 *
 * <p>Declaration order determines the order in which sections are read.</p>
 *
 * @author Terry Curran
 * @since 4.2.0
 * @version 4.5.0
 */
public enum OfgemPaymentMethod {
    OTHER("Other Payment Method", PaymentMethod.OTHER),
    STANDARD_CREDIT("Standard Credit", PaymentMethod.STANDARD_CREDIT),
    PPM("PPM", PaymentMethod.PPM);

    private final String heading;
    private final PaymentMethod paymentMethod;

    /**
     * Creates a ofgem payment method instance.
     *
     * @param heading heading
     * @param paymentMethod shared payment category
     */
    OfgemPaymentMethod( String heading, PaymentMethod paymentMethod) {
        this.heading = heading;
        this.paymentMethod = paymentMethod;
    }

    /**
     * Returns the section heading in the Ofgem workbook.
     *
     * @return section heading
     */
    public String heading() {
        return heading;
    }

    /**
     * Returns the database payment-method code.
     *
     * @return persisted payment-method code
     */
    public String code() {
        return paymentMethod.code();
    }
}
