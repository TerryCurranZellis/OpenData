
/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.app;

import com.towermarsh.opendata.cli.CommandLineArguments;
import com.towermarsh.opendata.cli.CommandLineArgumentsProcessor;
import com.towermarsh.opendata.config.AesConfigurationPasswordCipher;
import com.towermarsh.opendata.config.ApplicationBootstrapProperties;
import com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader;
import com.towermarsh.opendata.config.ApplicationRuntimeConfiguration;
import com.towermarsh.opendata.config.ClasspathConfigurationPropertiesSource;
import com.towermarsh.opendata.config.ConfigurationBackupService;
import com.towermarsh.opendata.config.ConfigurationDefaultsExporter;
import com.towermarsh.opendata.config.ConfigurationInspectionService;
import com.towermarsh.opendata.config.ConfigurationPasswordCipher;
import com.towermarsh.opendata.config.ConfigurationRecoveryService;
import com.towermarsh.opendata.config.ConfigurationRegistrationService;
import com.towermarsh.opendata.config.ConfigurationSynchronisationService;
import com.towermarsh.opendata.config.ConfigurationValueProtection;
import com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource;
import com.towermarsh.opendata.config.PluginRegistration;
import com.towermarsh.opendata.config.PluginRegistrationResolver;
import com.towermarsh.opendata.config.PropertiesPluginDefinitionLoader;
import com.towermarsh.opendata.core.database.SQLServerResource;
import com.towermarsh.opendata.core.logging.LoggingManager;
import com.towermarsh.opendata.core.plugin.JdbcPluginRegistry;
import com.towermarsh.opendata.core.plugin.JdbcPluginRunAudit;
import com.towermarsh.opendata.core.plugin.NoOpPluginRunAudit;
import com.towermarsh.opendata.core.plugin.PluginExecutionCoordinator;
import com.towermarsh.opendata.core.plugin.PluginExecutionSupport;
import com.towermarsh.opendata.core.plugin.PluginRegistryException;
import com.towermarsh.opendata.core.plugin.PluginRunAudit;
import com.towermarsh.opendata.core.plugin.PluginSelectionResolver;
import com.towermarsh.opendata.core.plugin.ReflectionPluginFactory;
import com.towermarsh.opendata.core.plugin.ResolvedPlugin;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.UnavailableDatabaseResourceManager;
import com.towermarsh.opendata.exception.ConfigurationException;
import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.PluginDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Coordinates plugin administration, registry selection, configuration, pooled
 * database access, and plugin execution.
 *
 * @author Terry Curran
 * @since 3.0.0
 * @version 4.6.0
 */
public class OpenDataApplication {

    /**
     * default logger for this class
     */
    protected static final Logger LOGGER = Logger.getLogger(OpenDataApplication.class.getName());

    /**
     * Dispatches release export, encrypted backup, inspection and
     * synchronisation. Restore and reset require a validated preview and
     * explicit confirmation.
     *
     * @param arguments parsed command
     * @return command status
     * @throws IOException if catalogue, backup, synchronisation or recovery I/O
     * fails
     */
    private static ExecutionStatus configurationManagement(CommandLineArguments arguments) throws IOException {
        switch (arguments.command()) {
            case EXPORT_DEFAULTS -> {
                var directory = new ConfigurationDefaultsExporter().export(
                        arguments.configurationDirectory().orElse(Path.of("config", "defaults")),
                        arguments.applicationSelected(), arguments.pluginIds(), arguments.allPluginsRequested());
                System.out.println("Release defaults exported to " + directory);
                return ExecutionStatus.SUCCESS;
            }
            case EXPORT_CONFIG -> {
                var target = arguments.configurationDirectory().orElseGet(()
                        -> Path.of("config", "backups", "opendata-backup-" + Instant.now().toEpochMilli()));
                var directory = new ConfigurationBackupService().export(target,
                        arguments.applicationSelected(), arguments.pluginIds(), arguments.allPluginsRequested());
                System.out.println("Verified encrypted configuration backup exported to " + directory);
                return ExecutionStatus.SUCCESS;
            }
            case CHECK_CONFIG, SYNC_CONFIG -> {
                if (arguments.command() == com.towermarsh.opendata.cli.PluginCommand.CHECK_CONFIG
                        || arguments.dryRun()) {
                    new ConfigurationInspectionService().inspect(arguments.applicationSelected(),
                            arguments.pluginIds(), arguments.allPluginsRequested()).forEach(System.out::println);
                    return ExecutionStatus.SUCCESS;
                }
                var service = new ConfigurationSynchronisationService();
                var plan = service.preview(arguments.applicationSelected(),
                        arguments.pluginIds(), arguments.allPluginsRequested());
                plan.report().forEach(System.out::println);
                var backup = service.apply(plan);
                System.out.println(backup.map(path -> "Configuration synchronised. Verified backup: " + path)
                        .orElse("Configuration already current; no backup or writes required."));
                return ExecutionStatus.SUCCESS;
            }
            case IMPORT_CONFIG, RESET_CONFIG -> {
                var service = new ConfigurationRecoveryService();
                var plan = arguments.command() == com.towermarsh.opendata.cli.PluginCommand.IMPORT_CONFIG
                        ? service.previewRestore(arguments.configurationDirectory().orElseThrow(),
                                arguments.applicationSelected(), arguments.pluginIds(), arguments.allPluginsRequested())
                        : service.previewReset(arguments.applicationSelected(), arguments.pluginIds(), arguments.allPluginsRequested());
                plan.report().forEach(System.out::println);
                if (arguments.dryRun()) {
                    System.out.println("Preview only. No configuration changes or backup writes.");
                    return ExecutionStatus.SUCCESS;
                }
                if (!arguments.confirmed()) {
                    return ExecutionStatus.CONFIGURATION_ERROR;
                }
                var backup = service.apply(plan);
                System.out.println(backup.map(path -> "Configuration recovery complete. Verified pre-change backup: " + path)
                        .orElse("No configuration changes required."));
                return ExecutionStatus.SUCCESS;
            }
            default -> {
            }
        }
        LOGGER.log(Level.WARNING, "Configuration management --" + arguments.command().displayName()
                + " is not yet executable in this phase-3 batch; no configuration changes were made.");
        return ExecutionStatus.CONFIGURATION_ERROR;
    }

