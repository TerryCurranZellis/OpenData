/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.cli;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Immutable command-line arguments for one invocation.
 *
 * @param pluginIds selected plugin identifiers
 * @param allPluginsRequested whether all plugins were requested
 * @param pluginFile optional plugin definition file used only for registration
 * @param parallelism optional plugin parallelism override
 * @param dryRun whether plugin data writes and run-audit rows are disabled
 * @param executeRequested whether plugin execution was explicitly authorised
 * @param verbose whether verbose logging is requested
 * @param helpRequested whether help output was requested
 * @param aboutRequested whether the graphical About window was requested
 * @param listPluginsRequested whether registered plugin listing was requested
 * @param guiRequested whether the graphical interface was requested
 * @param command requested operation
 * @param applicationSelected whether application configuration is in scope
 * @param configurationDirectory optional configuration catalogue or backup
 * directory
 * @param confirmed explicit destructive-operation confirmation
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.5.0
 */
public record CommandLineArguments(
        List<String> pluginIds,
        boolean allPluginsRequested,
        Optional<Path> pluginFile,
        OptionalInt parallelism,
        boolean dryRun,
        boolean executeRequested,
        boolean verbose,
        boolean helpRequested,
        boolean aboutRequested,
        boolean listPluginsRequested,
        boolean guiRequested,
        PluginCommand command,
        boolean applicationSelected,
        Optional<Path> configurationDirectory,
        boolean confirmed) {

    /**
     * Validates and normalises record components.
     *
     * @param pluginIds selected plugin identifiers
     * @param allPluginsRequested whether all plugins were requested
     * @param pluginFile optional plugin definition file used only for
     * registration
     * @param parallelism optional plugin parallelism override
     * @param dryRun whether plugin data writes and run-audit rows are disabled
     * @param executeRequested whether plugin execution was explicitly
     * authorised
     * @param verbose whether verbose logging is requested
     * @param helpRequested whether help output was requested
     * @param aboutRequested whether the graphical About window was requested
     * @param listPluginsRequested whether registered plugin listing was
     * requested
     * @param guiRequested whether the graphical interface was requested
     * @param command requested plugin operation
     */
    public CommandLineArguments {
        pluginIds = List.copyOf(Objects.requireNonNull(pluginIds, "pluginIds"));
        pluginFile = pluginFile == null ? Optional.empty() : pluginFile;
        parallelism = parallelism == null ? OptionalInt.empty() : parallelism;
        command = Objects.requireNonNull(command, "command");
        configurationDirectory = Objects.requireNonNull(configurationDirectory, "configurationDirectory");
        if (allPluginsRequested && !pluginIds.isEmpty()) {
            throw new IllegalArgumentException("'all' cannot be combined with named plugins.");
        }
        parallelism.ifPresent(value -> {
            if (value < 1 || value > 64) {
                throw new IllegalArgumentException("parallelism must be between 1 and 64.");
            }
        });
    }

    /**
     * Indicates that configuration management, not ETL, was requested.
     *
     * @return true for a configuration management operation
     */
    public boolean configurationManagementRequested() {
        return command.configurationManagement();
    }

    /**
     * Indicates whether the invocation only requests informational output.
     *
     * @return {@code true} for help, About, or plugin listing output
     */
    public boolean informationalRequest() {
        return helpRequested || aboutRequested || listPluginsRequested;
    }

    /**
     * Reports whether plugin registration was requested.
     *
     * @return whether plugin registration was requested
     */
    public boolean registerRequested() {
        return command == PluginCommand.REGISTER;
    }

    /**
     * Reports whether plugin unregistration was requested.
     *
     * @return whether plugin removal was requested
     */
    public boolean unregisterRequested() {
        return command == PluginCommand.UNREGISTER;
    }

    /**
     * Reports whether enabling plugins was requested.
     *
     * @return whether plugin enable was requested
     */
    public boolean enableRequested() {
        return command == PluginCommand.ENABLE;
    }

    /**
     * Reports whether disabling plugins was requested.
     *
     * @return whether plugin disable was requested
     */
    public boolean disableRequested() {
        return command == PluginCommand.DISABLE;
    }

    /**
     * Reports whether plugin configuration details were requested.
     *
     * @return whether stored configuration details were requested
     */
    public boolean detailRequested() {
        return command == PluginCommand.DETAIL;
    }

    /**
     * Reports whether normal or dry-run plugin execution was requested.
     *
     * @return whether normal or dry-run plugin execution was requested
     */
    public boolean runRequested() {
        return command == PluginCommand.RUN
                && (executeRequested || dryRun)
                && !informationalRequest();
    }
}
