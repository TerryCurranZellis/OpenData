/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Tests the Common SQL identifier compatibility facade.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class SqlIdentifiersTest {

    /** Verifies the facade preserves API identifier validation. */
    @Test
    void delegatesToSqlNames() {
        assertEquals("table_1", SqlIdentifiers.requireSafe(" table_1 ", "table"));
        assertEquals("[table_1]", SqlIdentifiers.quote("table_1", "table"));
        assertEquals("[dbo].[table_1]", SqlIdentifiers.qualify("dbo", "table_1"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlIdentifiers.requireSafe("table;drop", "table"));
    }
}