    /**
     * Display the stored configuration for one selected registered plugin.
     *
     * @param arguments command-line arguments
     * @param database configuration database
     * @param registry registered plugin registry
     */
    private static void printPluginConfiguration(
            CommandLineArguments arguments,
            DatabaseResourceManager database,
            JdbcPluginRegistry registry) {
        var pluginId = arguments.pluginIds().get(0);
        var plugin = registry.find(pluginId)
                .orElseThrow(() -> new PluginRegistryException(
                        "Registered plugin was not found: " + pluginId));

        var properties = new JdbcConfigurationPropertiesSource(database)
                .loadPluginProperties(pluginId);

        System.out.println();
        System.out.println("Plugin Configuration");
        System.out.println("--------------------");
        System.out.println("Plugin : " + plugin.id());
        System.out.println("Name   : " + plugin.displayName());
        System.out.println("Status : " + (plugin.enabled() ? "enabled" : "disabled"));
        System.out.println();

        properties.forEach((key, value)
                -> System.out.printf("%-35s = %s%n", key,
                        ConfigurationValueProtection.shouldMask(key, properties) ? "********" : value));

        System.out.println();
        noteIgnoredParallelism(arguments);
    }

    /**
     * Decide which plugin to run
     *
     * @param arguments command line arguments
     * @param bootstrap bootstrap loader
     * @param configurationDatabase configuration is in the database
     * @param registry source for the configuration if its in the database
     * @return plugin execution status
     * @throws IOException on I/O failure
     * @throws InterruptedException when concurrent execution is interrupted
     */
    private static ExecutionStatus runPlugins(
            CommandLineArguments arguments,
            ApplicationBootstrapProperties bootstrap,
            DatabaseResourceManager configurationDatabase,
            JdbcPluginRegistry registry) throws IOException, InterruptedException {
        var propertiesSource = bootstrap.useDatabaseProperties()
                ? new JdbcConfigurationPropertiesSource(configurationDatabase)
                : new ClasspathConfigurationPropertiesSource();
        var runtime = ApplicationRuntimeConfiguration.load(propertiesSource, Map.of());
        if (!arguments.dryRun() && runtime.database().password().isBlank()) {
            throw new ConfigurationException(
                    "application.database.password must be supplied for a database-writing run.");
        }
        LoggingManager.configure(runtime.logging(), arguments.verbose());

        List<PluginDescriptor> selected;
        if (arguments.allPluginsRequested()) {
            selected = registry.list().stream()
                    .filter(pluginDescriptor -> pluginDescriptor.enabled())
                    .toList();
            if (selected.isEmpty()) {
                throw new PluginRegistryException("No enabled plugins are installed.");
            }
        } else {
            selected = new PluginSelectionResolver().resolve(arguments.pluginIds(), registry);
        }
        var definitionLoader = new PropertiesPluginDefinitionLoader(propertiesSource);
        var plugins = selected.stream()
                .map(descriptor -> new ResolvedPlugin(
                        descriptor,
                        definitionLoader.load(descriptor.id(), Map.of())))
                .toList();

        var parallelism = arguments.parallelism().orElse(
                runtime.execution().maxParallelPlugins());
        LOGGER.log(Level.INFO,
                "Selected {0} registered plugin(s); parallelism={1}; dryRun={2}",
                new Object[]{formatInteger(plugins.size()), formatInteger(Math.min(parallelism, plugins.size())),
                    arguments.dryRun()});

        DatabaseResourceManager executionDatabase = null;
        PluginExecutionSupport.closeDatabase(LOGGER, configurationDatabase);
        try {
            PluginRunAudit audit;
            if (arguments.dryRun()) {
                executionDatabase = new UnavailableDatabaseResourceManager();
                audit = new NoOpPluginRunAudit();
            } else {
                executionDatabase = SQLServerResource.initialise(runtime.database());
                audit = new JdbcPluginRunAudit(executionDatabase);
            }
            var coordinator = new PluginExecutionCoordinator(
                    new ReflectionPluginFactory(),
                    audit,
                    executionDatabase,
                    Clock.systemUTC(),
                    runtime.execution().shutdownTimeout());
            var summary = coordinator.execute(plugins, parallelism, arguments.dryRun());
            PluginExecutionSupport.logSummary(LOGGER, summary);
            return summary.allSuccessful()
                    ? ExecutionStatus.SUCCESS
                    : ExecutionStatus.PLUGIN_FAILURE;
        } finally {
            PluginExecutionSupport.closeDatabase(LOGGER, executionDatabase);
        }
    }

