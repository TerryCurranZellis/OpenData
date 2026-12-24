/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.cli;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.cli.help.HelpFormatter;
import org.apache.commons.cli.help.TextHelpAppendable;

/**
 * Parses and validates the OpenData command line.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.6.0
 */
public final class CommandLineArgumentsProcessor {

    /**
     * Normalises launcher input before Commons CLI parsing.
     *
     * <p>
     * Some IDE and wrapper configurations pass the complete command line as one
     * argument. This method expands only that single-element form.</p>
     *
     * @param arguments array of command line arguments
     * @return normalised argument array
     */
    static String[] normaliseArguments(String[] arguments) {
        if (arguments.length == 0) {
            return arguments;
        }
        if (arguments.length != 1) {
            return Arrays.copyOf(arguments, arguments.length);
        }
        var commandLine = arguments[0];
        if (commandLine == null || commandLine.isBlank()) {
            return new String[0];
        }
        if (!containsWhitespace(commandLine)) {
            return Arrays.copyOf(arguments, arguments.length);
        }
        var tokens = new ArrayList<String>();
        var token = new StringBuilder();
        char quote = 0;
        for (var index = 0; index < commandLine.length(); index++) {
            var current = commandLine.charAt(index);
            if (current == '\'' || current == '"') {
                if (quote == 0) {
                    quote = current;
                } else if (quote == current) {
                    quote = 0;
                } else {
                    token.append(current);
                }
            } else if (Character.isWhitespace(current) && quote == 0) {
                addToken(tokens, token);
            } else {
                token.append(current);
            }
        }
        if (quote != 0) {
            throw new IllegalArgumentException("Unterminated quoted command-line value.");
        }
        addToken(tokens, token);
        return tokens.toArray(String[]::new);
    }

    /**
     * Determines whether the invocation should open the GUI by default.
     *
     * @param arguments normalised arguments
     * @return {@code true} when no effective command-line arguments remain
     */
    private static boolean launchGuiByDefault(String[] arguments) {
        return arguments.length == 0;
    }

    /**
     * Checks whether a string contains whitespace.
     *
     * @param value string to check
     * @return {@code true} if the string contains whitespace
     */
    private static boolean containsWhitespace(String value) {
        return value.chars().anyMatch(Character::isWhitespace);
    }

    /**
     * Adds a completed token to the list and clears its buffer.
     *
     * @param tokens token list
     * @param token token to add
     */
    private static void addToken(List<String> tokens, StringBuilder token) {
        if (!token.isEmpty()) {
            tokens.add(token.toString());
            token.setLength(0);
        }
    }

