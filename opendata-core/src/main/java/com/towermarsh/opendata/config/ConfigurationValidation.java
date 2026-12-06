/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ValidationRules;

/**
 * Adapts foundational validation to core configuration exception contracts.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
final class ConfigurationValidation {

    private ConfigurationValidation() {
        // Utility class.
    }

    /**
     * Requires trimmed non-blank configuration text.
     *
     * @param value candidate value
     * @param name field name
     * @return trimmed text
     */
    static String requireText(String value, String name) {
        try {
            return ValidationRules.requireText(value, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(name + " must not be blank.", exception);
        }
    }
}
