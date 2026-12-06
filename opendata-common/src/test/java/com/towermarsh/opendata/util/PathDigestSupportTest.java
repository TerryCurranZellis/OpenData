/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/**
 * Tests shared filesystem digest helpers.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class PathDigestSupportTest {

    /**
     * Verifies that the implementation returns file name and sha256.
     *
     * @throws IOException if returns file name and sha256 fails
     */
    @Test
    void returnsFileNameAndSha256() throws IOException {
        var file = Files.createTempFile("opendata-path-digest", ".txt");
        Files.writeString(file, "OpenData", StandardCharsets.UTF_8);

        try {
            assertEquals(file.getFileName().toString(), PathDigestSupport.fileName(file));
            assertEquals("a8b2c2298c7ef738d13822d92c4849171d190f23bc783af017fa5d1915b36977",
                    PathDigestSupport.sha256(file));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * Verifies directory filtering excludes directories and retains the specified order.
     *
     * @throws IOException when fixture creation fails
     */
    @Test
    void listsAndCountsRegularFiles(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws IOException {
        var first = Files.writeString(directory.resolve("a.pdf"), "a");
        var second = Files.writeString(directory.resolve("b.pdf"), "b");
        Files.writeString(directory.resolve("ignored.txt"), "c");
        Files.createDirectory(directory.resolve("sub.pdf"));
        assertEquals(java.util.List.of(first, second), PathDigestSupport.listFiles(directory,
                path -> path.toString().endsWith(".pdf"), java.util.Comparator.naturalOrder()));
        assertEquals(3, PathDigestSupport.countFiles(directory));
    }

    /** Verifies standard digest streaming handles empty and multi-buffer files. */
    @Test
    void hashesEmptyAndLargeFiles(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory)
            throws Exception {
        var file = directory.resolve("data.bin");
        Files.write(file, new byte[0]);
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                PathDigestSupport.sha256(file));
        var data = new byte[32769];
        new java.util.Random(42).nextBytes(data);
        Files.write(file, data);
        assertEquals(java.util.HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256").digest(data)),
                PathDigestSupport.sha256(file));
    }
}