    /**
     * Creates the supported command-line options.
     *
     * @return the available command line options
     */
    private static Options createOptions() {
        var result = new Options();
        result.addOption(Option.builder("p")
                .longOpt("plugin")
                .hasArg().argName("id|all")
                .desc("Plugin id. Repeat the option, use comma-separated ids, or specify 'all'.")
                .get());
        result.addOption(Option.builder("x")
                .longOpt("execute")
                .desc("Explicitly authorise plugin execution; required for normal execution.")
                .get());
        result.addOption(Option.builder()
                .longOpt("detail")
                .desc("Display stored configuration for one named registered plugin.")
                .get());
        result.addOption(Option.builder("f")
                .longOpt("file")
                .hasArg().argName("plugin.properties")
                .desc("Plugin definition file; requires --register and one named plugin.")
                .get());
        result.addOption(Option.builder("j")
                .longOpt("parallelism")
                .hasArg().argName("1-64")
                .desc("Maximum plugins executing concurrently; effective only for runs and dry-runs.")
                .get());
        result.addOption(Option.builder("r")
                .longOpt("register")
                .desc("Register new plugin definitions; existing matching registrations are retained.")
                .get());
        result.addOption(Option.builder("u")
                .longOpt("unregister")
                .desc("Remove the selected plugins and their stored configuration.")
                .get());
        result.addOption(Option.builder()
                .longOpt("remove")
                .desc("Alias for --unregister.")
                .get());
        result.addOption(Option.builder("e")
                .longOpt("enable")
                .desc("Enable the selected registered plugins.")
                .get());
        result.addOption(Option.builder("d")
                .longOpt("disable")
                .desc("Disable the selected registered plugins.")
                .get());
        result.addOption(Option.builder("n")
                .longOpt("dry-run")
                .desc("Run without plugin data writes or run-audit rows; does not require --execute.")
                .get());
        result.addOption(Option.builder("v")
                .longOpt("verbose")
                .desc("Enable FINE java.util.logging output.")
                .get());
        result.addOption(Option.builder("h")
                .longOpt("help")
                .desc("Display help.")
                .get());
        result.addOption(Option.builder("a")
                .longOpt("about")
                .desc("Display the graphical About and version window.")
                .get());
        result.addOption(Option.builder("l")
                .longOpt("list-plugins")
                .desc("List registered plugins and enabled/disabled status.")
                .get());
        result.addOption(Option.builder("g")
                .longOpt("gui")
                .desc("Start the OpenData graphical user interface.")
                .get());
        for (var command : PluginCommand.values()) {
            if (command.configurationManagement()) {
                var description = switch (command) {
                    case EXPORT_DEFAULTS ->
                        "Export packaged release defaults.";
                    case EXPORT_CONFIG ->
                        "Export installed configuration as a backup.";
                    case IMPORT_CONFIG ->
                        "Restore configuration from a backup; requires --config-dir.";
                    case CHECK_CONFIG ->
                        "Compare installed configuration against release defaults.";
                    case SYNC_CONFIG ->
                        "Add missing properties and migrate configuration without replacing local values.";
                    case RESET_CONFIG ->
                        "Reset supported installed operational values to defaults; requires confirmation.";
                    default ->
                        throw new IllegalStateException("Unsupported configuration command: " + command);
                };
                result.addOption(Option.builder().longOpt(command.displayName())
                        .desc(description + switch (command) {
                    case EXPORT_DEFAULTS, EXPORT_CONFIG, CHECK_CONFIG ->
                        " Available.";
                    case SYNC_CONFIG, IMPORT_CONFIG, RESET_CONFIG ->
                        " Available; preview with --dry-run.";
                    default ->
                        throw new IllegalStateException("Unsupported configuration command: " + command);
                }).get());
            }
        }
        result.addOption(Option.builder().longOpt("application")
                .desc("Include application settings in a configuration management operation.").get());
        result.addOption(Option.builder().longOpt("config-dir").hasArg().argName("directory")
                .desc("Configuration export destination or import backup directory.").get());
        result.addOption(Option.builder().longOpt("confirm")
                .desc("Explicitly authorise a configuration restore or reset.").get());
        return result;
    }

