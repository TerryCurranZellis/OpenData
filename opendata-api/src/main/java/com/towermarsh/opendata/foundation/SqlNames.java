/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.util.regex.Pattern;

/**
 * Shared SQL Server identifier validation used by Core and Common.
 *
 * <p>Only unquoted, simple identifiers are accepted. Values are never
 * interpolated into SQL unless first validated and bracket-quoted.</p>
 *
 * @author Terry Curran
 * @since 4.3.0
 * @version 4.4.0
 */
public final class SqlNames {

    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /**
     * Creates a sql names instance.
     */
    private SqlNames() {
    }

    /**
     * Validates a single unquoted SQL Server identifier.
     *
     * @param value input identifier
     * @param name field name for diagnostics
     * @return validated identifier
     */
    public static String requireSafe(final String value, final String name) {
        var result = ValidationRules.requireText(value, name, 128);
        if (!SAFE_IDENTIFIER.matcher(result).matches()) {
            throw new IllegalArgumentException(name + " is not a safe SQL identifier: " + result);
        }
        return result;
    }

    /**
     * Returns one validated and bracket-quoted identifier.
     *
     * @param value unquoted identifier
     * @param name field name
     * @return bracket-quoted identifier
     */
    public static String quote(final String value, final String name) {
        return "[" + requireSafe(value, name) + "]";
    }

    /**
     * Creates a schema-qualified table identifier.
     *
     * @param schema schema name
     * @param table table name
     * @return bracket-quoted qualified name
     */
    public static String qualify(final String schema, final String table) {
        return quote(schema, "schema") + "." + quote(table, "table");
    }

    /**
     * Quotes a one- or two-part table name.
     *
     * @param tableName table name, optionally prefixed with a schema
     * @return safe SQL expression for the table name
     */
    public static String quoteQualifiedTable(final String tableName) {
        var parts = ValidationRules.requireText(tableName, "tableName").split("\\.", -1);
        return switch (parts.length) {
            case 1 -> quote(parts[0], "table");
            case 2 -> qualify(parts[0], parts[1]);
            default -> throw new IllegalArgumentException("tableName must contain at most one schema separator");
        };
    }
}
