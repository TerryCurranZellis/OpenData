/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Library-independent parsing contracts and detached data views.
 * <ul>
 * <li>{@link DataRow} &mdash; Header-aware row used for CSV and Excel.</li>
 * <li>{@link CsvParserService} and {@link CsvParserOptions} &mdash; Typed CSV parsing with an explicit charset and compatible BOM handling.</li>
 * <li>{@link ExcelParserService}, {@link ExcelParserOptions} and {@link ExcelSheet}
 * &mdash; Typed workbook parsing and scoped worksheet extraction with separate display and numeric views.</li>
 * <li>{@link JsonParserService} and {@link JsonValue} &mdash; Typed and dynamic JSON decoding with a strict UTF-8 file contract.</li>
 * <li>{@link PdfTextExtractorService} &mdash; Generic PDF-to-text conversion, not layout interpretation.</li>
 * </ul>
 * Implementations and their third-party libraries belong to Core. Provider mapping and validation
 * remain in Plugins. Services are supplied by the run-scoped plugin execution context.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.parsing;
