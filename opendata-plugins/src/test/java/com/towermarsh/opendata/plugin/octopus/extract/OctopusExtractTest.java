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
import com.towermarsh.opendata.plugin.octopus.OctopusConfiguration;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;
import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.ExcelParserService;
import com.towermarsh.opendata.parsing.JsonParserService;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HtmlDiscoveryService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests Octopus statement discovery and dry-run database isolation.
 * @author Terry Curran
 * @version 4.6.0
 */
class OctopusExtractTest {

    /** Temporary directory for statement discovery and extraction fixtures. */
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
    /** Verifies statement extraction delegates to the injected service exactly once. */
    @Test
    void readsSelectedStatementThroughService() throws Exception {
        var path = Files.writeString(temporaryDirectory.resolve("octopus-energy-statement-2026-07-31.pdf"), "fixture");
        Files.writeString(temporaryDirectory.resolve("other.pdf"), "ignored");
        var calls = new AtomicInteger();
        var context = new PluginExecutionContext(UUID.randomUUID(),
                new PluginDescriptor("octopus", "Octopus", "", "example.OctopusPlugin", true, 1),
                mock(PluginDefinition.class), new UnavailableDatabaseResourceManager(), Clock.systemUTC(), true,
                CsvParserService.unavailable(), ExcelParserService.unavailable(), JsonParserService.unavailable(),
                HttpTransport.unavailable(), HtmlDiscoveryService.unavailable(), file -> {
                    assertEquals(path, file);
                    calls.incrementAndGet();
                    return "statement text";
                });
        var configuration = new OctopusConfiguration(temporaryDirectory, temporaryDirectory.resolve("work"),
                temporaryDirectory.resolve("archive"));
        var results = new OctopusExtract().extract(configuration, context);
        assertEquals(1, calls.get());
        assertEquals(1, results.size());
        assertEquals("statement text", results.getFirst().text());
        assertEquals(LocalDate.of(2026, 7, 31), results.getFirst().statementDate());
    }
}
