/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.transform.model;

import java.util.Objects;
import com.towermarsh.opendata.foundation.ValidationRules;

/**
 * Shared text validation for Octopus billing records.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
final class BillingRecordValidation {
    private BillingRecordValidation() {
    }

    /**
     * Normalises a non-null billing field.
     *
     * @param value field value
     * @param fieldName field name
     * @param blankAllowed whether empty text is permitted
     * @return normalised text
     */
    static String normaliseText(String value, String fieldName, boolean blankAllowed) {
        var result = Objects.requireNonNull(value, fieldName).trim();
        return ValidationRules.require(result, text -> blankAllowed || !text.isBlank(),
                fieldName + " must not be blank");
    }
}