    /**
     * register one of more plugins
     *
     * @param arguments command line arguments
     * @param bootstrap bootstrap application
     * @param bootstrapLoader bootstrap loader
     * @param passwordCipher password key
     * @param database database connection manager
     * @param registeredPlugins list of registered plugins
     */
    private static void registerPlugins(
            CommandLineArguments arguments,
            ApplicationBootstrapProperties bootstrap,
            ApplicationBootstrapPropertiesLoader bootstrapLoader,
            ConfigurationPasswordCipher passwordCipher,
            DatabaseResourceManager database,
            JdbcPluginRegistry registeredPlugins) {
        var resolver = new PluginRegistrationResolver();
        List<PluginRegistration> registrations;
        if (arguments.pluginFile().isPresent()) {
            registrations = List.of(resolver.resolveFile(
                    arguments.pluginIds().get(0), arguments.pluginFile().orElseThrow()));
        } else if (arguments.allPluginsRequested()) {
            registrations = resolver.resolveAllPackaged();
        } else {
            registrations = resolver.resolvePackaged(arguments.pluginIds());
        }

        new ConfigurationRegistrationService(database, bootstrapLoader, passwordCipher)
                .register(bootstrap, registrations);

        registrations.forEach((var registration) -> {
            var actual = registeredPlugins.find(registration.descriptor().id())
                    .orElseThrow(() -> {
                        return new PluginRegistryException(
                                "Registered plugin could not be read back: "
                                + registration.descriptor().id());
                    });
            LOGGER.log(Level.INFO, String.format(
                    "Registered or retained plugin: %s (%s)%n",
                    actual.id(),
                    actual.enabled() ? "enabled" : "disabled"));
        });
        noteIgnoredParallelism(arguments);
    }

    /**
     * we are deciding what to do with a plugin
     *
     * @param arguments command line arguments
     * @param registry where we are registering plugins
     * @param action what we are doing, registering, un-registering, enabling,
     * disabling
     */
    private static void administerSelected(
            CommandLineArguments arguments,
            JdbcPluginRegistry registry,
            AdministrationAction action) {
        List<String> pluginIds = arguments.allPluginsRequested()
                ? registry.list().stream().map(PluginDescriptor::id).toList()
                : arguments.pluginIds();
        if (pluginIds.isEmpty()) {
            LOGGER.log(Level.WARNING, "No registered plugins matched the request.");
            return;
        }
        for (var pluginId : pluginIds) {
            switch (action) {
                case UNREGISTER ->
                    registry.unregister(pluginId);
                case ENABLE ->
                    registry.setEnabled(pluginId, true);
                case DISABLE ->
                    registry.setEnabled(pluginId, false);
                default ->
                    throw new IllegalStateException("Unsupported administration action: " + action);
            }
            LOGGER.log(Level.INFO, "{0} plugin: {1}", new Object[]{action.displayText, pluginId});
        }
        noteIgnoredParallelism(arguments);
    }

    /**
     * show list of plugins
     *
     * @param registry database connection to registry
     */
    private static void printRegisteredPlugins(JdbcPluginRegistry registry) {
        var plugins = registry.list();
        if (plugins.isEmpty()) {
            LOGGER.log(Level.INFO, "No plugins are registered.");
            return;
        }
        LOGGER.log(Level.INFO, String.format("%-20s %-10s %-32s %s%n", "PLUGIN", "STATUS", "NAME", "IMPLEMENTATION"));
        plugins.forEach((var plugin) -> {
            LOGGER.log(Level.INFO, String.format(
                    "%-20s %-10s %-32s %s%n",
                    plugin.id(),
                    plugin.enabled() ? "enabled" : "disabled",
                    plugin.displayName(),
                    plugin.implementationClass()));
        });
    }

