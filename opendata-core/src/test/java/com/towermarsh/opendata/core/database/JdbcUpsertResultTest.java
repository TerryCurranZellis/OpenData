/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.database.JdbcUpsertResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Regression coverage for JdbcUpsertResult.
 *
 * @author Terry Curran
 * @version 4.5.1
 */
class JdbcUpsertResultTest {

    /**
     * Checks addition and overflow rejection.
     */
    @Test
    void checksArithmetic() {
        var result = new JdbcUpsertResult(2, 3);
        assertEquals(5L, result.processed());
        assertEquals(new JdbcUpsertResult(6, 8), result.plus(new JdbcUpsertResult(4, 5)));
        assertThrows(IllegalArgumentException.class, () -> new JdbcUpsertResult(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new JdbcUpsertResult(0, -1));
        assertThrows(ArithmeticException.class, () -> new JdbcUpsertResult(Long.MAX_VALUE, 1).processed());
        assertThrows(ArithmeticException.class, () -> new JdbcUpsertResult(Long.MAX_VALUE, 0)
                .plus(new JdbcUpsertResult(1, 0)));
    }
}
