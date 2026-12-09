/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Shared post-commit source-file archiving. The caller determines whether
 * a write-mode load has completed and handles archive failures separately
 * from database transaction failures.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class FileArchives {

    private FileArchives() {
    }

    /**
     * Moves completed sources in input order, preserving their filenames
     * and replacing existing archive copies. Stops at the first failure.
     * Empty batches do not create directories.
     *
     * @param <T> provider source type
     * @param directory destination directory
     * @param sources completed source records
     * @param sourcePath accessor for the original path
     * @param fileName accessor for the archive filename
     * @throws IOException if archiving fails or a filename is unsafe
     */
    public static <T> void moveAll(Path directory, List<T> sources,
            Function<? super T, ? extends Path> sourcePath,
            Function<? super T, String> fileName) throws IOException {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(sourcePath, "sourcePath");
        Objects.requireNonNull(fileName, "fileName");
        if (sources.isEmpty()) {
            return;
        }
        Files.createDirectories(directory);
        for (var source : sources) {
            var name = fileName.apply(source);
            if (name == null || name.isBlank() || ".".equals(name) || "..".equals(name)
                    || name.contains("/") || name.contains("\\")) {
                throw new IOException("Archive filename must be a single file name.");
            }
            var relative = Path.of(name);
            if (relative.getRoot() != null || relative.getNameCount() != 1) {
                throw new IOException("Archive filename must be a single file name.");
            }
            Files.move(sourcePath.apply(source), directory.resolve(relative), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
