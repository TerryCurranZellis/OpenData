/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests OpenData command-line parsing and validation.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class CommandLineArgumentsProcessorTest {

    /** Command-line parser exercised by the argument validation tests. */
    private final CommandLineArgumentsProcessor processor = new CommandLineArgumentsProcessor();

    /**
     * Verifies that the implementation accepts repeated and comma separated
     * plugins in order.
     */
    @Test
    void acceptsRepeatedAndCommaSeparatedPluginsInOrder() {
        var arguments = processor.parse(new String[]{
            "--plugin", "openmeteo,ofgem", "--plugin", "octopus",
            "--execute", "--parallelism", "3"
        });
        assertEquals(List.of("openmeteo", "ofgem", "octopus"), arguments.pluginIds());
        assertEquals(3, arguments.parallelism().orElseThrow());
        assertEquals(PluginCommand.RUN, arguments.command());
        assertTrue(arguments.executeRequested());
    }

    /**
     * Verifies that the implementation recognises all for run.
     */
    @Test
    void recognisesAllForRun() {
        var arguments = processor.parse(new String[]{"--plugin", "all", "--execute"});
        assertTrue(arguments.allPluginsRequested());
        assertTrue(arguments.pluginIds().isEmpty());
        assertTrue(arguments.executeRequested());
        assertTrue(arguments.runRequested());
    }

    /**
     * Verifies that the implementation accepts execute short option.
     */
    @Test
    void acceptsExecuteShortOption() {
        var arguments = processor.parse(new String[]{"-p", "ofgem", "-x"});
        assertTrue(arguments.executeRequested());
        assertTrue(arguments.runRequested());
    }

    /**
     * Verifies that the implementation accepts detail for exactly one named
     * plugin.
     */
    @Test
    void acceptsDetailForExactlyOneNamedPlugin() {
        var arguments = processor.parse(new String[]{"--plugin", "ofgem", "--detail"});
        assertEquals(List.of("ofgem"), arguments.pluginIds());
        assertEquals(PluginCommand.DETAIL, arguments.command());
        assertTrue(arguments.detailRequested());
        assertFalse(arguments.executeRequested());
    }

    /**
     * Verifies that the implementation rejects detail for all or multiple
     * plugins.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsDetailForAllOrMultiplePlugins() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "all", "--detail"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--plugin", "octopus", "--detail"
        }));
    }

    /**
     * Verifies that the implementation rejects execute and run options with
     * detail.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsExecuteAndRunOptionsWithDetail() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "ofgem", "--detail", "--execute"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "ofgem", "--detail", "--dry-run"}));
    }

    /**
     * Verifies that the implementation requires execute for normal plugin runs.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void requiresExecuteForNormalPluginRuns() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "ofgem"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "ofgem", "--parallelism", "2"}));
    }

    /**
     * Verifies that the implementation accepts dry run without execute.
     */
    @Test
    void acceptsDryRunWithoutExecute() {
        var longForm = processor.parse(new String[]{"--plugin", "ofgem", "--dry-run"});
        assertTrue(longForm.dryRun());
        assertFalse(longForm.executeRequested());
        assertTrue(longForm.runRequested());

        var shortForm = processor.parse(new String[]{"-p", "ofgem", "-n"});
        assertTrue(shortForm.dryRun());
        assertFalse(shortForm.executeRequested());
        assertTrue(shortForm.runRequested());
    }

    /**
     * Verifies that the implementation rejects execute with administration
     * operations.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsExecuteWithAdministrationOperations() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "ofgem", "--register", "--execute"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "ofgem", "--disable", "-x"}));
    }

    /**
     * Verifies that the implementation accepts every administration operation
     * with plugin selection.
     */
    @Test
    void acceptsEveryAdministrationOperationWithPluginSelection() {
        assertEquals(PluginCommand.REGISTER,
                processor.parse(new String[]{"--plugin", "ofgem", "--register"}).command());
        assertEquals(PluginCommand.UNREGISTER,
                processor.parse(new String[]{"--plugin", "ofgem", "--unregister"}).command());
        assertEquals(PluginCommand.ENABLE,
                processor.parse(new String[]{"--plugin", "ofgem", "--enable"}).command());
        assertEquals(PluginCommand.DISABLE,
                processor.parse(new String[]{"--plugin", "ofgem", "--disable"}).command());
    }

    /**
     * Verifies that the implementation accepts administration short options.
     */
    @Test
    void acceptsAdministrationShortOptions() {
        assertTrue(processor.parse(new String[]{"-p", "ofgem", "-r"}).registerRequested());
        assertTrue(processor.parse(new String[]{"-p", "ofgem", "-u"}).unregisterRequested());
        assertTrue(processor.parse(new String[]{"-p", "ofgem", "-e"}).enableRequested());
        assertTrue(processor.parse(new String[]{"-p", "ofgem", "-d"}).disableRequested());
    }

    /**
     * Verifies that the implementation accepts remove alias.
     */
    @Test
    void acceptsRemoveAlias() {
        var arguments = processor.parse(new String[]{"--plugin", "all", "--remove"});
        assertTrue(arguments.unregisterRequested());
        assertTrue(arguments.allPluginsRequested());
    }

    /**
     * Verifies that the implementation accepts plugin definition file for one
     * registration.
     */
    @Test
    void acceptsPluginDefinitionFileForOneRegistration() {
        var arguments = processor.parse(new String[]{
            "--plugin", "example", "--register", "--file", "C:\\OpenData\\example.properties"
        });
        assertEquals(Path.of("C:\\OpenData\\example.properties"),
                arguments.pluginFile().orElseThrow());
        assertTrue(arguments.registerRequested());
    }

    /**
     * Verifies that the implementation assigns disable to d and dry run to n.
     */
    @Test
    void assignsDisableToDAndDryRunToN() {
        var disable = processor.parse(new String[]{"--plugin", "ofgem", "-d"});
        assertTrue(disable.disableRequested());
        assertFalse(disable.dryRun());

        var dryRun = processor.parse(new String[]{"--plugin", "ofgem", "-x", "-n"});
        assertEquals(PluginCommand.RUN, dryRun.command());
        assertTrue(dryRun.executeRequested());
        assertTrue(dryRun.dryRun());
    }

    /**
     * Verifies that the implementation accepts long dry run.
     */
    @Test
    void acceptsLongDryRun() {
        var arguments = processor.parse(new String[]{"--plugin all --execute --dry-run"});
        assertTrue(arguments.allPluginsRequested());
        assertTrue(arguments.executeRequested());
        assertTrue(arguments.dryRun());
    }

    /**
     * Verifies that the implementation accepts informational options without
     * plugin selection.
     */
    @Test
    void acceptsInformationalOptionsWithoutPluginSelection() {
        assertTrue(processor.parse(new String[]{"--help"}).helpRequested());
        assertTrue(processor.parse(new String[]{"-a"}).aboutRequested());
        assertTrue(processor.parse(new String[]{"-l"}).listPluginsRequested());
    }

    /**
     * Verifies that the implementation accepts gui options without plugin
     * selection.
     */
    @Test
    void acceptsGuiOptionsWithoutPluginSelection() {
        assertTrue(processor.parse(new String[]{"--gui"}).guiRequested());
        assertTrue(processor.parse(new String[]{"-g"}).guiRequested());
    }

    /**
     * Verifies that the implementation defaults empty command lines to gui.
     */
    @Test
    void defaultsEmptyCommandLinesToGui() {
        assertTrue(processor.parse(new String[0]).guiRequested());
        assertTrue(processor.parse(new String[]{""}).guiRequested());
        assertTrue(processor.parse(new String[]{"   "}).guiRequested());
    }

    /**
     * Verifies that the implementation preserves quoted file path when launcher
     * passes one argument.
     */
    @Test
    void preservesQuotedFilePathWhenLauncherPassesOneArgument() {
        var arguments = processor.parse(new String[]{
            "--plugin example --register --file \"C:\\OpenData Files\\example.properties\""
        });
        assertEquals(Path.of("C:\\OpenData Files\\example.properties"),
                arguments.pluginFile().orElseThrow());
    }

    /**
     * Verifies that the implementation rejects unterminated quoted launcher
     * argument.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnterminatedQuotedLauncherArgument() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin example --register --file \"C:\\OpenData Files"}));
    }

    /**
     * Verifies that the implementation rejects missing plugin for operational
     * commands.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMissingPluginForOperationalCommands() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--register"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--unregister"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--enable"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--disable"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--detail"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--execute"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--dry-run"}));
    }

    /**
     * Verifies that the implementation rejects mutually exclusive
     * administration operations.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsMutuallyExclusiveAdministrationOperations() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--register", "--unregister"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--enable", "--disable"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--detail", "--disable"}));
    }

    /**
     * Verifies that the implementation rejects dry run with administration.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsDryRunWithAdministration() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--register", "--dry-run"}));
    }

    /**
     * Verifies that the implementation rejects invalid file combinations.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidFileCombinations() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--execute", "--file", "ofgem.properties"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "all", "--register", "--file", "plugins.properties"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--plugin", "octopus", "--register",
            "--file", "plugins.properties"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--detail", "--file", "ofgem.properties"}));
    }

    /**
     * Verifies that the implementation rejects duplicate and all combined
     * plugin selections.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsDuplicateAndAllCombinedPluginSelections() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "openmeteo", "--plugin", "openmeteo", "--execute"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--plugin", "all,openmeteo", "--execute"}));
    }

    /**
     * Verifies that the implementation validates parallelism range and type.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesParallelismRangeAndType() {
        assertEquals(1, processor.parse(new String[]{
            "--plugin", "ofgem", "--execute", "--parallelism", "1"}).parallelism().orElseThrow());
        assertEquals(64, processor.parse(new String[]{
            "--plugin", "ofgem", "--execute", "--parallelism", "64"}).parallelism().orElseThrow());
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--execute", "--parallelism", "0"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--execute", "--parallelism", "65"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{
            "--plugin", "ofgem", "--execute", "--parallelism", "many"}));
    }

    /**
     * Verifies that the implementation rejects informational and operational
     * mixtures.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInformationalAndOperationalMixtures() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--help", "--plugin", "ofgem"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--about", "--list-plugins"}));
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--help", "--execute"}));
    }

    /**
     * Verifies that the implementation reserves short v for verbose logging.
     */
    @Test
    void reservesShortVForVerboseLogging() {
        var arguments = processor.parse(new String[]{"--plugin", "example", "--execute", "-v"});
        assertTrue(arguments.verbose());
        assertFalse(arguments.aboutRequested());
    }

    /**
     * Verifies that the implementation rejects removed version option.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsRemovedVersionOption() {
        assertThrows(CommandLineProcessingException.class,
                () -> processor.parse(new String[]{"--version"}));
    }
}
