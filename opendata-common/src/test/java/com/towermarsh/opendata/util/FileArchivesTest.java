/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests shared source-file archiving.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class FileArchivesTest {

    @TempDir
    Path directory;

    /** Checks completed files are moved and existing archive copies replaced. */
    @Test
    void movesCompletedFiles() throws IOException {
        var archive = Files.createDirectory(directory.resolve("archive"));
        Files.writeString(archive.resolve("first.pdf"), "old");
        var first = Files.writeString(directory.resolve("first.pdf"), "new");
        var second = Files.writeString(directory.resolve("second.pdf"), "second");
        FileArchives.moveAll(archive, List.of(first, second), path -> path, PathDigestSupport::fileName);
        assertEquals("new", Files.readString(archive.resolve("first.pdf")));
        assertEquals("second", Files.readString(archive.resolve("second.pdf")));
        assertFalse(Files.exists(first));
        assertFalse(Files.exists(second));
    }

    /** Checks an empty batch leaves the filesystem unchanged. */
    @Test
    void skipsEmptyBatch() throws IOException {
        var archive = directory.resolve("archive");
        FileArchives.moveAll(archive, List.<Path>of(), path -> path, PathDigestSupport::fileName);
        assertFalse(Files.exists(archive));
    }

    /** Checks filenames cannot escape the archive directory. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnsafeArchiveNames() throws IOException {
        var source = Files.writeString(directory.resolve("source.pdf"), "source");
        for (var name : List.of("../outside.pdf", "..\\outside.pdf", "..", "/outside.pdf")) {
            assertThrows(IOException.class, () -> FileArchives.moveAll(
                    directory.resolve("archive"), List.of(source), path -> path, path -> name));
            assertTrue(Files.exists(source));
        }
        assertFalse(Files.exists(directory.resolve("outside.pdf")));
    }
}