    /**
     * Converts parsed Commons CLI options into validated OpenData arguments.
     *
     * @param commandLine parsed Commons CLI command line
     * @return validated OpenData arguments
     */
    private static CommandLineArguments toArguments(CommandLine commandLine) {
        var help = commandLine.hasOption("help");
        var about = commandLine.hasOption("about");
        var list = commandLine.hasOption("list-plugins");
        var gui = commandLine.hasOption("gui");
        var standaloneCount = booleanCount(help, about, list, gui);

        if (standaloneCount > 1) {
            throw new IllegalArgumentException(
                    "Use only one of --help, --about, --list-plugins, or --gui.");
        }

        var rawIds = parsePluginIds(commandLine);
        var all = rawIds.stream().anyMatch("all"::equals);
        if (all && rawIds.size() > 1) {
            throw new IllegalArgumentException("--plugin all cannot be combined with another plugin id.");
        }
        var uniqueIds = new LinkedHashSet<String>(rawIds);
        if (uniqueIds.size() != rawIds.size()) {
            throw new IllegalArgumentException("A plugin was selected more than once.");
        }

        var register = commandLine.hasOption("register");
        var unregister = commandLine.hasOption("unregister") || commandLine.hasOption("remove");
        if (commandLine.hasOption("unregister") && commandLine.hasOption("remove")) {
            throw new IllegalArgumentException("--unregister and --remove are aliases; specify only one.");
        }
        var enable = commandLine.hasOption("enable");
        var disable = commandLine.hasOption("disable");
        var detail = commandLine.hasOption("detail");
        var configurationCommands = Arrays.stream(PluginCommand.values())
                .filter(PluginCommand::configurationManagement)
                .filter(value -> commandLine.hasOption(value.displayName()))
                .toList();
        var actionCount = booleanCount(register, unregister, enable, disable, detail)
                + configurationCommands.size();
        if (actionCount > 1) {
            throw new IllegalArgumentException(
                    "Plugin administration, detail and configuration management commands are mutually exclusive.");
        }
        var command = !configurationCommands.isEmpty() ? configurationCommands.getFirst()
                : register ? PluginCommand.REGISTER
                        : unregister ? PluginCommand.UNREGISTER
                                : enable ? PluginCommand.ENABLE
                                        : disable ? PluginCommand.DISABLE
                                                : detail ? PluginCommand.DETAIL
                                                        : PluginCommand.RUN;

        var execute = commandLine.hasOption("execute");
        var dryRun = commandLine.hasOption("dry-run");
        var fileSpecified = commandLine.hasOption("file");
        var parallelismSpecified = commandLine.hasOption("parallelism");
        var pluginSpecified = !rawIds.isEmpty();
        var informational = help || about || list;
        var standalone = informational || gui;
        var application = commandLine.hasOption("application");
        var directory = commandLine.hasOption("config-dir");
        var confirmed = commandLine.hasOption("confirm");
        var configuration = command.configurationManagement();

        if (standalone
                && (pluginSpecified || actionCount > 0 || execute
                || dryRun || fileSpecified || parallelismSpecified || application || directory || confirmed)) {
            throw new IllegalArgumentException(
                    "Standalone options cannot be combined with plugin selection "
                    + "or operational options.");
        }
        if (configuration) {
            validateConfigurationCommand(command, application, pluginSpecified, directory,
                    confirmed, dryRun, execute, fileSpecified, parallelismSpecified);
        } else if (application || directory || confirmed) {
            throw new IllegalArgumentException("--application, --config-dir and --confirm require a configuration management command.");
        }
        if (!standalone && !pluginSpecified && !configuration) {
            throw new IllegalArgumentException("Missing required option: --plugin <id|all>.");
        }
        if (detail && all) {
            throw new IllegalArgumentException(
                    "--detail requires exactly one named plugin; it cannot be used with --plugin all.");
        }
        if (detail && uniqueIds.size() != 1) {
            throw new IllegalArgumentException(
                    "--detail requires exactly one named plugin.");
        }
        if (execute && command != PluginCommand.RUN) {
            throw new IllegalArgumentException(
                    "--execute cannot be combined with a plugin information or administration operation.");
        }
        if (!standalone && command == PluginCommand.RUN && !execute && !dryRun) {
            throw new IllegalArgumentException(
                    "Missing required option for plugin execution: --execute (-x) or --dry-run (-n).");
        }
        if (dryRun && command != PluginCommand.RUN && !command.configurationPreviewSupported()) {
            throw new IllegalArgumentException(
                    "--dry-run cannot be combined with a plugin information or administration operation.");
        }
        if (fileSpecified && command != PluginCommand.REGISTER) {
            throw new IllegalArgumentException("--file requires --register.");
        }
        if (fileSpecified && all) {
            throw new IllegalArgumentException("--file cannot be used with --plugin all.");
        }
        if (fileSpecified && uniqueIds.size() != 1) {
            throw new IllegalArgumentException("--file requires exactly one named --plugin value.");
        }

        var parallelism = OptionalInt.empty();
        if (parallelismSpecified) {
            try {
                var value = Integer.parseInt(commandLine.getOptionValue("parallelism"));
                if (value < 1 || value > 64) {
                    throw new IllegalArgumentException("--parallelism must be between 1 and 64.");
                }
                parallelism = OptionalInt.of(value);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("--parallelism must be an integer.", exception);
            }
        }

        return new CommandLineArguments(
                all ? List.of() : List.copyOf(uniqueIds),
                all,
                Optional.ofNullable(commandLine.getOptionValue("file")).map(Path::of),
                parallelism,
                dryRun,
                execute,
                commandLine.hasOption("verbose"),
                help,
                about,
                list,
                gui,
                command,
                application,
                Optional.ofNullable(commandLine.getOptionValue("config-dir"))
                        .map(value -> {
                            if (value.isBlank()) {
                                throw new IllegalArgumentException("--config-dir must not be blank.");
                            }
                            return Path.of(value);
                        }),
                confirmed);
    }

