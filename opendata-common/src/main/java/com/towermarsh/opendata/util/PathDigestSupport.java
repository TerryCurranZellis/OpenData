/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Predicate;
import java.util.Objects;

/**
 * Shared filename and SHA-256 helpers for filesystem-backed plugin sources.
 *
 * @author Terry Curran
 * @version 4.4.0
 * @since 3.3.0
 */
public class PathDigestSupport {

    /**
     * Creates a path digest support instance.
     */
    private PathDigestSupport() {
        // Utility class.
    }

    /**
     * Returns the terminal filename component for the supplied path.
     *
     * @param path source path
     * @return filename text
     */
    public static String fileName(final Path path) {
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
    public static String sha256(final Path path) throws IOException {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(path)) {
                var buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) >= 0) {
                    if (count > 0) {
                        digest.update(buffer, 0, count);
                    }
                }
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
    public static List<Path> listFiles(final Path directory, final Predicate<? super Path> filter,
            final Comparator<? super Path> order) throws IOException {
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).filter(filter).sorted(order).toList();
        }
    }

    /**
     * Counts regular files for diagnostic logging, returning -1 on an I/O error.
     *
     * @param directory source directory
     * @return regular file count, or -1 if unavailable
     * @since 4.4.0
     */
    public static long countFiles(final Path directory) {
        try (var files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).count();
        } catch (IOException exception) {
            return -1;
        }
    }
}
