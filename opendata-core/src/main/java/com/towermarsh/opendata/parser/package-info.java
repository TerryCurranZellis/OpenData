/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Framework data parsers and parser configuration options. Text sources use
 * strict charset decoding; Excel and PDF remain native binary formats.
 *
 * <h2>Classes</h2>
 * <ul>
 * <li>{@link CsvDataParser} &mdash; Apache Commons CSV implementation of {@link DataParser} using both typed service and map-based contracts.</li>
 * <li>{@link DataParserFactory} &mdash; Creates the framework parser appropriate to a downloaded file.</li>
 * <li>{@link ExcelDataParser} &mdash; Excel workbook parser with formatted text and unformatted numeric access.</li>
 * <li>{@link UnicodeJsonParser} &mdash; Validates decoded JSON text during token advancement.</li>
 * <li>{@link JsonDataParser} &mdash; Strict UTF-8 parser for JSON datasets with decoded Unicode validation.</li>
 * <li>{@link PdfBoxTextExtractor} &mdash; Generic PDF text extraction.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link com.towermarsh.opendata.parsing.CsvParserOptions} &mdash; Immutable CSV parser settings.</li>
 * <li>{@link com.towermarsh.opendata.parsing.ExcelParserOptions} &mdash; Immutable Excel parser settings.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link DataParser} &mdash; Core compatibility adapter for generic map-based ingestion; provider-facing typed contracts reside in API.</li>
 * </ul>
 *
 * <h2>Enums</h2>
 * <ul>
 * <li>{@link DataFormat} &mdash; Tabular and structured file formats understood by the parser factory.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.6.0
 */
package com.towermarsh.opendata.parser;