    /**
     * Validates configuration scope, safe previews and destructive-operation
     * authorisation.
     *
     * @param command selected configuration command
     * @param application whether application scope was requested
     * @param plugins whether plugin scope was requested
     * @param directory whether a configuration directory was specified
     * @param confirmed whether destructive changes were explicitly confirmed
     * @param dryRun whether preview mode was requested
     * @param execute whether the execution flag was supplied
     * @param file whether a dataset file was supplied
     * @param parallelism whether a parallelism option was supplied
     * @throws IllegalArgumentException if the command and options are
     * incompatible
     */
    private static void validateConfigurationCommand(PluginCommand command,
            boolean application, boolean plugins, boolean directory, boolean confirmed,
            boolean dryRun, boolean execute, boolean file, boolean parallelism) {
        if (!application && !plugins) {
            throw new IllegalArgumentException("Configuration management requires --application, --plugin <id|all>, or both.");
        }
        if (execute || file || parallelism) {
            throw new IllegalArgumentException("Configuration management cannot use --execute, --file or --parallelism.");
        }
        var importCommand = command == PluginCommand.IMPORT_CONFIG;
        var destructive = importCommand || command == PluginCommand.RESET_CONFIG;
        var export = command == PluginCommand.EXPORT_CONFIG || command == PluginCommand.EXPORT_DEFAULTS;
        if (directory && !importCommand && !export) {
            throw new IllegalArgumentException("--config-dir is only valid for configuration export or import.");
        }
        if (importCommand && !directory) {
            throw new IllegalArgumentException("--import-config requires --config-dir.");
        }
        if (dryRun && !command.configurationPreviewSupported()) {
            throw new IllegalArgumentException("--dry-run is only supported for configuration synchronise, import and reset.");
        }
        if (confirmed && (!destructive || dryRun)) {
            throw new IllegalArgumentException("--confirm is only valid for a write-mode configuration import or reset.");
        }
        if (destructive && !dryRun && !confirmed) {
            throw new IllegalArgumentException("Configuration import or reset requires --confirm or --dry-run.");
        }
    }

