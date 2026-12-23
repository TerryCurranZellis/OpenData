/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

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
 * @version 4.6.0
 */
class FileOperationsArchiveTest {

    /** Isolated temporary filesystem for source and archive fixtures. */
    @TempDir
    Path directory;

    /** Checks completed files are moved and existing archive copies replaced. */
    @Test
    void movesCompletedFiles() throws IOException {
        var archive = Files.createDirectory(directory.resolve("archive"));
        Files.writeString(archive.resolve("first.pdf"), "old");
        var first = Files.writeString(directory.resolve("first.pdf"), "new");
        var second = Files.writeString(directory.resolve("second.pdf"), "second");
        FileOperations.moveAll(archive, List.of(first, second), path -> path, FileOperations::fileName);
        assertEquals("new", Files.readString(archive.resolve("first.pdf")));
        assertEquals("second", Files.readString(archive.resolve("second.pdf")));
        assertFalse(Files.exists(first));
        assertFalse(Files.exists(second));
    }

    /** Checks an empty batch leaves the filesystem unchanged. */
    @Test
    void skipsEmptyBatch() throws IOException {
        var archive = directory.resolve("archive");
        FileOperations.moveAll(archive, List.<Path>of(), path -> path, FileOperations::fileName);
        assertFalse(Files.exists(archive));
    }

    /** Checks filenames cannot escape the archive directory. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnsafeArchiveNames() throws IOException {
        var source = Files.writeString(directory.resolve("source.pdf"), "source");
        for (var name : List.of("../outside.pdf", "..\\outside.pdf", "..", "/outside.pdf")) {
            assertThrows(IOException.class, () -> FileOperations.moveAll(
                    directory.resolve("archive"), List.of(source), path -> path, path -> name));
            assertTrue(Files.exists(source));
        }
        assertFalse(Files.exists(directory.resolve("outside.pdf")));
    }
    /** Checks publication preserves a pre-existing file unless replacement is enabled. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void publishesCompletedPaths() throws IOException {
        var staging = Files.writeString(directory.resolve("staging.part"), "new");
        var target = Files.writeString(directory.resolve("final.txt"), "old");
        assertThrows(IOException.class, () -> FileOperations.moveCompleted(staging, target, false));
        assertEquals("old", Files.readString(target));
        assertTrue(Files.exists(staging));
        FileOperations.moveCompleted(staging, target, true);
        assertFalse(Files.exists(staging));
        assertEquals("new", Files.readString(target));
    }

    /** Checks deletion is limited to the supplied staging tree. */
    @Test
    void deletesOnlyStagingTree() throws IOException {
        var staging = Files.createDirectories(directory.resolve("staging/nested"));
        Files.writeString(staging.resolve("data.txt"), "data");
        var retained = Files.writeString(directory.resolve("retained.txt"), "keep");
        FileOperations.deleteTree(staging.getParent());
        assertFalse(Files.exists(staging.getParent()));
        assertEquals("keep", Files.readString(retained));
    }
}
