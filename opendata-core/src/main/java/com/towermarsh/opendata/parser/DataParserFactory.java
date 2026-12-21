/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.towermarsh.opendata.exception.ImportException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Creates the framework parser appropriate to a downloaded file.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public final class DataParserFactory {

    private static final Logger logger = Logger.getLogger(DataParserFactory.class.getName());

    /**
     * Prevents instantiation of this utility class.
     */
    private DataParserFactory() {
    }

    /**
     * Creates a parser using default format settings.
     *
     * @param file downloaded file
     * @return matching parser
     * @throws ImportException if the extension is unsupported
     */
    public static DataParser<Map<String, String>> forFile(Path file) throws ImportException {
        Objects.requireNonNull(file, "file");
        try {
            return switch (DataFormat.fromPath(file)) {
                case CSV ->
                    new CsvDataParser();
                case EXCEL ->
                    new ExcelDataParser();
                case JSON ->
                    new JsonDataParser();
                default ->
                    throw new IllegalStateException("Unexpected value: " + (DataFormat.fromPath(file)));
            };
        } catch (IllegalArgumentException ex) {
            throw new ImportException(ex.getMessage(), ex);
        }
    }
}
