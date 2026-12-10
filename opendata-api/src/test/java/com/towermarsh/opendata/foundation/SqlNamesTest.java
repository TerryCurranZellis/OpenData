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
 * @version 4.5.0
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
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnsafeSqlNames() {
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quoteQualifiedTable("dbo.readings;DROP TABLE users"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quoteQualifiedTable("dbo..readings"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quoteQualifiedTable("[dbo].[readings]"));
    }

    /** Verifies the operations formerly exposed by the Common facade. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesAndQuotesSingleIdentifiers() {
        assertEquals("table_1", SqlNames.requireSafe(" table_1 ", "table"));
        assertEquals("[table_1]", SqlNames.quote("table_1", "table"));
        assertEquals("[dbo].[table_1]", SqlNames.qualify("dbo", "table_1"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.requireSafe("table;drop", "table"));
    }
}
