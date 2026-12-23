/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.util.regex.Pattern;

/**
 * Shared SQL Server identifier validation shared by Core and provider implementations.
 *
 * <p>
 * Only unquoted, simple identifiers are accepted. Values are never interpolated
 * into SQL unless first validated and bracket-quoted.</p>
 *
 * @author Terry Curran
 * @since 4.3.0
 * @version 4.6.0
 */
public final class SqlNames {

    /** Pattern accepting simple ASCII SQL identifiers of at most 128 characters. */
    private static final Pattern SAFE_IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,127}");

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
    public static String requireSafe(String value, String name) {
        var result = DataValues.requireText(value, name, 128);
        if (!isSafeIdentifier(result, true)) {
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
    public static String quote(String value, String name) {
        return "[" + requireSafe(value, name) + "]";
    }

    /**
     * Creates a schema-qualified table identifier.
     *
     * @param schema schema name
     * @param table table name
     * @return bracket-quoted qualified name
     */
    public static String qualify(String schema, String table) {
        return quote(schema, "schema") + "." + quote(table, "table");
    }

    /**
     * Quotes a one- or two-part table name.
     *
     * @param tableName table name, optionally prefixed with a schema
     * @return safe SQL expression for the table name
     */
    public static String quoteQualifiedTable(String tableName) {
        var parts = DataValues.requireText(tableName, "tableName").split("\\.", -1);
        return switch (parts.length) {
            case 1 ->
                quote(parts[0], "table");
            case 2 ->
                qualify(parts[0], parts[1]);
            default ->
                throw new IllegalArgumentException("tableName must contain at most one schema separator");
        };
    }

    /**
     * Checks an already normalised identifier using the shared SQL grammar.
     *
     * @param value identifier text
     * @param allowLeadingUnderscore whether a leading underscore is permitted
     * @return whether the identifier is valid
     * @since 4.5.0
     */
    public static boolean isSafeIdentifier(String value, boolean allowLeadingUnderscore) {
        return value != null && SAFE_IDENTIFIER.matcher(value).matches()
                && (allowLeadingUnderscore || value.charAt(0) != '_');
    }
}
