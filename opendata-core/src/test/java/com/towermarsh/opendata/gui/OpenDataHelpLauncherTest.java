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

/**
 * Tests compiled Windows Help resolution without starting a JavaFX toolkit.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class OpenDataHelpLauncherTest {

    /** Temporary directory for isolated help-launcher filesystem fixtures. */
    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation recognises windows names case
     * insensitively.
     */
    @Test
    void recognisesWindowsNamesCaseInsensitively() {
        assertTrue(OpenDataHelpLauncher.isWindows("Windows 11"));
        assertTrue(OpenDataHelpLauncher.isWindows("WINDOWS 10"));
        assertFalse(OpenDataHelpLauncher.isWindows("Linux"));
    }

    /**
     * Verifies that the implementation resolves packaged help directory before
     * generated documentation.
     *
     * @throws IOException if resolves packaged help directory before generated
     * documentation fails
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
                .resolve("UserGuide")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        Files.createDirectories(packaged.getParent());
        Files.createDirectories(generated.getParent());
        Files.writeString(packaged, "packaged");
        Files.writeString(generated, "generated");

        assertEquals(packaged.toAbsolutePath().normalize(),
                OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory)).orElseThrow());
    }

    /**
     * Verifies that the implementation resolves generated help for source tree
     * execution.
     *
     * @throws IOException if resolves generated help for source tree execution
     * fails
     */
    @Test
    void resolvesGeneratedHelpForSourceTreeExecution() throws IOException {
        var generated = temporaryDirectory
                .resolve("docs")
                .resolve("build")
                .resolve("help")
                .resolve("UserGuide")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        Files.createDirectories(generated.getParent());
        Files.writeString(generated, "generated");

        assertEquals(generated.toAbsolutePath().normalize(),
                OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory)).orElseThrow());
    }

    /**
     * Verifies the published CHM is found from a nested launcher module.
     *
     * @throws IOException if the test fixture cannot be created
     */
    @Test
    void resolvesPublishedHelpFromNestedModule() throws IOException {
        var manifest = temporaryDirectory.resolve("docs/manifests/UserGuide.json");
        var generated = temporaryDirectory.resolve("docs/build")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        var launcher = temporaryDirectory.resolve("opendata-launcher/target/classes");
        Files.createDirectories(manifest.getParent());
        Files.writeString(manifest, "{}");
        Files.createDirectories(generated.getParent());
        Files.writeString(generated, "generated");
        Files.createDirectories(launcher);

        assertEquals(generated.toAbsolutePath().normalize(),
                OpenDataHelpLauncher.locateHelpFile(List.of(launcher)).orElseThrow());
    }

    /**
     * Verifies installed Help takes precedence across candidate roots.
     *
     * @throws IOException if the test fixture cannot be created
     */
    @Test
    void prefersInstalledHelpAcrossRoots() throws IOException {
        var generated = temporaryDirectory.resolve("docs/build")
                .resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        var app = temporaryDirectory.resolve("installed/app");
        var installed = app.resolve("help").resolve(OpenDataHelpLauncher.HELP_FILE_NAME);
        Files.createDirectories(generated.getParent());
        Files.createDirectories(installed.getParent());
        Files.writeString(generated, "generated");
        Files.writeString(installed, "installed");

        assertEquals(installed.toAbsolutePath().normalize(),
                OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory, app)).orElseThrow());
    }

    /**
     * Verifies that the implementation returns empty when compiled help is
     * absent.
     */
    @Test
    void returnsEmptyWhenCompiledHelpIsAbsent() {
        assertTrue(OpenDataHelpLauncher.locateHelpFile(List.of(temporaryDirectory)).isEmpty());
    }
}
