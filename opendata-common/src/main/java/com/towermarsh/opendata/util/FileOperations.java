/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.DigestInputStream;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Function;
import java.util.Objects;

/**
 * Shared filesystem listing, filename, digest and archive operations for plugin sources.
 *
 * @author Terry Curran
 * @version 4.5.0
 * @since 4.5.0
 */
public final class FileOperations {

    /**
     * Prevents instantiation.
     */
    private FileOperations() {
        // Utility class.
    }

    /**
     * Returns the terminal filename component for the supplied path.
     *
     * @param path source path
     * @return filename text
     */
    public static String fileName(Path path) {
        var fileName = Objects.requireNonNull(path, "path").getFileName();
        if (fileName == null) {
            throw new IllegalArgumentException("Path must include a file name: " + path);
        }
        return fileName.toString();
    }

    /**
     * Computes the SHA-256 digest for one file.
     *
     * @param path file to hash
     * @return lower-case hexadecimal digest
     * @throws IOException if the file cannot be read
     */
    public static String sha256(Path path) throws IOException {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var input = new DigestInputStream(Files.newInputStream(path), digest)) {
                input.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    /**
     * Lists regular source files in a stable provider-defined order.
     *
     * @param directory source directory
     * @param filter candidate selection rule
     * @param order processing order
     * @return unmodifiable list of matching paths
     * @throws IOException if the directory cannot be read
     * @since 4.4.0
     */
    public static List<Path> listFiles(
            Path directory,
            Predicate<? super Path> filter,
            Comparator<? super Path> order) throws IOException {
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).filter(filter).sorted(order).toList();
        }
    }

    /**
     * Counts regular files for diagnostic logging, returning -1 on an I/O
     * error.
     *
     * @param directory source directory
     * @return regular file count, or -1 if unavailable
     * @since 4.4.0
     */
    public static long countFiles(Path directory) {
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).count();
        } catch (IOException exception) {
            return -1;
        }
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
