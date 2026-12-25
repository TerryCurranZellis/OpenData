/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
/**
 * Application, execution, logging, database-pool and override configuration with strict UTF-8 file and resource decoding.
 * Database-backed configuration uses national string bindings for Unicode values, names and descriptions.
 *
 * <h2>Classes</h2>
 * <p>Configuration failures use {@link com.towermarsh.opendata.exception.ConfigurationException} from API.</p>
 * <ul>
 * <li>{@link ApplicationBootstrapPropertiesLoader} &mdash; Loads and stores the minimal bootstrap application properties file.</li>
 * <li>{@link ApplicationPropertyValues} &mdash; Typed, case-insensitive access to application configuration properties.</li>
 * <li>{@link ClasspathConfigurationPropertiesSource} &mdash; Loads configuration properties from packaged classpath resources.</li>
 * <li>{@link ConfigurationValidation} &mdash; Adapts shared validation to core configuration exceptions.</li>
 * <li>{@link ConfigurationRecoveryService} &mdash; Authenticated restore and operational reset workflow.</li>
 * <li>{@link ConfigurationRecoveryPlan} &mdash; Opaque confirmed recovery preview.</li>
 * <li>{@link ConfigurationRecoveryPlanner} &mdash; Validates same-database recovery and default reset.</li>
 * <li>{@link ConfigurationBackupDecoder} &mdash; Strict authenticated snapshot decoder.</li>
 * <li>{@link ConfigurationEditSession} &mdash; Opaque baseline for ordinary configuration edits.</li>
 * <li>{@link ConfigurationEditPolicy} &mdash; Conservative operational property editing policy.</li>
 * <li>{@link ConfigurationEditService} &mdash; Validated transactional property updates with encrypted backup.</li>
 * <li>{@link ConfigurationSynchronisationService} &mdash; Shared preview and guarded synchronisation workflow.</li>
 * <li>{@link ConfigurationSynchronisationPlan} &mdash; Opaque validated plan and safe key-level report.</li>
 * <li>{@link ConfigurationSynchronisationPlanner} &mdash; Provider and application validation before persistence.</li>
 * <li>{@link ConfigurationMigrationRegistry} &mdash; Explicit supported configuration-version transitions.</li>
 * <li>{@link ConfigurationBackupService} &mdash; Exports encrypted, verified installed configuration backups.</li>
 * <li>{@link ConfigurationBackupFile} &mdash; Authenticated AES backup container and verification.</li>
 * <li>{@link JdbcConfigurationSnapshotStore} &mdash; Transactional configuration snapshots and guarded synchronisation, ordinary property updates and recovery.</li>
 * <li>{@link ConfigurationCatalogue} &mdash; Authoritative release defaults.</li>
 * <li>{@link ConfigurationDefaultsExporter} &mdash; Exports selected release defaults without database access.</li>
 * <li>{@link ConfigurationMergePlanner} &mdash; Pure additive merge and timeout alias migration planning.</li>
 * <li>{@link ConfigurationInspectionService} &mdash; Read-only installed configuration preview.</li>
 * <li>{@link ConfigurationPropertyReader} &mdash; Shared properties decoding and case-insensitive key normalisation.</li>
 * <li>{@link ConfigurationMaintenance} &mdash; Shared installation guard and automatic backup paths.</li>
 * <li>{@link ConfigurationValueProtection} &mdash; Shared diagnostic masking rules.</li>
 * <li>{@link ConfigurationRegistrationPlanner} &mdash; Plans additive installation seeding without replacing existing configuration.</li>
 * <li>{@link ConfigurationRegistrationService} &mdash; Insert-only registration, initial catalogue seeding and verified backups.</li>
 * <li>{@link HttpTimeoutProperties} &mdash; Normalises HTTP timeout aliases and configuration-layer precedence.</li>
 * <li>{@link JdbcConfigurationPropertiesSource} &mdash; Loads and stores configuration properties in SQL Server.</li>
 * <li>{@link PluginConfigurationDirectoryScanner} &mdash; Locates plugin definition property files in OpenData configuration folders.</li>
 * <li>{@link PluginDefinitionValidator} &mdash; Validates structural and cross-reference rules for plugin definitions.</li>
 * <li>{@link PluginRegistrationResolver} &mdash; Resolves validated plugin registrations from packaged or external properties.</li>
 * <li>{@link PropertiesFileConfigurationPropertiesSource} &mdash; Reads one plugin definition from an external UTF-8 properties file.</li>
 * <li>{@link PropertiesPluginDefinitionLoader} &mdash; Parses plugin definitions from the selected configuration source.</li>
 * <li>{@link AesConfigurationPasswordCipher} &mdash; Encrypts bootstrap passwords using AES-256-GCM and an external key file.</li>
 * </ul>
 *
 * <h2>Records</h2>
 * <ul>
 * <li>{@link ConfigurationDatabaseSnapshot} &mdash; Internal raw configuration snapshot with encryption flags and registry metadata.</li>
 * <li>{@link ApplicationBootstrapProperties} &mdash; Minimal bootstrap properties required before database-backed configuration can be loaded.</li>
 * <li>{@link ApplicationRuntimeConfiguration} &mdash; Application-level settings loaded before plugin execution.</li>
 * <li>{@link DatabasePoolConfiguration} &mdash; SQL Server and Apache DBCP pool settings.</li>
 * <li>{@link ExecutionConfiguration} &mdash; Bounded plugin executor settings.</li>
 * <li>{@link LoggingConfiguration} &mdash; java.util.logging file-handler settings.</li>
 * <li>{@link PluginRegistration} &mdash; Validated plugin metadata and the complete property set to persist.</li>
 * </ul>
 *
 * <h2>Interfaces</h2>
 * <ul>
 * <li>{@link ConfigurationPasswordCipher} &mdash; Encrypts and decrypts configuration secrets stored in properties.</li>
 * <li>{@link ConfigurationPropertiesSource} &mdash; Loads application and plugin property sets from one backing store.</li>
 * <li>{@link PluginDefinitionLoader} &mdash; Loads a structured plugin definition from a storage-specific representation.</li>
 * </ul>
 *
 * @author Terry Curran
 * @version 4.6.0
 *
 * <p><b>Version 4 bootstrap:</b> {@link ApplicationBootstrapPropertiesLoader} reads the
 * init switch; {@link AesConfigurationPasswordCipher} uses security.aes-key-file.</p>
 */
package com.towermarsh.opendata.config;
