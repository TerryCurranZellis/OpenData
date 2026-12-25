/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests discovery of GUI-registerable plugin properties files.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class PluginConfigurationDirectoryScannerTest {

    /** Isolated directory tree containing candidate plugin definition files. */
    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation finds properties and ignores index and
     * other files.
     *
     * @throws IOException if finds properties and ignores index and other files
     * fails
     */
    @Test
    void findsPropertiesAndIgnoresIndexAndOtherFiles() throws IOException {
        var first = Files.createDirectories(temporaryDirectory.resolve("config/plugins"));
        var second = Files.createDirectories(temporaryDirectory.resolve("source/plugins"));
        Files.writeString(first.resolve("zeta.properties"), "plugin.id=zeta");
        Files.writeString(first.resolve("index.properties"), "plugins=zeta");
        Files.writeString(first.resolve("notes.txt"), "ignore");
        Files.writeString(second.resolve("alpha.properties"), "plugin.id=alpha");

        var scanner = new PluginConfigurationDirectoryScanner(List.of(first, second));

        assertEquals(
                List.of(
                        first.resolve("zeta.properties").toAbsolutePath().normalize(),
                        second.resolve("alpha.properties").toAbsolutePath().normalize()),
                scanner.scan());
    }

    /**
     * Verifies that the implementation missing directories produce empty
     * result.
     */
    @Test
    void missingDirectoriesProduceEmptyResult() {
        var scanner = new PluginConfigurationDirectoryScanner(
                List.of(temporaryDirectory.resolve("missing")));

        assertEquals(List.of(), scanner.scan());
    }
}
