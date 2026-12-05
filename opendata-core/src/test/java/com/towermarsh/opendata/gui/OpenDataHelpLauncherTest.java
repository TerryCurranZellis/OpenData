/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests compiled Windows Help resolution without starting a JavaFX toolkit.
 * @author Terry Curran
 * @version 4.4.0
 */
class OpenDataHelpLauncherTest {

    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation recognises windows names case insensitively.
     */
    @Test
    void recognisesWindowsNamesCaseInsensitively() {
        assertTrue(OpenDataHelpLauncher.isWindows("Windows 11"));
        assertTrue(OpenDataHelpLauncher.isWindows("WINDOWS 10"));
        assertFalse(OpenDataHelpLauncher.isWindows("Linux"));
    }

    /**
     * Verifies that the implementation resolves packaged help directory before generated documentation.
     *
     * @throws IOException if resolves packaged help directory before generated documentation fails
     */
    @Test
    void resolvesPackagedHelpDirectoryBeforeGeneratedDocumentation() throws IOException {
        var packaged = temporaryDirectory
                .resolve("help")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        var generated = temporaryDirectory
                .resolve("docs")
                .resolve("build")
                .resolve("help")
                .resolve("TechnicalUserGuide")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        Files.createDirectories(packaged.getParent());
        Files.createDirectories(generated.getParent());
        Files.writeString(packaged, "packaged");
        Files.writeString(generated, "generated");

        assertEquals(packaged.toAbsolutePath().normalize(),
                OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory)).orElseThrow());
    }

    /**
     * Verifies that the implementation resolves generated help for source tree execution.
     *
     * @throws IOException if resolves generated help for source tree execution fails
     */
    @Test
    void resolvesGeneratedHelpForSourceTreeExecution() throws IOException {
        var generated = temporaryDirectory
                .resolve("docs")
                .resolve("build")
                .resolve("help")
                .resolve("TechnicalUserGuide")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        Files.createDirectories(generated.getParent());
        Files.writeString(generated, "generated");

        assertEquals(generated.toAbsolutePath().normalize(),
                OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory)).orElseThrow());
    }

    /**
     * Verifies that the implementation returns empty when compiled help is absent.
     */
    @Test
    void returnsEmptyWhenCompiledHelpIsAbsent() {
        assertTrue(OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory)).isEmpty());
    }
}
