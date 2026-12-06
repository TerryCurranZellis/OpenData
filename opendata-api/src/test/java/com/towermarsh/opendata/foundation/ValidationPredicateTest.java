/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Tests predicate-based foundational validation.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ValidationPredicateTest {

    /** Verifies validation does not normalise the original value. */
    @Test
    void preservesOriginalValue() {
        var value = new StringBuilder(" text ");
        assertSame(value, ValidationRules.require(value, text -> text.length() > 0, "invalid"));
        assertEquals("text", ValidationRules.requireText(" text ", "name"));
    }

    /** Verifies invalid values and null predicates are distinguished. */
    @Test
    void rejectsInvalidValues() {
        assertEquals("invalid", assertThrows(IllegalArgumentException.class,
                () -> ValidationRules.require("", text -> !text.isBlank(), "invalid")).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> ValidationRules.require(null, value -> true, "invalid"));
        assertThrows(NullPointerException.class,
                () -> ValidationRules.require("text", null, "invalid"));
        assertEquals("name must not be blank", assertThrows(IllegalArgumentException.class,
                () -> ValidationRules.requireText(" ", "name")).getMessage());
    }
}
