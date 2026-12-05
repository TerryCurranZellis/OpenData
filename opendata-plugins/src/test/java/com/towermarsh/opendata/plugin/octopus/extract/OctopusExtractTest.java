/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.extract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.database.UnavailableDatabaseResourceManager;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.octopus.initialise.OctopusConfiguration;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests Octopus statement discovery and dry-run database isolation.
 * @author Terry Curran
 * @version 4.4.0
 */
class OctopusExtractTest {

    @TempDir
    Path temporaryDirectory;

    /**
     * Verifies that the implementation parses statement date from expected filename.
     */
    @Test
    void parsesStatementDateFromExpectedFilename() {
        assertEquals(LocalDate.of(2026, 7, 31),
                OctopusExtract.statementDate(
                        Path.of("octopus-energy-statement-2026-07-31.pdf")));
    }

    /**
     * Verifies that the implementation rejects other pdf names.
     */
    @Test
    void rejectsOtherPdfNames() {
        assertThrows(IllegalArgumentException.class,
                () -> OctopusExtract.statementDate(
                        Path.of("statement-2026-07-31.pdf")));
    }

    /**
     * Verifies that the implementation dry run does not query processed file ledger.
     *
     * @throws Exception if dry run does not query processed file ledger fails
     */
    @Test
    void dryRunDoesNotQueryProcessedFileLedger() throws Exception {
        var context = new PluginExecutionContext(
                UUID.randomUUID(),
                new PluginDescriptor(
                        "octopus", "Octopus", "", "example.OctopusPlugin", true, 1),
                mock(PluginDefinition.class),
                new UnavailableDatabaseResourceManager(),
                Clock.systemUTC(),
                true);
        var configuration = new OctopusConfiguration(
                temporaryDirectory,
                temporaryDirectory.resolve("work"),
                temporaryDirectory.resolve("archive"));

        assertEquals(0, new OctopusExtract().extract(configuration, context).size());
    }
}
