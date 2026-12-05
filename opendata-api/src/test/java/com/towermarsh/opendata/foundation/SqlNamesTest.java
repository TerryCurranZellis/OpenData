/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/** Validates shared SQL Server identifier quoting. 
 *
 * @author Terry Curran
 * @since 4.3.0
 * @version 4.4.0
 */
class SqlNamesTest {

    /**
     * Verifies that the implementation quotes valid single and qualified names.
     */
    @Test
    void quotesValidSingleAndQualifiedNames() {
        assertEquals("[readings]", SqlNames.quoteQualifiedTable("readings"));
        assertEquals("[dbo].[readings]", SqlNames.quoteQualifiedTable("dbo.readings"));
    }

    /**
     * Verifies that the implementation rejects unsafe sql names.
     */
    @Test
    void rejectsUnsafeSqlNames() {
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quoteQualifiedTable("dbo.readings;DROP TABLE users"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quoteQualifiedTable("dbo..readings"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quoteQualifiedTable("[dbo].[readings]"));
    }
}