    /**
     * find the plugins on the command line
     *
     * @param commandLine the command line
     * @return plugin ids
     */
    private static List<String> parsePluginIds(CommandLine commandLine) {
        List<String> rawIds = new ArrayList<>();
        var optionValues = commandLine.getOptionValues("plugin");
        if (optionValues == null) {
            return rawIds;
        }
        for (var optionValue : optionValues) {
            for (var item : optionValue.split(",")) {
                if (!item.isBlank()) {
                    rawIds.add(item.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return rawIds;
    }

    /**
     * count the number of information arguments
     *
     * @param values information arguments
     * @return number of true arguments
     */
    private static int booleanCount(boolean... values) {
        return (int) java.util.stream.IntStream.range(0, values.length)
                .mapToObj(i -> values[i])
                .filter(Boolean::booleanValue)
                .count();
    }
    /**
     * Supported command-line options.
     */
    private final Options options = createOptions();

    /**
     * Creates a command-line processor.
     */
    public CommandLineArgumentsProcessor() {
    }

    /**
     * Parses and validates the supplied command-line arguments.
     *
     * @param arguments raw command-line arguments
     * @return parsed arguments
     * @throws CommandLineProcessingException if the command line is invalid
     */
    public CommandLineArguments parse(String[] arguments) {
        Objects.requireNonNull(arguments, "arguments");
        try {
            var normalisedArguments = normaliseArguments(arguments);
            if (launchGuiByDefault(normalisedArguments)) {
                return toArguments(new DefaultParser().parse(options, new String[]{"--gui"}));
            }
            return toArguments(new DefaultParser().parse(options, normalisedArguments));
        } catch (ParseException | IllegalArgumentException exception) {
            throw new CommandLineProcessingException(exception.getMessage(), exception);
        }
    }

    /**
     * Prints command-line help to the supplied writer.
     *
     * @param writer output destination
     */
    public void printHelp(PrintWriter writer) {
        Objects.requireNonNull(writer, "writer");
        var helpOutput = new TextHelpAppendable(writer);
        helpOutput.setMaxWidth(124);
        var formatter = HelpFormatter.builder()
                .setHelpAppendable(helpOutput)
                .setShowSince(false)
                .get();
        var lineSeparator = System.lineSeparator();
        var header = "";
        var footer
                = lineSeparator
                + "Runs or administers registered OpenData plugins. "
                + "Named --plugin options may be repeated."
                + lineSeparator
                + "GUI example:" + lineSeparator
                + "  opendata --gui" + lineSeparator
                + "  opendata -g" + lineSeparator
                + "Run examples:" + lineSeparator
                + "  opendata --plugin openmeteo --execute" + lineSeparator
                + "  opendata --plugin openmeteo --plugin ofgem --execute --parallelism 2" + lineSeparator
                + "  opendata --plugin all --dry-run" + lineSeparator
                + lineSeparator
                + "Plugin information example:" + lineSeparator
                + "  opendata --plugin ofgem --detail" + lineSeparator
                + lineSeparator
                + "Administration examples:" + lineSeparator
                + "  opendata --plugin all --register" + lineSeparator
                + "  opendata --plugin example --register --file C:\\OpenData\\example.properties" + lineSeparator
                + "  opendata --plugin octopus --disable" + lineSeparator
                + "  opendata --plugin octopus --enable" + lineSeparator
                + "  opendata --plugin octopus --unregister" + lineSeparator
                + "  opendata --list-plugins" + lineSeparator
                + "--execute (-x) is required for normal plugin execution; "
                + "--dry-run (-n) authorises a non-writing run."
                + lineSeparator
                + "--execute cannot be combined with plugin information or administration operations."
                + lineSeparator
                + "--detail displays stored configuration for exactly one named registered plugin."
                + lineSeparator
                + "Exactly one of --register, --unregister/--remove, --enable, --disable, or --detail may be used."
                + lineSeparator
                + "The -d short option means --disable. Use -n or --dry-run for dry-run execution."
                + lineSeparator
                + "--file is accepted only with --register and one named plugin; it cannot be used with 'all'."
                + lineSeparator
                + "--parallelism accepts 1-64 and affects only run and dry-run execution."
                + lineSeparator
                + "ADR-0070 configuration management (export-defaults, export-config, check-config and sync-config available; "
                + "import-config and reset-config available):"
                + lineSeparator
                + "  opendata --application --plugin all --export-defaults"
                + lineSeparator
                + "  opendata --application --plugin all --export-config --config-dir backup"
                + lineSeparator
                + "  opendata --plugin all --check-config"
                + lineSeparator
                + "  opendata --plugin ofgem --sync-config --dry-run"
                + lineSeparator
                + "  opendata --plugin ofgem --sync-config"
                + lineSeparator
                + "  opendata --application --import-config --config-dir backup --confirm"
                + lineSeparator
                + "  opendata --plugin ofgem --reset-config --confirm"
                + lineSeparator
                + "Select --application, --plugin <id|all>, or both for configuration commands."
                + lineSeparator
                + "--import-config requires --config-dir; import/reset require --confirm unless --dry-run."
                + lineSeparator
                + "--config-dir is valid only for export/import; --file remains registration-only."
                + lineSeparator
                + "--gui (-g) starts the graphical user interface; "
                + "running OpenData without arguments also starts the GUI.";
        try {
            formatter.printHelp(
                    lineSeparator
                    + ApplicationIdentity.current().productName()
                    + " --plugin <id|all> [--plugin <id>] "
                    + "(--execute [run options] | --detail | [operation] [options])",
                    header,
                    options,
                    footer,
                    false);

            writer.flush();
        } catch (IOException ex) {
            throw new CommandLineProcessingException("Unable to write command-line help", ex);
        }
    }
}
