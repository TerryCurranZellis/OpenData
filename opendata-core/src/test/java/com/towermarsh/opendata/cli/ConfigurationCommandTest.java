/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.cli;

import com.towermarsh.opendata.app.ExecutionStatus;
import com.towermarsh.opendata.app.OpenDataApplication;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.nio.file.Files;
import org.junit.jupiter.api.io.TempDir;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the ADR-0070 configuration CLI contract.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
class ConfigurationCommandTest {

    /** Command-line parser exercised by the configuration command tests. */
    private final CommandLineArgumentsProcessor processor = new CommandLineArgumentsProcessor();

    /**
     * Checks all six commands remain distinct from plugin execution.
     */
    @Test
    void acceptsConfigurationCommands() {
        for (var command : PluginCommand.values()) {
            if (!command.configurationManagement()) {
                continue;
            }
            var tokens = switch (command) {
                case IMPORT_CONFIG ->
                    new String[]{"--application", "--import-config", "--config-dir", "backup", "--confirm"};
                case RESET_CONFIG ->
                    new String[]{"--plugin", "ofgem", "--reset-config", "--confirm"};
                default ->
                    new String[]{"--application", "--plugin", "all", "--" + command.displayName()};
            };
            var arguments = processor.parse(tokens);
            assertEquals(command, arguments.command());
            assertTrue(arguments.configurationManagementRequested());
            assertFalse(arguments.runRequested());
            assertFalse(arguments.executeRequested());
        }
    }

    /**
     * Checks application-only, named and combined scopes.
     */
    @Test
    void resolvesExplicitConfigurationScope() {
        var application = processor.parse(new String[]{"--application", "--check-config"});
        assertTrue(application.applicationSelected());
        assertTrue(application.pluginIds().isEmpty());
        assertFalse(application.allPluginsRequested());

        var selected = processor.parse(new String[]{"--plugin", "ofgem,openmeteo", "--check-config"});
        assertFalse(selected.applicationSelected());
        assertEquals(List.of("ofgem", "openmeteo"), selected.pluginIds());

        var combined = processor.parse(new String[]{"--application", "--plugin", "all", "--export-config"});
        assertTrue(combined.applicationSelected());
        assertTrue(combined.allPluginsRequested());
    }

    /**
     * Checks previews never turn into dry-run ETL requests.
     */
    @Test
    void acceptsPreviewsWithoutWriteConfirmation() {
        for (var command : List.of("sync-config", "reset-config", "import-config")) {
            var tokens = command.equals("import-config")
                    ? new String[]{"--plugin", "ofgem", "--" + command, "--config-dir", "backup", "--dry-run"}
                    : new String[]{"--plugin", "ofgem", "--" + command, "--dry-run"};
            var arguments = processor.parse(tokens);
            assertTrue(arguments.dryRun());
            assertFalse(arguments.confirmed());
            assertFalse(arguments.runRequested());
        }
    }

    /**
     * Checks explicit backup directory and quoted paths.
     */
    @Test
    void preservesConfigurationDirectory() {
        var arguments = processor.parse(new String[]{
            "--application --import-config --config-dir \"C:\\OpenData Backups\\snapshot\" --confirm"
        });
        assertEquals(Path.of("C:\\OpenData Backups\\snapshot"), arguments.configurationDirectory().orElseThrow());
        assertTrue(arguments.confirmed());
        assertTrue(arguments.pluginFile().isEmpty());
    }

    /**
     * Checks conflicting operations and unsafe or incomplete requests fail
     * parsing.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidConfigurationCommands() {
        var invalid = List.of(
                new String[]{"--check-config"},
                new String[]{"--application", "--plugin", "ofgem", "--check-config", "--execute"},
                new String[]{"--plugin", "ofgem", "--check-config", "--register"},
                new String[]{"--application", "--check-config", "--sync-config"},
                new String[]{"--application", "--check-config", "--parallelism", "2"},
                new String[]{"--application", "--check-config", "--file", "plugin.properties"},
                new String[]{"--application", "--check-config", "--dry-run"},
                new String[]{"--application", "--export-config", "--dry-run"},
                new String[]{"--application", "--sync-config", "--confirm"},
                new String[]{"--application", "--reset-config"},
                new String[]{"--application", "--reset-config", "--confirm", "--dry-run"},
                new String[]{"--application", "--import-config", "--confirm"},
                new String[]{"--application", "--import-config", "--config-dir", "backup"},
                new String[]{"--application", "--import-config", "--config-dir", " ", "--confirm"},
                new String[]{"--application", "--sync-config", "--config-dir", "backup"},
                new String[]{"--plugin", "ofgem", "--execute", "--application"},
                new String[]{"--plugin", "ofgem", "--register", "--config-dir", "backup"},
                new String[]{"--help", "--application"},
                new String[]{"--gui", "--application", "--check-config"});
        for (var tokens : invalid) {
            assertThrows(CommandLineProcessingException.class, () -> processor.parse(tokens),
                    String.join(" ", tokens));
        }
    }

    /**
     * Checks help documents every management command and its confirmation
     * contract independently of line wrapping.
     */
    @Test
    void documentsCurrentAvailability() {
        var output = new StringWriter();
        processor.printHelp(new PrintWriter(output));
        var help = output.toString().replaceAll("\\s+", " ");
        for (var command : PluginCommand.values()) {
            if (command.configurationManagement()) {
                assertTrue(help.contains("--" + command.displayName()), command.displayName());
            }
        }
        assertTrue(help.contains("--config-dir"));
        assertTrue(help.contains("import-config and reset-config available"));
        assertTrue(help.contains("import/reset require --confirm unless --dry-run"));
        assertTrue(help.contains("--import-config --config-dir backup --confirm"));
        assertTrue(help.contains("--reset-config --confirm"));
    }

    /**
     * Refuses an absent backup before any SQL connection is opened.
     *
     * @param directory temporary test directory
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMissingRestoreBackup(@TempDir Path directory) {
        var arguments = processor.parse(new String[]{"--application", "--import-config",
            "--config-dir", directory.resolve("missing").toString(), "--dry-run"});
        assertThrows(java.io.IOException.class, () -> new OpenDataApplication().start(arguments, processor));
    }

    /**
     * Executes the application-only default export without SQL Server.
     */
    @Test
    void exportsApplicationDefaults(@TempDir Path directory) throws Exception {
        var target = directory.resolve("defaults");
        var arguments = processor.parse(new String[]{"--application", "--export-defaults",
            "--config-dir", target.toString()});
        assertEquals(ExecutionStatus.SUCCESS, new OpenDataApplication().start(arguments, processor));
        assertTrue(Files.isRegularFile(target.resolve("application.properties")));
        assertTrue(Files.isRegularFile(target.resolve("manifest.properties")));
        assertFalse(Files.exists(target.resolve("plugins")));
    }
}
