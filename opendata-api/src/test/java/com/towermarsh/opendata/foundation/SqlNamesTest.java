/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    /** Verifies the shared grammar at the maximum identifier length. */
    @Test
    void enforcesIdentifierLengthAndLeadingCharacter() {
        var maximum = "A".repeat(128);
        assertEquals("[" + maximum + "]", SqlNames.quote(maximum, "database"));
        assertTrue(SqlNames.isSafeIdentifier("_table", true));
        assertFalse(SqlNames.isSafeIdentifier("_table", false));
        assertFalse(SqlNames.isSafeIdentifier(null, true));
        assertFalse(SqlNames.isSafeIdentifier("", true));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quote("A".repeat(129), "database"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlNames.quote("1table", "table"));
    }

    /** Rejects malformed qualified identifiers and SQL metacharacters. */
    @Test
    void rejectsMalformedIdentifierComponents() {
        for (var name : java.util.List.of(".table", "dbo.", "dbo.table.extra",
                "dbo.[table]", "dbo.table--", "dbo.table/*x*/",
                "dbo.table;SELECT 1", "dbo.table name", "dbo.table'")) {
            assertThrows(IllegalArgumentException.class,
                    () -> SqlNames.quoteQualifiedTable(name));
        }
    }
}
