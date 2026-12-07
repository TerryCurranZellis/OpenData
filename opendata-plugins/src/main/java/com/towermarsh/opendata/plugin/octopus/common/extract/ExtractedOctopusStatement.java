/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.common.extract;

import java.nio.file.Path;
import com.towermarsh.opendata.foundation.ValidationRules;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable content and provenance for one extracted Octopus statement.
 *
 * @param path path to file location
 * @param fileName name of the file
 * @param statementDate date of this statement (taken from filename)
 * @param sha256 file hash
 * @param sizeBytes size of the file in bytes
 * @param text text extracted from the file
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public record ExtractedOctopusStatement(
        Path path,
        String fileName,
        LocalDate statementDate,
        String sha256,
        long sizeBytes,
        String text) {

    /**
     * Load the record
     *
     * @param path path to file location
     * @param fileName name of the file
     * @param statementDate date of this statement (taken from filename)
     * @param sha256 file hash
     * @param sizeBytes size of the file in bytes
     * @param text text extracted from the file
     */
    public ExtractedOctopusStatement {
        Objects.requireNonNull(path, "path");
        fileName = requireText(fileName, "fileName");
        Objects.requireNonNull(statementDate, "statementDate");
        sha256 = requireText(sha256, "sha256");
        text = Objects.requireNonNull(text, "text");
        ValidationRules.require(sizeBytes, size -> size >= 0, "sizeBytes must not be negative");
    }

    /**
     * Confirm that a string is not empty
     * @param value string to check
     * @param name name of string
     * @return a valid string
     */
    private static String requireText( String value, String name) {
        return ValidationRules.require(Objects.requireNonNull(value, name).trim(),
                text -> !text.isEmpty(), name + " must not be blank");
    }
}
