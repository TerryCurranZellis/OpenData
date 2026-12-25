/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import com.towermarsh.opendata.app.ApplicationInfo;
import com.towermarsh.opendata.config.AesConfigurationPasswordCipher;
import com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader;
import com.towermarsh.opendata.config.ApplicationRuntimeConfiguration;
import com.towermarsh.opendata.config.ClasspathConfigurationPropertiesSource;
import com.towermarsh.opendata.config.ConfigurationBackupService;
import com.towermarsh.opendata.config.ConfigurationCatalogue;
import com.towermarsh.opendata.config.ConfigurationDefaultsExporter;
import com.towermarsh.opendata.config.ConfigurationEditService;
import com.towermarsh.opendata.config.ConfigurationEditSession;
import com.towermarsh.opendata.config.ConfigurationRecoveryPlan;
import com.towermarsh.opendata.config.ConfigurationRecoveryService;
import com.towermarsh.opendata.config.ConfigurationSynchronisationPlan;
import com.towermarsh.opendata.config.ConfigurationSynchronisationService;
import com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource;
import com.towermarsh.opendata.core.database.SQLServerResource;
import com.towermarsh.opendata.core.logging.LoggingManager;
import com.towermarsh.opendata.core.plugin.JdbcPluginRegistry;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Loads safe installed and release configuration views and exports protected
 * backups. Delegates synchronisation, editing and recovery to shared Core
 * services.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class ConfigurationManagementGateway {

    /**
     * Builds the effective runtime display without exposing database
     * credentials.
     *
     * @param databaseBacked whether settings are SQL-backed
     * @param runtime resolved runtime configuration
     * @return safe display entries
     */
    private static List<ConfigurationDisplayEntry> entries(
            boolean databaseBacked,
            ApplicationRuntimeConfiguration runtime) {
        var result = new ArrayList<ConfigurationDisplayEntry>();
        result.add(new ConfigurationDisplayEntry(
                "Application version", ApplicationInfo.current().version()));
        result.add(new ConfigurationDisplayEntry(
                "Runtime configuration source",
                databaseBacked ? "SQL Server application properties" : "Classpath properties"));
        result.add(new ConfigurationDisplayEntry(
                "Database driver", runtime.database().driverClass()));
        result.add(new ConfigurationDisplayEntry(
                "Database URL", ConfigurationDisplayMasker.MASKED_VALUE));
        result.add(new ConfigurationDisplayEntry(
                "Database user", runtime.database().user()));
        result.add(new ConfigurationDisplayEntry("Database password", ConfigurationDisplayMasker.MASKED_VALUE));
        result.add(new ConfigurationDisplayEntry(
                "Database pool name", runtime.database().poolName()));
        result.add(new ConfigurationDisplayEntry(
                "Database pool max total", Integer.toString(runtime.database().maxTotal())));
        result.add(new ConfigurationDisplayEntry(
                "Database pool max idle", Integer.toString(runtime.database().maxIdle())));
        result.add(new ConfigurationDisplayEntry(
                "Database pool min idle", Integer.toString(runtime.database().minIdle())));
        result.add(new ConfigurationDisplayEntry(
                "Database pool max wait",
                runtime.database().maxWait().toSeconds() + " seconds"));
        result.add(new ConfigurationDisplayEntry(
                "Database validation query", runtime.database().validationQuery()));
        result.add(new ConfigurationDisplayEntry(
                "Maximum parallel plugins",
                Integer.toString(runtime.execution().maxParallelPlugins())));
        result.add(new ConfigurationDisplayEntry(
                "Execution shutdown timeout",
                runtime.execution().shutdownTimeout().toSeconds() + " seconds"));
        result.add(new ConfigurationDisplayEntry(
                "Configured log directory", runtime.logging().directory().toString()));
        result.add(new ConfigurationDisplayEntry(
                "Active GUI log directory",
                LoggingManager.activeLogDirectory()
                        .map(path -> path.toString())
                        .orElse("Not initialised")));
        result.add(new ConfigurationDisplayEntry(
                "Log file size limit",
                Integer.toString(runtime.logging().fileLimitBytes()) + " bytes"));
        result.add(new ConfigurationDisplayEntry(
                "Rotating log file count", Integer.toString(runtime.logging().fileCount())));
        result.add(new ConfigurationDisplayEntry(
                "Append to existing log", runtime.logging().append() ? "Yes" : "No"));
        return List.copyOf(result);
    }

    /**
     * Creates the gateway delegating configuration operations to Core services.
     */
    public ConfigurationManagementGateway() {
    }

    /**
     * Loads application configuration and all registered plugins off the FX
     * thread.
     *
     * @return display snapshot and opaque editing baseline
     * @throws IOException on snapshot transaction failure
     */
    ConfigurationManagementSnapshot load() throws IOException {
        var bootstrap = new ApplicationBootstrapPropertiesLoader(new AesConfigurationPasswordCipher())
                .load(Map.of());
        var catalogue = new ClasspathConfigurationPropertiesSource();
        var releaseCatalogue = new ConfigurationCatalogue();
        var applicationDefaults = releaseCatalogue.applicationDefaults();
        var sections = new ArrayList<ConfigurationManagementSnapshot.Section>();
        ConfigurationEditSession session;
        try (var database = SQLServerResource.initialise(bootstrap.toDatabasePoolConfiguration())) {
            session = new ConfigurationEditService().capture(database, bootstrap.useDatabaseProperties());
            var source = new JdbcConfigurationPropertiesSource(database);
            var application = bootstrap.useDatabaseProperties()
                    ? source.loadApplicationProperties() : catalogue.loadApplicationProperties();
            sections.add(new ConfigurationManagementSnapshot.Section("application", "Application",
                    bootstrap.useDatabaseProperties() ? "SQL Server — stored properties" : "Classpath — stored properties",
                    ConfigurationManagementComparison.compare(application, applicationDefaults, true,
                            session.encryptedApplicationKeys())));
            var runtime = ApplicationRuntimeConfiguration.load(
                    bootstrap.useDatabaseProperties() ? source : catalogue, Map.of());
            var effective = entries(bootstrap.useDatabaseProperties(), runtime).stream()
                    .map(entry -> new ConfigurationManagementSnapshot.Row(entry.property(), entry.value(),
                            "—", "", "Effective", "Runtime configuration resolved by OpenData."))
                    .toList();
            sections.add(new ConfigurationManagementSnapshot.Section("effective", "Effective runtime",
                    "Resolved settings; active GUI log directory shown separately", effective));

            var packaged = releaseCatalogue.plugins().stream()
                    .collect(Collectors.toMap(descriptor -> descriptor.id(), descriptor -> descriptor));
            for (var plugin : new JdbcPluginRegistry(database).list()) {
                var release = packaged.get(plugin.id());
                var defaults = release == null ? Map.<String, String>of()
                        : releaseCatalogue.plugin(plugin.id()).properties();
                var summary = "Installed version " + plugin.configurationVersion()
                        + (release == null ? " • No packaged definition"
                                : " • Release version " + release.configurationVersion())
                        + (plugin.enabled() ? " • Enabled" : " • Disabled");
                sections.add(new ConfigurationManagementSnapshot.Section("plugin:" + plugin.id(),
                        plugin.displayName() + " (" + plugin.id() + ")", summary,
                        ConfigurationManagementComparison.compare(source.loadPluginProperties(plugin.id()), defaults, false)));
            }
        }
        return new ConfigurationManagementSnapshot(sections, session);
    }

    /**
     * Exports the entire packaged catalogue, not installed configuration.
     *
     * @param directory new catalogue directory
     * @return created directory
     * @throws IOException if export fails
     */
    Path exportDefaults(Path directory) throws IOException {
        return new ConfigurationDefaultsExporter().export(directory, true, List.of(), true);
    }

    /**
     * Backs up all installed application and plugin configuration.
     *
     * @param directory new backup directory
     * @return verified encrypted backup directory
     * @throws IOException on backup I/O failure
     */
    Path backup(Path directory) throws IOException {
        return new ConfigurationBackupService().export(directory, true, List.of(), true);
    }

    /**
     * Creates a synchronisation preview for the selected navigation scope.
     *
     * @param scope application, plugins, or a plugin-prefixed scope
     * @return validated opaque plan
     * @throws IOException on snapshot failure
     */
    ConfigurationSynchronisationPlan previewSynchronisation(String scope) throws IOException {
        return new ConfigurationSynchronisationService().preview("application".equals(scope),
                scope.startsWith("plugin:") ? List.of(scope.substring(7)) : List.of(),
                "plugins".equals(scope));
    }

    /**
     * Commits the exact confirmed plan with automatic encrypted backup.
     *
     * @param plan confirmed preview
     * @return backup directory, or empty for no changes
     * @throws IOException on backup or transaction failure
     */
    Optional<Path> synchronise(ConfigurationSynchronisationPlan plan) throws IOException {
        return new ConfigurationSynchronisationService().apply(plan);
    }

    /**
     * Validates and persists pending ordinary edits against the captured
     * baseline.
     *
     * @param session captured editing session
     * @param scope selected configuration scope
     * @param pending proposed property values
     * @return verified backup directory, or empty for no changes
     * @throws IOException on backup or transaction failure
     */
    Optional<Path> apply(ConfigurationEditSession session, String scope,
            Map<String, String> pending) throws IOException {
        return new ConfigurationEditService().apply(session, scope, pending);
    }

    /**
     * Authenticates and previews restoration of the selected installed scope.
     *
     * @param scope application, plugins or an individual plugin
     * @param directory source backup directory
     * @return opaque recovery preview
     * @throws IOException on backup or snapshot failure
     */
    ConfigurationRecoveryPlan previewRestore(String scope, Path directory) throws IOException {
        return new ConfigurationRecoveryService().previewRestore(directory, "application".equals(scope),
                scope.startsWith("plugin:") ? List.of(scope.substring(7)) : List.of(),
                "plugins".equals(scope));
    }

    /**
     * Previews resetting supported installed values in the selected scope.
     *
     * @param scope selected configuration scope
     * @return opaque recovery preview
     * @throws IOException on snapshot failure
     */
    ConfigurationRecoveryPlan previewReset(String scope) throws IOException {
        return new ConfigurationRecoveryService().previewReset("application".equals(scope),
                scope.startsWith("plugin:") ? List.of(scope.substring(7)) : List.of(),
                "plugins".equals(scope));
    }

    /**
     * Applies an explicitly confirmed recovery preview.
     *
     * @param plan confirmed preview
     * @return verified pre-change backup or empty for no changes
     * @throws IOException on backup or transaction failure
     */
    Optional<Path> recover(ConfigurationRecoveryPlan plan) throws IOException {
        return new ConfigurationRecoveryService().apply(plan);
    }

}
