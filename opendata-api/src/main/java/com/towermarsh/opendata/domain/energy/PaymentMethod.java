/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.domain.energy;

/**
 * Energy billing payment categories used by OpenData. OTHER is a residual
 * category, not a synonym for direct debit.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public enum PaymentMethod {
    /** Residual payment category; not a synonym for direct debit. */
    OTHER,
    /** Standard credit payment category. */
    STANDARD_CREDIT,
    /** Prepayment meter payment category. */
    PPM;

    /**
     * Returns the stable persisted payment category code.
     *
     * @return payment method code
     */
    public String code() {
        return name();
    }
}
