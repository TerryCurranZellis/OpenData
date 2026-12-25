/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import com.towermarsh.opendata.foundation.FileOperations;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Result of a NESO extract step: downloaded CSV files inside a working
 * directory.
 *
 * @param workingDirectory temporary directory holding the downloads
 * @param resources downloaded resources
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record NesoExtraction(
        Path workingDirectory,
        List<NesoResource> resources) {

    /** Logger reporting unsuccessful working-directory cleanup. */
    private static final Logger LOGGER = Logger.getLogger(NesoExtraction.class.getName());

    /**
     * Validates the extraction.
     */
    public NesoExtraction {
        Objects.requireNonNull(workingDirectory, "workingDirectory");
        resources = List.copyOf(Objects.requireNonNull(resources, "resources"));
    }

    /**
     * Empty extraction used before the extract step has run.
     *
     * @return empty extraction without owned working files
     */
    public static NesoExtraction empty() {
        return new NesoExtraction(Path.of("."), List.of());
    }

    /**
     * Deletes the working directory and its files if it was created by an
     * extract step.
     */
    public void cleanUp() {
        if (resources.isEmpty() && !Files.isDirectory(workingDirectory)) {
            return;
        }
        if (".".equals(workingDirectory.toString())) {
            return;
        }
        try {
            FileOperations.deleteTree(workingDirectory);
        } catch (IOException | UncheckedIOException exception) {
            LOGGER.log(Level.WARNING,
                    "Unable to remove NESO working directory " + workingDirectory, exception);
        }
    }
}
