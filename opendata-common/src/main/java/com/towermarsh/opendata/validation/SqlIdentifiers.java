/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.validation;

import com.towermarsh.opendata.foundation.SqlNames;


/**
 * Validates and quotes SQL Server identifiers supplied through configuration.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public final class SqlIdentifiers {

    /**
     * Creates a sql identifiers instance.
     */
    private SqlIdentifiers() {
        // Utility class.
    }

    /**
     * Validates one unquoted SQL identifier.
     *
     * @param value identifier value
     * @param name field name used in error messages
     * @return validated identifier
     */
    public static String requireSafe(final String value, final String name) {
        return SqlNames.requireSafe(value, name);
    }

    /**
     * Validates and quotes one SQL Server identifier.
     *
     * @param value identifier value
     * @param name field name used in error messages
     * @return bracket-quoted identifier
     */
    public static String quote(final String value, final String name) {
        return SqlNames.quote(value, name);
    }

    /**
     * Builds a validated SQL Server schema-qualified table name.
     *
     * @param schema schema name
     * @param table table name
     * @return qualified table name
     */
    public static String qualify(final String schema, final String table) {
        return SqlNames.qualify(schema, table);
    }
}
