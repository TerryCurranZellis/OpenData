/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Immutable header-based CSV parser settings.
 *
 * @param charset explicit source character set; a conflicting BOM is rejected
 * @param delimiter field delimiter
 * @param trim whether field values are trimmed
 * @param ignoreEmptyLines whether empty lines are ignored
 * @param ignoreSurroundingSpaces whether spaces around unquoted fields are
 * ignored
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
public record CsvParserOptions(
        Charset charset,
        char delimiter,
        boolean trim,
        boolean ignoreEmptyLines,
        boolean ignoreSurroundingSpaces) {

    /**
     * Validates the source dialect.
     */
    public CsvParserOptions {
        Objects.requireNonNull(charset, "charset");
        if (delimiter == '\r' || delimiter == '\n' || delimiter == '\0') {
            throw new IllegalArgumentException("Invalid CSV delimiter");
        }
    }

    /**
     * Creates settings with the original framework whitespace policy.
     *
     * @param charset source character set
     * @param delimiter field delimiter
     * @param trim whether field values are trimmed
     * @param ignoreEmptyLines whether empty lines are ignored
     */
    public CsvParserOptions(Charset charset, char delimiter, boolean trim, boolean ignoreEmptyLines) {
        this(charset, delimiter, trim, ignoreEmptyLines, false);
    }

    /**
     * Returns the default framework CSV dialect.
     *
     * @return UTF-8 comma-separated settings
     */
    public static CsvParserOptions defaults() {
        return new CsvParserOptions(StandardCharsets.UTF_8, ',', true, true);
    }
}
