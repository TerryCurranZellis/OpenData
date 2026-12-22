/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Read-only worksheet view scoped to an ExcelParserService callback. All row
 * and column indexes are zero-based. Missing cells return empty text. The view
 * must not be retained after the callback returns.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.6.0
 */
public interface ExcelSheet {

    /**
     * Returns the name of the current worksheet.
     *
     * @return worksheet name
     */
    String name();

    /**
     * Returns the inclusive index of the last worksheet row.
     *
     * @return last row index
     */
    int lastRowIndex();

    /**
     * Tests whether the row exists, including explicitly created empty rows.
     *
     * @param rowIndex zero-based row index
     * @return true if the row exists
     */
    boolean hasRow(int rowIndex);

    /**
     * Returns the number of columns up to the last defined cell.
     *
     * @param rowIndex zero-based row index
     * @return column count, or zero for a missing or empty row
     */
    int columnCount(int rowIndex);

    /**
     * Reads formatted cell text using the configured formula policy.
     *
     * @param rowIndex zero-based row index
     * @param columnIndex zero-based column index
     * @return formatted text, or empty text for a missing cell
     */
    String text(int rowIndex, int columnIndex);

    /**
     * Reads the unformatted numeric cell value under the same formula policy
     * as {@link #text(int, int)}. Excel numeric values may already be binary
     * floating point; this is a diagnostic decimal representation, not a
     * guarantee of original source precision. Missing, non-numeric and
     * unsupported values return an empty optional. Text is not coerced.
     * The default supports existing worksheet adapters that expose text only.
     *
     * @param rowIndex zero-based row index
     * @param columnIndex zero-based column index
     * @return unformatted numeric representation, if available
     * @since 4.6.0
     */
    default Optional<BigDecimal> numericValue(int rowIndex, int columnIndex) {
        return Optional.empty();
    }

    /**
     * Returns the spreadsheet coordinate for source lineage.
     *
     * @param rowIndex zero-based row index
     * @param columnIndex zero-based column index
     * @return A1-style cell address
     */
    String cellAddress(int rowIndex, int columnIndex);
}
