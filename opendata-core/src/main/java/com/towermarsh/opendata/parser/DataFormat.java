/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parser;

import com.towermarsh.opendata.foundation.FileOperations;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * Tabular and structured file formats understood by the parser factory.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public enum DataFormat {

    /**
     * .csv
     */
    CSV,
    /**
     * .xls, or .xlsx
     */
    EXCEL,
    /**
     * .json file
     */
    JSON,
    /*
    .pdf
     */
    /**
     * Portable Document Format source file.
     */
    PDF;

    /**
     * Determines a format from a filename extension.
     *
     * @param file source file
     * @return detected format
     */
    public static DataFormat fromPath(Path file) {
        Objects.requireNonNull(file, "file");
        var name = FileOperations.fileName(file).toLowerCase(Locale.ROOT);
        var index = name.lastIndexOf('.');
        var extension = index >= 0 ? name.substring(index) : "";
        return switch (extension) {
            case ".csv" ->
                CSV;
            case ".xls", ".xlsx" ->
                EXCEL;
            case ".json" ->
                JSON;
            default ->
                throw new IllegalArgumentException(
                        "Unsupported data file format: " + file);
        };
    }
}