    /**
     * get the database password so we can register plugins
     *
     * @param bootstrap loader
     * @param arguments arguments
     */
    private static void requireDatabasePassword(
            ApplicationBootstrapProperties bootstrap,
            CommandLineArguments arguments) {
        if (bootstrap.databasePassword().isBlank()) {
            var purpose = arguments.registerRequested()
                    ? "--register"
                    : "plugin registry access";
            throw new ConfigurationException(
                    "application.database.password must be supplied for " + purpose + ".");
        }
    }

    /**
     * An information message as we don't care about running in parallel
     *
     * @param arguments check if parallel is set
     */
    private static void noteIgnoredParallelism(CommandLineArguments arguments) {
        if (arguments.parallelism().isPresent()) {
            LOGGER.log(Level.INFO,
                    "--parallelism is ignored for plugin administration operations.");
        }
    }

    /**
     * Creates the application coordinator for plugin administration and
     * execution.
     */
    public OpenDataApplication() {
    }

    /**
     * Starts the OpenData application for one parsed command line.
     *
     * @param arguments command-line arguments
     * @param processor command-line processor
     * @return execution status
     * @throws IOException on I/O failure
     * @throws InterruptedException when concurrent execution is interrupted
     */
    public ExecutionStatus start(
            CommandLineArguments arguments,
            CommandLineArgumentsProcessor processor)
            throws IOException, InterruptedException {
        if (arguments.helpRequested()) {
            processor.printHelp(new PrintWriter(System.out, true, StandardCharsets.UTF_8));
            return ExecutionStatus.SUCCESS;
        }

        if (arguments.configurationManagementRequested()) {
            return configurationManagement(arguments);
        }

        // read the password for the database
        ConfigurationPasswordCipher passwordCipher = new AesConfigurationPasswordCipher();
        var bootstrapLoader = new ApplicationBootstrapPropertiesLoader(passwordCipher);
        var bootstrap = bootstrapLoader.load(Map.of());
        requireDatabasePassword(bootstrap, arguments);

        DatabaseResourceManager configurationDatabase = null;
        try {
            configurationDatabase = SQLServerResource.initialise(
                    bootstrap.toDatabasePoolConfiguration());
            var registeredPlugins = new JdbcPluginRegistry(configurationDatabase);

            // decide what to do
            if (arguments.listPluginsRequested()) {
                printRegisteredPlugins(registeredPlugins);
                return ExecutionStatus.SUCCESS;
            }
            if (arguments.detailRequested()) {
                printPluginConfiguration(arguments, configurationDatabase, registeredPlugins);
                return ExecutionStatus.SUCCESS;
            }
            if (arguments.registerRequested()) {
                registerPlugins(
                        arguments,
                        bootstrap,
                        bootstrapLoader,
                        passwordCipher,
                        configurationDatabase,
                        registeredPlugins);
                return ExecutionStatus.SUCCESS;
            }
            if (arguments.unregisterRequested()) {
                administerSelected(arguments, registeredPlugins, AdministrationAction.UNREGISTER);
                return ExecutionStatus.SUCCESS;
            }
            if (arguments.enableRequested()) {
                administerSelected(arguments, registeredPlugins, AdministrationAction.ENABLE);
                return ExecutionStatus.SUCCESS;
            }
            if (arguments.disableRequested()) {
                administerSelected(arguments, registeredPlugins, AdministrationAction.DISABLE);
                return ExecutionStatus.SUCCESS;
            }

            return runPlugins(arguments, bootstrap, configurationDatabase, registeredPlugins);
        } finally {
            PluginExecutionSupport.closeDatabase(LOGGER, configurationDatabase);
        }
    }

    /**
     * Administer plugin status
     */
    private enum AdministrationAction {
        /**
         * Successful plugin registration.
         */
        REGISTERED("Registered"),
        /**
         * Successful removal of a plugin registration.
         */
        UNREGISTER("Unregistered"),
        /**
         * Successful enabling of a registered plugin.
         */
        ENABLE("Enabled"),
        /**
         * Successful disabling of a registered plugin.
         */
        DISABLE("Disabled");

        /**
         * Past-tense action description used in administration output.
         */
        private final String displayText;

        /**
         * Creates a administration action instance.
         *
         * @param displayText display text
         */
        AdministrationAction(String displayText) {
            this.displayText = displayText;
        }
    }
}
