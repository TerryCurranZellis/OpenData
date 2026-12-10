# Java source and Javadoc inventory

**Baseline:** `367e96019035017e22206ef9fd1c966d3b4e3561` (main)  
**Target:** 4.5.0 — ADR-0069 Phase 6.0  
**Status:** Draft for review; no implementation authorised.  
**Date:** 10 December 2026

## Coverage
Repository tree is complete; source paths are inventoried, not all bodies inspected. Javadoc index contains 3019 entries, of which 1591 are method entries excluding constructors (including generated accessors and compiler-generated methods). Index currency relative to every source file has not been independently verified. Private methods absent from Javadoc require source review.

| Source root | Java files (including descriptors) |
|---|---:|
| docs | 25 |
| opendata-api | 53 |
| opendata-common | 31 |
| opendata-core | 158 |
| opendata-launcher | 2 |
| opendata-plugins | 122 |

## Production and template source paths
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/ExamplePlugin.java`
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/ExamplePluginConfiguration.java`
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/ExampleRecord.java`
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/ExampleRepository.java`
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/ExampleSourceClient.java`
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/ExampleTransformer.java`
- `docs/examples/example-plugin/src/main/java/com/towermarsh/opendata/plugin/example/package-info.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/ExampleConfiguration.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/ExampleFinalise.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/ExampleInitialise.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/ExamplePlugin.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/extract/ExampleDownloader.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/extract/ExampleExtractor.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/extract/package-info.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/load/ExampleLoad.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/load/ExampleLoadResult.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/load/ExampleLoader.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/load/package-info.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/package-info.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/transform/ExampleTransformer.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/transform/model/ExampleRecord.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/transform/model/package-info.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/transform/package-info.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/transform/validate/ExampleValidator.java`
- `docs/templates/plugin-java/src/main/java/com/towermarsh/opendata/plugin/example/transform/validate/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/AuthenticationType.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/CredentialLocation.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/CredentialReference.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/DatasetFormat.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/DownloadStrategyType.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/EndpointType.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/HttpMethod.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/HttpTimeoutProperty.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/LinkDiscoveryDefinition.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/PluginDefinition.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/PluginDirectoryProperty.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/PluginEndpointDefinition.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/PluginPropertyDefinition.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/PluginPropertyType.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/config/model/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/DatabaseAccessException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/DatabaseException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/DatabasePoolSnapshot.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/DatabaseResourceManager.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/SqlBatchParser.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/UnavailableDatabaseResourceManager.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/database/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/domain/energy/PaymentMethod.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/domain/energy/TariffType.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/domain/energy/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/domain/weather/WmoWeatherCode.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/domain/weather/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/ConfigurationException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/DiscoveryException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/DownloadException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/ImportException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/OpenDataException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/PluginException.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/exception/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/ApplicationIdentity.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/CollectionCopies.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/DiscoveryTextNormalizer.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/DurationFormatter.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/ExceptionMessages.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/HttpRequests.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/HttpRetryPolicy.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/PropertyParsers.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/SqlNames.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/ValidationRules.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/foundation/package-info.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/OpenDataPlugin.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/PluginDescriptor.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/PluginExecutionContext.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/PluginLogContext.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/PluginMetrics.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/PluginRegistrar.java`
- `opendata-api/src/main/java/com/towermarsh/opendata/plugin/package-info.java`
- `opendata-api/src/main/java/module-info.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/csv/CsvFields.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/csv/CsvRecordReader.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/csv/package-info.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/SqlResourcePluginRegistrar.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/SqlScriptExecutor.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/AbstractJdbcUpsertAdapter.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcBatchExecutor.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcCompletedFileKeys.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcConnectionCleanup.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcStatementBinder.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcTransaction.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcTransactionTemplate.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcTransactions.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcUpsertAdapter.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcUpsertExecutor.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/JdbcUpsertResult.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/jdbc/package-info.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/common/database/package-info.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/download/strategy/DirectHttpDownloadStrategy.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/download/strategy/HtmlLinkDiscoveryStrategy.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/download/strategy/HtmlLinkResolver.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/download/strategy/HttpRequestHeaders.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/download/strategy/ResolvedDownload.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/download/strategy/package-info.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/util/DateTimeParsers.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/util/FileArchives.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/util/PathDigestSupport.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/util/package-info.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/validation/PluginPropertyValues.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/validation/ValueParser.java`
- `opendata-common/src/main/java/com/towermarsh/opendata/validation/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/OpenData.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/app/ApplicationInfo.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/app/ExecutionStatus.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/app/OpenDataApplication.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/app/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/cli/CommandLineArguments.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/cli/CommandLineArgumentsProcessor.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/cli/CommandLineProcessingException.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/cli/PluginCommand.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/cli/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/AesConfigurationPasswordCipher.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ApplicationBootstrapProperties.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ApplicationBootstrapPropertiesLoader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ApplicationPropertyValues.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ApplicationRuntimeConfiguration.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ClasspathConfigurationPropertiesSource.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationBackupDecoder.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationBackupFile.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationBackupService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationCatalogue.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationDatabaseSnapshot.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationDefaultsExporter.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationEditPolicy.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationEditService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationEditSession.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationInspectionService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationMaintenance.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationMergePlanner.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationMigrationRegistry.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationPasswordCipher.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationPropertiesSource.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationPropertyReader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationRecoveryPlan.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationRecoveryPlanner.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationRecoveryService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationRegistrationPlanner.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationRegistrationService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationSynchronisationPlan.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationSynchronisationPlanner.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationSynchronisationService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationValidation.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ConfigurationValueProtection.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/DatabasePoolConfiguration.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/ExecutionConfiguration.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/HttpTimeoutProperties.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/JdbcConfigurationPropertiesSource.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/JdbcConfigurationSnapshotStore.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/LoggingConfiguration.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PluginConfigurationDirectoryScanner.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PluginDefinitionLoader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PluginDefinitionValidator.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PluginRegistration.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PluginRegistrationResolver.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PropertiesFileConfigurationPropertiesSource.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/PropertiesPluginDefinitionLoader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/config/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/DatabaseConnectionManager.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/DatabaseHealthCheck.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/DatabaseRepository.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/SQLServerResource.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/SqlServerRepository.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/audit/IngestionAuditRepository.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/audit/IngestionRunCompletion.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/audit/IngestionStatus.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/audit/SourceFileMetadata.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/audit/SqlServerIngestionAuditRepository.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/audit/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/database/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/logging/ContextualLogFormatter.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/logging/LoggingManager.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/logging/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/ClasspathPluginRegistry.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/JdbcPluginRegistry.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/JdbcPluginRunAudit.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/NoOpPluginRunAudit.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginExceptionHandler.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginExecutionCoordinator.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginExecutionSummary.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginExecutionSupport.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginFactory.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginFailureReport.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginRegistrarLocator.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginRegistry.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginRegistryException.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginRunAudit.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginRunResult.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginRunStatus.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginSelectionResolver.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/PluginThreadFactory.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/ReflectionPluginFactory.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/ResolvedPlugin.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/core/plugin/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/DiscoveredLink.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/DiscoveredLinkSelector.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/HighestScoringLinkSelector.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/HtmlLinkDiscoverer.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/JsoupHtmlLinkDiscoverer.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/LinkDiscoveryRequest.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/discovery/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/download/DataDownloader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/download/DownloadResult.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/download/HttpDataDownloader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/download/HttpDownloadOptions.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/download/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/etl/ExtractService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/etl/LoadService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/etl/TransformService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/etl/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/ConfigurationDisplayEntry.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/ConfigurationDisplayMasker.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/ConfigurationManagementComparison.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/ConfigurationManagementController.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/ConfigurationManagementGateway.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/ConfigurationManagementSnapshot.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/GuiLauncher.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/InitialisationWizard.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/JavaFxLogHandler.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/LogSnapshot.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/LogViewerService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataAboutApplication.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataDialogs.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataExecutionWindow.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataGuiApplication.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataHelpContent.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataHelpLauncher.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataInformationDialogs.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataMainController.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/OpenDataSplashScreen.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginAdministrationGateway.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginDetailGateway.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginExecutionGateway.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginRegistrationCandidate.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginRow.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginSelectionSupport.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginTableDataLoader.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginTableDataService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/PluginTableEntry.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/gui/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/model/DataFile.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/model/DataSourceDefinition.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/model/DatasetDefinition.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/model/ImportResult.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/model/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/CsvDataParser.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/CsvParserOptions.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/DataFormat.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/DataParser.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/DataParserFactory.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/ExcelDataParser.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/ExcelParserOptions.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/JsonDataParser.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/parser/package-info.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/setup/InitialisationRequest.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/setup/InitialisationService.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/setup/SqlServerInitialiser.java`
- `opendata-core/src/main/java/com/towermarsh/opendata/setup/package-info.java`
- `opendata-core/src/main/java/module-info.java`
- `opendata-launcher/src/main/java/com/towermarsh/opendata/launcher/OpenDataLauncher.java`
- `opendata-launcher/src/main/java/com/towermarsh/opendata/launcher/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoCkanClient.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoCsv.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoExtraction.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoResource.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoResourceDownloader.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoResourceReader.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/NesoSettings.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electric/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/ElectricDemandFinalise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/ElectricDemandInitialise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/ElectricDemandPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/RegisterPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/extract/ElectricDemandExtract.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/load/ElectricDemandLoad.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/transform/DemandRecord.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/transform/ElectricDemandTransform.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricdemand/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/ElectricSupplyFinalise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/ElectricSupplyInitialise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/ElectricSupplyPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/RegisterPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/extract/ElectricSupplyExtract.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/load/ElectricSupplyLoad.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/transform/ElectricSupplyTransform.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/transform/GenerationMixRecord.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/electricsupply/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/OctopusConfiguration.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/OctopusFinalise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/OctopusInitialise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/OctopusPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/RegisterPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/extract/ExtractedOctopusStatement.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/extract/PdfTextExtractor.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/load/ElectricityRecordUpsertAdapter.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/load/GasRecordUpsertAdapter.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/load/OctopusBillingTarget.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/OctopusParseResult.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/OctopusStatementParser.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/model/BillingRecordValidation.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/model/ElectricityRecord.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/model/GasRecord.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/model/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/common/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/extract/OctopusExtract.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/extract/OctopusProcessedFileRepository.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/load/OctopusLoad.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/load/OctopusPersistenceRepository.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/load/OctopusPersistenceResult.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/transform/OctopusTransform.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopus/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentConfiguration.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentFinalise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentInitialise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/RegisterPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/extract/ExtractedOctopusAdjustment.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/extract/OctopusAdjustmentExtract.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/extract/OctopusAdjustmentProcessedFileRepository.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/load/OctopusAdjustmentLoad.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/load/OctopusAdjustmentPersistenceRepository.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/load/OctopusAdjustmentPersistenceResult.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/transform/OctopusAdjustmentParseResult.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/transform/OctopusAdjustmentTransform.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/octopusadjustment/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/OfgemConfiguration.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/OfgemFinalise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/OfgemInitialise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/OfgemPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/RegisterPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/extract/OfgemPriceCapWorkbookExtractor.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/extract/OfgemWorkbookDownloader.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/load/OfgemLoad.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/load/OfgemPersistenceRepository.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/load/OfgemPersistenceResult.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/OfgemConsumptionBasis.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPaymentMethod.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPriceCapLevel.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPriceCapPeriod.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPriceCapWorkbookData.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/OfgemRegion.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/validate/OfgemWorkbookDataValidator.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/ofgem/transform/validate/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoConfiguration.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoFinalise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoInitialise.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/RegisterPlugin.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/extract/OpenMeteoDownloader.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/extract/OpenMeteoExtract.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/extract/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/load/OpenMeteoLoad.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/load/OpenMeteoPersistenceResult.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/load/OpenMeteoRepository.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/load/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoResponse.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoResponseExtractor.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoTransform.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoTransformer.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/model/DailyWeatherRecord.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/model/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/package-info.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/validate/OpenMeteoResponseValidator.java`
- `opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/openmeteo/transform/validate/package-info.java`

## Indexed methods by declaring type
### com.towermarsh.opendata.app.ApplicationInfo

- `copyright()`
- `current()`
- `description()`
- `equals(Object)`
- `hashCode()`
- `licence()`
- `productName()`
- `runtime()`
- `slogan()`
- `toString()`
- `version()`

### com.towermarsh.opendata.app.ExecutionStatus

- `displayName()`
- `statusCode()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.app.OpenDataApplication

- `administerSelected(CommandLineArguments, JdbcPluginRegistry, OpenDataApplication.AdministrationAction)`
- `configurationManagement(CommandLineArguments)`
- `noteIgnoredParallelism(CommandLineArguments)`
- `printPluginConfiguration(CommandLineArguments, DatabaseResourceManager, JdbcPluginRegistry)`
- `printRegisteredPlugins(JdbcPluginRegistry)`
- `registerPlugins(CommandLineArguments, ApplicationBootstrapProperties, ApplicationBootstrapPropertiesLoader, ConfigurationPasswordCipher, DatabaseResourceManager, JdbcPluginRegistry)`
- `requireDatabasePassword(ApplicationBootstrapProperties, CommandLineArguments)`
- `runPlugins(CommandLineArguments, ApplicationBootstrapProperties, DatabaseResourceManager, JdbcPluginRegistry)`
- `start(CommandLineArguments, CommandLineArgumentsProcessor)`

### com.towermarsh.opendata.app.OpenDataApplication.AdministrationAction

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.cli.CommandLineArguments

- `aboutRequested()`
- `allPluginsRequested()`
- `applicationSelected()`
- `command()`
- `configurationDirectory()`
- `configurationManagementRequested()`
- `confirmed()`
- `detailRequested()`
- `disableRequested()`
- `dryRun()`
- `enableRequested()`
- `equals(Object)`
- `executeRequested()`
- `guiRequested()`
- `hashCode()`
- `helpRequested()`
- `informationalRequest()`
- `listPluginsRequested()`
- `parallelism()`
- `pluginFile()`
- `pluginIds()`
- `registerRequested()`
- `runRequested()`
- `toString()`
- `unregisterRequested()`
- `verbose()`

### com.towermarsh.opendata.cli.CommandLineArgumentsProcessor

- `addToken(List, StringBuilder)`
- `booleanCount(boolean...)`
- `containsWhitespace(String)`
- `createOptions()`
- `launchGuiByDefault(String[])`
- `normaliseArguments(String[])`
- `parse(String[])`
- `parsePluginIds(CommandLine)`
- `printHelp(PrintWriter)`
- `toArguments(CommandLine)`
- `validateConfigurationCommand(PluginCommand, boolean, boolean, boolean, boolean, boolean, boolean, boolean, boolean)`

### com.towermarsh.opendata.cli.PluginCommand

- `configurationManagement()`
- `configurationPreviewSupported()`
- `displayName()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.common.csv.CsvFields

- `field(CSVRecord, String...)`
- `nullable(CSVRecord, Predicate, Function, String...)`

### com.towermarsh.opendata.common.csv.CsvRecordReader

- `read(Path, CSVFormat, Function, Predicate)`

### com.towermarsh.opendata.common.database.jdbc.AbstractJdbcUpsertAdapter

- `bindInsert(PreparedStatement, T, C)`
- `bindKey(PreparedStatement, T, int)`
- `bindUpdate(PreparedStatement, T, C)`
- `exists(Connection, T, C)`
- `insert(Connection, T, C)`
- `update(Connection, T, C)`

### com.towermarsh.opendata.common.database.jdbc.JdbcBatchExecutor

- `addCounts(int, int)`
- `count(int[])`
- `execute(Connection, String, Iterable, int, JdbcStatementBinder)`

### com.towermarsh.opendata.common.database.jdbc.JdbcCompletedFileKeys

- `key(String, String)`
- `read(DatabaseResourceManager, String, String, String)`

### com.towermarsh.opendata.common.database.jdbc.JdbcConnectionCleanup

- `cleanup(Connection)`

### com.towermarsh.opendata.common.database.jdbc.JdbcStatementBinder

- `bind(PreparedStatement, T)`

### com.towermarsh.opendata.common.database.jdbc.JdbcTransaction

- `execute(Connection)`

### com.towermarsh.opendata.common.database.jdbc.JdbcTransactions

- `execute(Connection, JdbcTransaction, JdbcConnectionCleanup)`
- `restore(Connection, JdbcConnectionCleanup, boolean)`
- `suppress(Throwable, Throwable)`

### com.towermarsh.opendata.common.database.jdbc.JdbcTransactionTemplate

- `execute(String, JdbcTransaction)`
- `execute(String, JdbcTransaction, JdbcConnectionCleanup)`

### com.towermarsh.opendata.common.database.jdbc.JdbcUpsertAdapter

- `exists(Connection, T, C)`
- `insert(Connection, T, C)`
- `update(Connection, T, C)`

### com.towermarsh.opendata.common.database.jdbc.JdbcUpsertExecutor

- `bindNullableDecimals(PreparedStatement, int, List)`
- `execute(Connection, Iterable, C, JdbcUpsertAdapter)`
- `executePrepared(List, PluginExecutionContext, String, String, JdbcStatementBinder, JdbcStatementBinder, Logger, String)`
- `executeStatements(Connection, Iterable, String, String, JdbcStatementBinder, JdbcStatementBinder)`

### com.towermarsh.opendata.common.database.jdbc.JdbcUpsertResult

- `equals(Object)`
- `hashCode()`
- `inserted()`
- `plus(JdbcUpsertResult)`
- `processed()`
- `toString()`
- `updated()`

### com.towermarsh.opendata.common.database.SqlResourcePluginRegistrar

- `pluginId()`
- `register(DatabaseResourceManager)`

### com.towermarsh.opendata.common.database.SqlScriptExecutor

- `execute(Connection, String, String)`
- `executeResource(DatabaseResourceManager, ClassLoader, String)`

### com.towermarsh.opendata.config.AesConfigurationPasswordCipher

- `decrypt(String)`
- `encrypt(String)`
- `isEncrypted(String)`
- `keyFileFromClasspath()`
- `keyFileFromProperties(Path)`
- `loadKey()`
- `rejectLegacyRsaValue(String)`
- `resolveKeyFile()`

### com.towermarsh.opendata.config.ApplicationBootstrapProperties

- `applicationVersion()`
- `databasePassword()`
- `databaseUrl()`
- `databaseUser()`
- `equals(Object)`
- `hashCode()`
- `merge(Map)`
- `toDatabasePoolConfiguration()`
- `toFileValues(String)`
- `toString()`
- `useDatabaseProperties()`
- `withDatabasePassword(String)`
- `withUseDatabaseProperties(boolean)`

### com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader

- `completeInitialisation(ApplicationBootstrapProperties, Path)`
- `filePath()`
- `initialisationRequested()`
- `load(Map)`
- `openPackagedResource()`
- `readProperties()`
- `store(ApplicationBootstrapProperties)`
- `storeInternal(ApplicationBootstrapProperties, Path)`

### com.towermarsh.opendata.config.ApplicationPropertyValues

- `bool(String, boolean)`
- `contains(String)`
- `duration(String, Duration)`
- `integer(String, int)`
- `parse(String, T, Function, String)`
- `requiredText(String)`
- `text(String, String)`

### com.towermarsh.opendata.config.ApplicationRuntimeConfiguration

- `database()`
- `defaultPropertyValues()`
- `equals(Object)`
- `execution()`
- `hashCode()`
- `load(ConfigurationPropertiesSource, Map)`
- `load(Map)`
- `logging()`
- `toString()`

### com.towermarsh.opendata.config.ClasspathConfigurationPropertiesSource

- `loadApplicationProperties()`
- `loadPluginProperties(String)`
- `loadRequiredResource(String, boolean)`

### com.towermarsh.opendata.config.ConfigurationBackupDecoder

- `bool(Map, String)`
- `decode(Map)`
- `invalid()`
- `required(Map, String)`

### com.towermarsh.opendata.config.ConfigurationBackupFile

- `read(Path)`
- `verify(Path, ConfigurationDatabaseSnapshot)`
- `write(Path, ConfigurationDatabaseSnapshot)`

### com.towermarsh.opendata.config.ConfigurationBackupFile.DecodedBackup

- `createdAt()`
- `equals(Object)`
- `hashCode()`
- `snapshot()`
- `toString()`
- `version()`

### com.towermarsh.opendata.config.ConfigurationBackupService

- `export(Path, boolean, List, boolean)`

### com.towermarsh.opendata.config.ConfigurationCatalogue

- `applicationDefaults()`
- `plugin(String)`
- `plugins()`

### com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot

- `allPlugins()`
- `application()`
- `applicationIncluded()`
- `database()`
- `equals(Object)`
- `hashCode()`
- `payload()`
- `plugins()`
- `server()`
- `toString()`

### com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.PluginState

- `descriptor()`
- `equals(Object)`
- `hashCode()`
- `properties()`
- `toString()`

### com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.StoredProperty

- `encrypted()`
- `equals(Object)`
- `hashCode()`
- `toString()`
- `value()`

### com.towermarsh.opendata.config.ConfigurationDefaultsExporter

- `deleteStaging(Path)`
- `export(Path, boolean, List, boolean)`
- `validateId(String)`
- `validateReleaseValues(Map)`
- `write(Path, Map)`

### com.towermarsh.opendata.config.ConfigurationEditPolicy

- `canEdit(String, String)`
- `original(String, String)`
- `safeValue(String)`
- `type(String, String)`

### com.towermarsh.opendata.config.ConfigurationEditService

- `apply(ConfigurationEditSession, String, Map)`
- `capture(DatabaseResourceManager, boolean)`
- `validate(ConfigurationEditSession, String, Map)`

### com.towermarsh.opendata.config.ConfigurationEditSession

- `acceptsOrdinaryValue(String)`
- `canEdit(String, String, String)`
- `encryptedApplicationKeys()`
- `policy()`
- `scope(String)`
- `type(String, String)`

### com.towermarsh.opendata.config.ConfigurationInspectionService

- `inspect(boolean, List, boolean)`

### com.towermarsh.opendata.config.ConfigurationMaintenance

- `backupTarget(Path, String)`
- `bootstrap(ConfigurationPasswordCipher, boolean)`

### com.towermarsh.opendata.config.ConfigurationMergePlanner

- `application(Map, Map)`
- `plugin(Map, Map)`
- `preserveTimeoutSensitivity(Map, Map)`
- `validateAliases(Map)`

### com.towermarsh.opendata.config.ConfigurationMigrationRegistry

- `validate(String, int, int)`

### com.towermarsh.opendata.config.ConfigurationPasswordCipher

- `decrypt(String)`
- `encrypt(String)`
- `isEncrypted(String)`

### com.towermarsh.opendata.config.ConfigurationPropertiesSource

- `loadApplicationProperties()`
- `loadPluginProperties(String)`

### com.towermarsh.opendata.config.ConfigurationPropertyReader

- `normaliseKey(String)`
- `read(Reader)`

### com.towermarsh.opendata.config.ConfigurationRecoveryPlan

- `after()`
- `before()`
- `hasChanges()`
- `operation()`
- `report()`

### com.towermarsh.opendata.config.ConfigurationRecoveryPlanner

- `describe(List, Map, Map)`
- `plan(ConfigurationDatabaseSnapshot, Map, Map, String)`
- `reset(ConfigurationDatabaseSnapshot)`
- `restore(ConfigurationDatabaseSnapshot, ConfigurationDatabaseSnapshot, ConfigurationPasswordCipher)`
- `validateApplication(Map, ConfigurationPasswordCipher)`
- `validatePlugin(ConfigurationDatabaseSnapshot.PluginState, ConfigurationDatabaseSnapshot.PluginState, PluginRegistration)`

### com.towermarsh.opendata.config.ConfigurationRecoveryService

- `apply(ConfigurationRecoveryPlan)`
- `capture(ConfigurationPasswordCipher, boolean, List, boolean)`
- `previewReset(boolean, List, boolean)`
- `previewRestore(Path, boolean, List, boolean)`

### com.towermarsh.opendata.config.ConfigurationRegistrationPlanner

- `backupScope(ConfigurationDatabaseSnapshot)`
- `plan(ConfigurationDatabaseSnapshot, ApplicationBootstrapProperties, List, ConfigurationPasswordCipher, boolean)`
- `requireMatch(Map, String, String)`
- `seed(Map, ApplicationBootstrapProperties, ConfigurationPasswordCipher)`

### com.towermarsh.opendata.config.ConfigurationRegistrationService

- `backupTarget(String)`
- `execute(ApplicationBootstrapProperties, List, boolean, Consumer, Consumer)`
- `initialise(ApplicationBootstrapProperties, List, Consumer, Consumer)`
- `register(ApplicationBootstrapProperties, List)`

### com.towermarsh.opendata.config.ConfigurationSynchronisationPlan

- `applicationAdditions()`
- `expected()`
- `hasChanges()`
- `plugins()`
- `report()`

### com.towermarsh.opendata.config.ConfigurationSynchronisationPlanner

- `describe(List, String, Map, Map, Map)`
- `plan(ConfigurationDatabaseSnapshot)`
- `plugin(ConfigurationDatabaseSnapshot.PluginState, PluginRegistration)`
- `protectedDefault(String, Map)`
- `validateApplication(Map)`
- `validateProvider(PluginDescriptor, PluginDefinition)`

### com.towermarsh.opendata.config.ConfigurationSynchronisationService

- `apply(ConfigurationSynchronisationPlan)`
- `preview(boolean, List, boolean)`

### com.towermarsh.opendata.config.ConfigurationValidation

- `requireText(String, String)`

### com.towermarsh.opendata.config.ConfigurationValueProtection

- `containsSecretMarker(String)`
- `shouldMask(String, Map)`

### com.towermarsh.opendata.config.DatabasePoolConfiguration

- `driverClass()`
- `equals(Object)`
- `hashCode()`
- `jdbcUrl()`
- `maxIdle()`
- `maxTotal()`
- `maxWait()`
- `minIdle()`
- `password()`
- `poolName()`
- `toString()`
- `user()`
- `validationQuery()`

### com.towermarsh.opendata.config.ExecutionConfiguration

- `equals(Object)`
- `hashCode()`
- `maxParallelPlugins()`
- `shutdownTimeout()`
- `toString()`

### com.towermarsh.opendata.config.HttpTimeoutProperties

- `canonicalise(Map)`
- `overlay(Map, Map)`
- `prefix(String)`

### com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource

- `inTransaction(Connection, JdbcConfigurationPropertiesSource.SqlWork)`
- `loadApplicationProperties()`
- `loadPluginProperties(String)`
- `readApplicationProperties()`
- `readPluginProperties(String)`
- `saveApplicationProperties(Map, List)`
- `savePluginProperties(String, Map)`

### com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource.SqlWork

- `run()`

### com.towermarsh.opendata.config.JdbcConfigurationSnapshotStore

- `applyEdits(ConfigurationDatabaseSnapshot, String, Map, Path, ConfigurationBackupFile)`
- `capture(boolean, List, boolean)`
- `insertApplication(Connection, Map)`
- `insertPlugins(Connection, Map)`
- `insertRegistration(Connection, ConfigurationDatabaseSnapshot.PluginState)`
- `read(Connection, boolean, List, boolean)`
- `recover(ConfigurationRecoveryPlan, Path, ConfigurationBackupFile, ConfigurationPasswordCipher)`
- `recoverApplication(Connection, Map, Map)`
- `recoverRegistry(Connection, PluginDescriptor)`
- `registerNew(ConfigurationDatabaseSnapshot, ConfigurationDatabaseSnapshot, Optional, ConfigurationBackupFile)`
- `requireOne(int)`
- `synchronise(ConfigurationSynchronisationPlan, Path, ConfigurationBackupFile)`
- `transaction(JdbcConfigurationSnapshotStore.TransactionWork)`
- `updateEditedValues(Connection, String, Map)`
- `updatePlugin(Connection, ConfigurationDatabaseSnapshot.PluginState, ConfigurationDatabaseSnapshot.PluginState)`

### com.towermarsh.opendata.config.JdbcConfigurationSnapshotStore.TransactionWork

- `run(Connection)`

### com.towermarsh.opendata.config.LoggingConfiguration

- `append()`
- `directory()`
- `equals(Object)`
- `fileCount()`
- `fileLimitBytes()`
- `hashCode()`
- `toString()`

### com.towermarsh.opendata.config.model.AuthenticationType

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.CredentialLocation

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.CredentialReference

- `authenticationType()`
- `equals(Object)`
- `hashCode()`
- `location()`
- `name()`
- `parameterName()`
- `provider()`
- `secretReference()`
- `toString()`

### com.towermarsh.opendata.config.model.DatasetFormat

- `parse(String)`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.DownloadStrategyType

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.EndpointType

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.HttpMethod

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.HttpTimeoutProperty

- `defaultValue()`
- `key()`
- `keys()`
- `parse(String, String)`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.LinkDiscoveryDefinition

- `cssSelector()`
- `equals(Object)`
- `hashCode()`
- `hrefPattern()`
- `selectLastMatchingLink()`
- `textPattern()`
- `toString()`

### com.towermarsh.opendata.config.model.PluginDefinition

- `configurationVersion()`
- `credentials()`
- `datasetId()`
- `description()`
- `displayName()`
- `enabled()`
- `endpoints()`
- `equals(Object)`
- `findProperty(String)`
- `hashCode()`
- `id()`
- `implementationClass()`
- `properties()`
- `requireEndpoint(String)`
- `requireProperty(String)`
- `toString()`

### com.towermarsh.opendata.config.model.PluginDirectoryProperty

- `key()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.model.PluginEndpointDefinition

- `contentFormat()`
- `credentialName()`
- `enabled()`
- `equals(Object)`
- `hashCode()`
- `headers()`
- `httpMethod()`
- `linkDiscovery()`
- `name()`
- `order()`
- `queryParameters()`
- `strategy()`
- `toString()`
- `type()`
- `uri()`

### com.towermarsh.opendata.config.model.PluginPropertyDefinition

- `description()`
- `equals(Object)`
- `hashCode()`
- `name()`
- `sensitive()`
- `toString()`
- `type()`
- `value()`

### com.towermarsh.opendata.config.model.PluginPropertyType

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.config.PluginConfigurationDirectoryScanner

- `addPluginSourceDirectories(List, Path)`
- `defaultDirectories()`
- `directories()`
- `isPluginPropertiesFile(Path)`
- `scan()`
- `sourceDirectory(Path)`

### com.towermarsh.opendata.config.PluginDefinitionLoader

- `load(String, Map)`

### com.towermarsh.opendata.config.PluginDefinitionValidator

- `validate(PluginDefinition)`

### com.towermarsh.opendata.config.PluginRegistration

- `descriptor()`
- `equals(Object)`
- `hashCode()`
- `properties()`
- `toString()`

### com.towermarsh.opendata.config.PluginRegistrationResolver

- `packagedPlugins()`
- `resolveAllPackaged()`
- `resolveFile(Path)`
- `resolveFile(String, Path)`
- `resolvePackaged(Collection)`
- `toDescriptor(PluginDefinition)`
- `validateImplementation(String)`

### com.towermarsh.opendata.config.PropertiesFileConfigurationPropertiesSource

- `loadApplicationProperties()`
- `loadPluginProperties(String)`

### com.towermarsh.opendata.config.PropertiesPluginDefinitionLoader

- `enumValue(Map, String, Class)`
- `enumValue(Map, String, Class, E)`
- `extractNames(Map, String)`
- `extractPropertyNames(Map)`
- `getBoolean(Map, String, boolean)`
- `getInt(Map, String, int)`
- `load(String, Map)`
- `normalise(String)`
- `optional(Map, String)`
- `parse(Map)`
- `parseCredentials(Map)`
- `parseEndpoints(Map)`
- `parseLinkDiscovery(Map, String)`
- `parsePluginProperties(Map)`
- `require(Map, String)`
- `subMap(Map, String)`
- `validatePropertyValue(String, PluginPropertyType, String)`

### com.towermarsh.opendata.core.database.audit.IngestionAuditRepository

- `completeRun(long, IngestionRunCompletion)`
- `recordError(long, Long, Long, String, String, String, String)`
- `registerSourceFile(long, SourceFileMetadata)`
- `startRun(String, URI, String)`

### com.towermarsh.opendata.core.database.audit.IngestionRunCompletion

- `equals(Object)`
- `finishedAt()`
- `hashCode()`
- `message()`
- `rowsExtracted()`
- `rowsLoaded()`
- `rowsRejected()`
- `status()`
- `toString()`

### com.towermarsh.opendata.core.database.audit.IngestionStatus

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.core.database.audit.SourceFileMetadata

- `contentType()`
- `downloadedAt()`
- `equals(Object)`
- `fileName()`
- `hashCode()`
- `requireText(String, String)`
- `sha256()`
- `sizeBytes()`
- `sourceUri()`
- `toString()`

### com.towermarsh.opendata.core.database.audit.SqlServerIngestionAuditRepository

- `completeRun(long, IngestionRunCompletion)`
- `generatedKey(PreparedStatement, String)`
- `hostName()`
- `recordError(long, Long, Long, String, String, String, String)`
- `registerSourceFile(long, SourceFileMetadata)`
- `setNullableLong(PreparedStatement, int, Long)`
- `startRun(String, URI, String)`

### com.towermarsh.opendata.core.database.DatabaseConnectionManager

- `close()`
- `getConnection()`
- `getPoolSnapshot()`

### com.towermarsh.opendata.core.database.DatabaseHealthCheck

- `check()`

### com.towermarsh.opendata.core.database.DatabaseHealthCheck.Result

- `checkedAt()`
- `databaseName()`
- `databaseUser()`
- `equals(Object)`
- `hashCode()`
- `loginName()`
- `toString()`

### com.towermarsh.opendata.core.database.DatabaseRepository

- `insert(String, List)`
- `tableExists(String)`

### com.towermarsh.opendata.core.database.SqlServerRepository

- `buildInsertStatement(String, List)`
- `insert(String, List)`
- `tableExists(String)`

### com.towermarsh.opendata.core.database.SQLServerResource

- `activeConnections()`
- `close()`
- `close(Connection)`
- `close(PreparedStatement)`
- `close(ResultSet)`
- `closeAndLog(AutoCloseable, String)`
- `getConnection()`
- `getInstance()`
- `getPoolSnapshot()`
- `idleConnections()`
- `initialise(DatabasePoolConfiguration)`

### com.towermarsh.opendata.core.logging.ContextualLogFormatter

- `format(LogRecord)`

### com.towermarsh.opendata.core.logging.LoggingManager

- `activeLogDirectory()`
- `configure(LoggingConfiguration, boolean)`
- `configureFilters()`
- `flush()`
- `getLogger()`
- `initialise(Path)`
- `setVerbose(boolean)`
- `shutdown()`

### com.towermarsh.opendata.core.plugin.ClasspathPluginRegistry

- `addDescriptor(ClassLoader, Map, String, String)`
- `booleanValue(Properties, String, boolean)`
- `find(String)`
- `integerValue(Properties, String, int)`
- `list()`
- `loadIndexes(ClassLoader, boolean)`
- `loadPlugins(ClassLoader, boolean)`
- `loadRequiredProperties(ClassLoader, String)`
- `loadRequiredProperties(String, URL)`
- `normaliseId(String)`
- `readDescriptor(String, Properties, String)`
- `required(Properties, String)`
- `requireEnabled(String)`

### com.towermarsh.opendata.core.plugin.JdbcPluginRegistry

- `find(String)`
- `installPluginSchema(PluginDescriptor)`
- `inTransaction(Connection, JdbcPluginRegistry.SqlWork)`
- `list()`
- `normaliseId(String)`
- `readDescriptor(ResultSet)`
- `requireEnabled(String)`
- `setEnabled(String, boolean)`
- `unregister(String)`
- `upsertEnabledProperty(Connection, String, boolean, LocalDateTime)`

### com.towermarsh.opendata.core.plugin.JdbcPluginRegistry.SqlWork

- `run()`

### com.towermarsh.opendata.core.plugin.JdbcPluginRunAudit

- `completed(PluginRunResult)`
- `resolveHostName()`
- `started(UUID, String, String, Instant)`
- `truncate(String, int)`
- `utcDateTime(Instant)`

### com.towermarsh.opendata.core.plugin.NoOpPluginRunAudit

- `completed(PluginRunResult)`
- `started(UUID, String, String, Instant)`

### com.towermarsh.opendata.core.plugin.PluginExceptionHandler

- `execute(String, OpenDataPlugin, PluginExecutionContext)`
- `failureMessage(Throwable)`

### com.towermarsh.opendata.core.plugin.PluginExecutionCoordinator

- `execute(List, int, boolean)`
- `executeOne(ResolvedPlugin, boolean)`

### com.towermarsh.opendata.core.plugin.PluginExecutionSummary

- `allSuccessful()`
- `equals(Object)`
- `failed()`
- `hashCode()`
- `results()`
- `succeeded()`
- `toString()`

### com.towermarsh.opendata.core.plugin.PluginExecutionSupport

- `closeDatabase(Logger, DatabaseResourceManager)`
- `logSummary(Logger, PluginExecutionSummary)`

### com.towermarsh.opendata.core.plugin.PluginFactory

- `create(ResolvedPlugin)`

### com.towermarsh.opendata.core.plugin.PluginFailureReport

- `describe(Throwable)`
- `requiresStackTrace(Throwable)`
- `step(Throwable)`
- `summary(Throwable)`

### com.towermarsh.opendata.core.plugin.PluginRegistrarLocator

- `find(PluginDescriptor)`
- `install(PluginDescriptor, DatabaseResourceManager)`

### com.towermarsh.opendata.core.plugin.PluginRegistry

- `find(String)`
- `list()`
- `requireEnabled(String)`

### com.towermarsh.opendata.core.plugin.PluginRunAudit

- `completed(PluginRunResult)`
- `started(UUID, String, String, Instant)`

### com.towermarsh.opendata.core.plugin.PluginRunResult

- `completedAt()`
- `duration()`
- `equals(Object)`
- `errorMessage()`
- `hashCode()`
- `metrics()`
- `pluginId()`
- `runId()`
- `startedAt()`
- `status()`
- `successful()`
- `toString()`

### com.towermarsh.opendata.core.plugin.PluginRunStatus

- `displayName()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.core.plugin.PluginSelectionResolver

- `canonicalId(String)`
- `resolve(List, PluginRegistry)`

### com.towermarsh.opendata.core.plugin.PluginThreadFactory

- `newThread(Runnable)`

### com.towermarsh.opendata.core.plugin.ReflectionPluginFactory

- `create(ResolvedPlugin)`
- `instantiate(Class, PluginDefinition)`

### com.towermarsh.opendata.core.plugin.ResolvedPlugin

- `definition()`
- `descriptor()`
- `equals(Object)`
- `hashCode()`
- `toString()`

### com.towermarsh.opendata.database.DatabasePoolSnapshot

- `activeConnections()`
- `closed()`
- `equals(Object)`
- `hashCode()`
- `idleConnections()`
- `maximumConnections()`
- `toString()`

### com.towermarsh.opendata.database.DatabaseResourceManager

- `close()`
- `close(Connection)`
- `close(PreparedStatement)`
- `close(ResultSet)`
- `closeQuietly(AutoCloseable)`
- `getConnection()`
- `getPoolSnapshot()`

### com.towermarsh.opendata.database.SqlBatchParser

- `addBatch(List, StringBuilder, boolean)`
- `batches(String)`
- `scan(String, SqlBatchParser.ScanState)`

### com.towermarsh.opendata.database.SqlBatchParser.Mode

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.database.UnavailableDatabaseResourceManager

- `close()`
- `getConnection()`

### com.towermarsh.opendata.discovery.DiscoveredLink

- `equals(Object)`
- `extension()`
- `fileName()`
- `hashCode()`
- `linkText()`
- `pageUri()`
- `searchableText()`
- `targetUri()`
- `title()`
- `toString()`

### com.towermarsh.opendata.discovery.DiscoveredLinkSelector

- `select(List, List)`

### com.towermarsh.opendata.discovery.HighestScoringLinkSelector

- `score(DiscoveredLink, List)`
- `select(List, List)`

### com.towermarsh.opendata.discovery.HighestScoringLinkSelector.ScoredLink

- `equals(Object)`
- `hashCode()`
- `link()`
- `score()`
- `toString()`

### com.towermarsh.opendata.discovery.HtmlLinkDiscoverer

- `discover(LinkDiscoveryRequest)`

### com.towermarsh.opendata.discovery.JsoupHtmlLinkDiscoverer

- `discover(LinkDiscoveryRequest)`
- `discoverDocument(Document, LinkDiscoveryRequest)`
- `discoverHtml(URI, String, LinkDiscoveryRequest)`
- `extension(String)`
- `fileName(URI)`

### com.towermarsh.opendata.discovery.LinkDiscoveryRequest

- `allowedExtensions()`
- `equals(Object)`
- `excludedTerms()`
- `hashCode()`
- `hrefPattern()`
- `matches(DiscoveredLink)`
- `pageUri()`
- `requiredTerms()`
- `tabularFiles(URI)`
- `textPattern()`
- `toString()`

### com.towermarsh.opendata.domain.energy.PaymentMethod

- `code()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.domain.energy.TariffType

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.domain.weather.WmoWeatherCode

- `code()`
- `description()`
- `description(int)`
- `fromCode(int)`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.download.DataDownloader

- `download(URI, Path)`

### com.towermarsh.opendata.download.DownloadResult

- `equals(Object)`
- `file()`
- `getFile()`
- `getMessage()`
- `hashCode()`
- `isSuccessful()`
- `message()`
- `successful()`
- `toString()`

### com.towermarsh.opendata.download.HttpDataDownloader

- `copyWithLimit(InputStream, OutputStream, long)`
- `deleteQuietly(Path)`
- `download(URI, Path)`
- `enforceMaximum(long, URI)`
- `moveIntoPlace(Path, Path)`

### com.towermarsh.opendata.download.HttpDownloadOptions

- `connectTimeout()`
- `defaults()`
- `equals(Object)`
- `hashCode()`
- `maximumBytes()`
- `overwrite()`
- `requestTimeout()`
- `toString()`
- `userAgent()`

### com.towermarsh.opendata.download.strategy.DirectHttpDownloadStrategy

- `deleteQuietly(Path)`
- `download(URI, Path, Map, Duration)`
- `moveCompletedFile(Path, Path)`

### com.towermarsh.opendata.download.strategy.HtmlLinkDiscoveryStrategy

- `download(URI, Path, Map, Duration, LinkDiscoveryDefinition)`
- `fetchHtml(URI, Map, Duration)`

### com.towermarsh.opendata.download.strategy.HtmlLinkResolver

- `resolve(URI, String, LinkDiscoveryDefinition)`

### com.towermarsh.opendata.download.strategy.HttpRequestHeaders

- `apply(HttpRequest.Builder, Map)`

### com.towermarsh.opendata.download.strategy.ResolvedDownload

- `byteCount()`
- `completedAtUtc()`
- `contentType()`
- `equals(Object)`
- `hashCode()`
- `localFile()`
- `requestedUri()`
- `resolvedUri()`
- `toString()`

### com.towermarsh.opendata.etl.ExtractService

- `extract(URI, Path)`

### com.towermarsh.opendata.etl.LoadService

- `load(String, String, List)`

### com.towermarsh.opendata.etl.TransformService

- `cleanRecord(Map)`
- `mapRecords(List, Function)`
- `transform(List)`

### com.towermarsh.opendata.exception.PluginException

- `pluginName()`
- `requirePluginName(String)`

### com.towermarsh.opendata.foundation.ApplicationIdentity

- `current()`
- `equals(Object)`
- `hashCode()`
- `load()`
- `productName()`
- `projectUrl()`
- `toString()`
- `userAgent()`
- `value(Properties, String, String)`
- `version()`

### com.towermarsh.opendata.foundation.CollectionCopies

- `immutableOrEmpty(Collection)`

### com.towermarsh.opendata.foundation.DiscoveryTextNormalizer

- `normalizeExtensions(Set)`
- `normalizeFreeText(String)`
- `normalizeTerms(List)`

### com.towermarsh.opendata.foundation.DurationFormatter

- `formatElapsed(Duration)`

### com.towermarsh.opendata.foundation.ExceptionMessages

- `rootCauseMessage(Throwable)`

### com.towermarsh.opendata.foundation.HttpRequests

- `classify(Throwable)`
- `describeFailure(URI, Throwable)`
- `destination(URI)`
- `pause(String, String, int, HttpRetryPolicy, Duration)`
- `retryableStatus(int)`
- `retryAfter(HttpResponse)`
- `send(HttpClient, HttpRequest, HttpResponse.BodyHandler, HttpRetryPolicy)`

### com.towermarsh.opendata.foundation.HttpRequests.Failure

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.foundation.HttpRetryPolicy

- `defaults()`
- `delayAfter(int)`
- `delayAfter(int, Duration)`
- `equals(Object)`
- `hashCode()`
- `initialDelay()`
- `maxAttempts()`
- `toString()`

### com.towermarsh.opendata.foundation.PropertyParsers

- `booleanValue(String)`
- `parseBoolean(String)`
- `trimmedNonEmpty(String)`

### com.towermarsh.opendata.foundation.SqlNames

- `qualify(String, String)`
- `quote(String, String)`
- `quoteQualifiedTable(String)`
- `requireSafe(String, String)`

### com.towermarsh.opendata.foundation.ValidationRules

- `require(T, Predicate, String)`
- `requireDateOrder(LocalDate, LocalDate, String)`
- `requireNonNegative(int, String)`
- `requirePositive(Duration, String)`
- `requireRange(double, double, double, String)`
- `requireRange(int, int, int, String)`
- `requireText(String, String)`
- `requireText(String, String, int)`
- `requireUnique(Set, K, Function)`
- `requireValue(T, String)`

### com.towermarsh.opendata.gui.ConfigurationDisplayEntry

- `equals(Object)`
- `hashCode()`
- `property()`
- `toString()`
- `value()`

### com.towermarsh.opendata.gui.ConfigurationDisplayMasker

- `entries(Map)`
- `shouldMask(String, Map)`

### com.towermarsh.opendata.gui.ConfigurationManagementComparison

- `compare(Map, Map, boolean)`
- `compare(Map, Map, boolean, Set)`
- `display(Map, String, boolean)`
- `metadata(String)`
- `protectedValue(String, Map, Map, boolean)`
- `row(String, Map, Map, boolean, boolean)`

### com.towermarsh.opendata.gui.ConfigurationManagementController

- `cancelLoad()`
- `canEditSelected()`
- `commitRecovery(String, ConfigurationRecoveryPlan)`
- `commitSynchronisation(ConfigurationSynchronisationPlan)`
- `confirmRecovery(String, ConfigurationRecoveryPlan)`
- `confirmSynchronisation(ConfigurationSynchronisationPlan)`
- `export(boolean)`
- `initialize()`
- `installSnapshot(ConfigurationManagementSnapshot)`
- `isSynchronisableScope()`
- `onApply()`
- `onBackup()`
- `onCheck()`
- `onClose()`
- `onDiscard()`
- `onEditProperty()`
- `onExportDefaults()`
- `onReset()`
- `onRestore()`
- `onSynchronise()`
- `previewRecovery(Optional)`
- `recoveryFailed(String, Throwable)`
- `refreshPending()`
- `show(Window, ConfigurationManagementGateway)`
- `showSection(ConfigurationManagementSnapshot.Section)`
- `synchronisationFailed(Throwable)`

### com.towermarsh.opendata.gui.ConfigurationManagementGateway

- `apply(ConfigurationEditSession, String, Map)`
- `backup(Path)`
- `entries(boolean, ApplicationRuntimeConfiguration)`
- `exportDefaults(Path)`
- `load()`
- `previewReset(String)`
- `previewRestore(String, Path)`
- `previewSynchronisation(String)`
- `recover(ConfigurationRecoveryPlan)`
- `synchronise(ConfigurationSynchronisationPlan)`

### com.towermarsh.opendata.gui.ConfigurationManagementSnapshot

- `editSession()`
- `equals(Object)`
- `hashCode()`
- `sections()`
- `toString()`

### com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row

- `current()`
- `defaultValue()`
- `description()`
- `equals(Object)`
- `hashCode()`
- `property()`
- `status()`
- `toString()`
- `type()`

### com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section

- `equals(Object)`
- `hashCode()`
- `id()`
- `name()`
- `rows()`
- `source()`
- `toString()`

### com.towermarsh.opendata.gui.GuiLauncher

- `launch(String...)`
- `showAbout()`

### com.towermarsh.opendata.gui.InitialisationWizard

- `accountPage()`
- `changePage(int)`
- `chooseKeyFile()`
- `connectionPage()`
- `connectionValidation()`
- `grid()`
- `line(GridPane, int, String, Node)`
- `next()`
- `parsePort()`
- `progressPage()`
- `reviewPage()`
- `runInstallation(InitialisationRequest)`
- `show()`
- `showError(String, String)`
- `validatedRequest()`

### com.towermarsh.opendata.gui.JavaFxLogHandler

- `close()`
- `drainOnJavaFxThread()`
- `flush()`
- `publish(LogRecord)`
- `scheduleDrain()`

### com.towermarsh.opendata.gui.LogSnapshot

- `content()`
- `equals(Object)`
- `file()`
- `hashCode()`
- `toString()`

### com.towermarsh.opendata.gui.LogViewerService

- `isOpenDataLogFile(Path)`
- `lastModified(Path)`
- `load()`
- `locateLogFile(Path)`

### com.towermarsh.opendata.gui.OpenDataAboutApplication

- `launchAbout()`
- `start(Stage)`

### com.towermarsh.opendata.gui.OpenDataDialogs

- `choosePluginDefinitionFile(Window, List)`
- `confirm(Window, String, String, String)`
- `error(Window, String, String)`
- `information(Window, String, String)`
- `initOwner(Dialog, Window)`
- `showAlert(Alert.AlertType, Window, String, String, String)`
- `warning(Window, String, String)`

### com.towermarsh.opendata.gui.OpenDataExecutionWindow

- `appendLog(String)`
- `complete(PluginExecutionSummary)`
- `fail(String)`
- `show()`

### com.towermarsh.opendata.gui.OpenDataGuiApplication

- `configureMainStage(Stage)`
- `launchGui(String...)`
- `start(Stage)`

### com.towermarsh.opendata.gui.OpenDataHelpContent

- `load()`

### com.towermarsh.opendata.gui.OpenDataHelpLauncher

- `applicationCodeLocation()`
- `defaultRoots()`
- `isWindows(String)`
- `locateHelpFile(List)`
- `show(Window)`

### com.towermarsh.opendata.gui.OpenDataInformationDialogs

- `createDialog(Window, String, ButtonType)`
- `loadSplashImage()`
- `showAbout(Window, ApplicationInfo)`
- `showHelp(Window)`
- `showLog(Window, LogSnapshot)`
- `showProperties(Window, String, String, List)`
- `showText(Window, String, String, String, boolean, boolean)`
- `wrappingCell(TableColumn)`

### com.towermarsh.opendata.gui.OpenDataMainController

- `changeEnabledState(boolean)`
- `configureSelectAllCheckBox()`
- `initialize()`
- `onAbout()`
- `onDisable()`
- `onDryRun()`
- `onEnable()`
- `onExecute()`
- `onExit()`
- `onHelp()`
- `onLogs()`
- `onPluginDetail()`
- `onRegister()`
- `onRegisterFromFile()`
- `onSettings()`
- `onUnregister()`
- `ownerWindow()`
- `pluralSuffix(List)`
- `refreshPluginTable()`
- `registerDiscoveredPlugins(List)`
- `registrationSummary(List)`
- `replaceRows(List)`
- `runAdministrationTask(String, Callable, Consumer, String)`
- `runInformationTask(String, Callable, Consumer, String)`
- `selectedPluginIds()`
- `selectedPluginIdsOrWarn()`
- `selectionSummary(List)`
- `setAdministrationActionsDisabled(boolean)`
- `setMutatingActionsDisabled(boolean)`
- `setPluginTableDisabled(boolean)`
- `setState(String)`
- `singleSelectedPluginIdOrWarn()`
- `startExecution(boolean)`
- `updateSelectAllCheckBox()`
- `updateSelectionCount()`

### com.towermarsh.opendata.gui.OpenDataSplashScreen

- `closeAfterMinimumDisplay(Runnable)`
- `closeNow()`
- `show()`

### com.towermarsh.opendata.gui.PluginAdministrationGateway

- `discoverNewPlugins()`
- `mutate(List, PluginAdministrationGateway.RegistryMutation)`
- `register(PluginAdministrationGateway.AdministrationContext, List)`
- `registerDiscovered(List)`
- `registerFromFile(Path)`
- `registrationDirectories()`
- `setEnabled(List, boolean)`
- `unregister(List)`
- `withContext(Function)`

### com.towermarsh.opendata.gui.PluginAdministrationGateway.AdministrationContext

- `bootstrap()`
- `bootstrapLoader()`
- `database()`
- `equals(Object)`
- `hashCode()`
- `passwordCipher()`
- `registry()`
- `toString()`

### com.towermarsh.opendata.gui.PluginAdministrationGateway.RegistryMutation

- `apply(JdbcPluginRegistry, String)`

### com.towermarsh.opendata.gui.PluginDetailGateway

- `load(String)`

### com.towermarsh.opendata.gui.PluginExecutionGateway

- `execute(List, boolean)`

### com.towermarsh.opendata.gui.PluginRegistrationCandidate

- `displayName()`
- `equals(Object)`
- `file()`
- `hashCode()`
- `pluginId()`
- `toString()`

### com.towermarsh.opendata.gui.PluginRow

- `descriptionProperty()`
- `enabledStateProperty()`
- `from(PluginTableEntry)`
- `isSelected()`
- `lastRunDateProperty()`
- `lastRunStatusProperty()`
- `pluginIdProperty()`
- `selectedProperty()`
- `setSelected(boolean)`
- `titleCase(String)`

### com.towermarsh.opendata.gui.PluginSelectionSupport

- `allSelected(List)`
- `anySelected(List)`
- `countSelected(List)`
- `setAllSelected(List, boolean)`
- `snapshot(List)`

### com.towermarsh.opendata.gui.PluginTableDataLoader

- `load()`

### com.towermarsh.opendata.gui.PluginTableDataService

- `load()`
- `loadLatestRuns()`

### com.towermarsh.opendata.gui.PluginTableDataService.LatestRun

- `equals(Object)`
- `hashCode()`
- `startedAtUtc()`
- `status()`
- `toString()`

### com.towermarsh.opendata.gui.PluginTableEntry

- `description()`
- `enabled()`
- `equals(Object)`
- `hashCode()`
- `lastRunStartedAtUtc()`
- `lastRunStatus()`
- `pluginId()`
- `toString()`

### com.towermarsh.opendata.launcher.OpenDataLauncher

- `main(String[])`

### com.towermarsh.opendata.model.DataFile

- `downloadedAt()`
- `equals(Object)`
- `filePath()`
- `getDownloadedAt()`
- `getFilePath()`
- `getSize()`
- `hashCode()`
- `size()`
- `toString()`

### com.towermarsh.opendata.model.DatasetDefinition

- `datasetId()`
- `equals(Object)`
- `getDatasetId()`
- `getName()`
- `getSource()`
- `hashCode()`
- `name()`
- `source()`
- `toString()`

### com.towermarsh.opendata.model.DataSourceDefinition

- `description()`
- `equals(Object)`
- `getDescription()`
- `getName()`
- `getUrl()`
- `hashCode()`
- `name()`
- `toString()`
- `url()`

### com.towermarsh.opendata.model.ImportResult

- `datasetId()`
- `equals(Object)`
- `getDatasetId()`
- `getRecordsFailed()`
- `getRecordsProcessed()`
- `hashCode()`
- `isSuccessful()`
- `recordsFailed()`
- `recordsProcessed()`
- `successful()`
- `toString()`

### com.towermarsh.opendata.OpenData

- `enableUTF8Console()`
- `logStartup(ApplicationInfo, CommandLineArguments)`
- `main(String[])`

### com.towermarsh.opendata.parser.CsvDataParser

- `parse(Path)`

### com.towermarsh.opendata.parser.CsvParserOptions

- `charset()`
- `defaults()`
- `delimiter()`
- `equals(Object)`
- `hashCode()`
- `ignoreEmptyLines()`
- `toString()`
- `trim()`

### com.towermarsh.opendata.parser.DataFormat

- `fromPath(Path)`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.parser.DataParser

- `parse(Path)`

### com.towermarsh.opendata.parser.DataParserFactory

- `forFile(Path)`

### com.towermarsh.opendata.parser.ExcelDataParser

- `format(Cell, DataFormatter, FormulaEvaluator)`
- `parse(Path)`
- `readHeaders(Row, DataFormatter, FormulaEvaluator)`
- `readRow(Row, List, DataFormatter, FormulaEvaluator)`
- `selectSheet(Workbook)`

### com.towermarsh.opendata.parser.ExcelParserOptions

- `defaults()`
- `equals(Object)`
- `evaluateFormulas()`
- `firstDataRowIndex()`
- `hashCode()`
- `headerRowIndex()`
- `sheetIndex()`
- `sheetName()`
- `skipCompletelyBlankRows()`
- `toString()`

### com.towermarsh.opendata.parser.JsonDataParser

- `parse(Path)`

### com.towermarsh.opendata.plugin.electric.NesoCkanClient

- `download(NesoResource, Path, int)`
- `isUuid(String)`
- `listCsvResources(Predicate)`
- `request(URI)`
- `resolveDownloadUrl(JsonNode, String)`

### com.towermarsh.opendata.plugin.electric.NesoCsv

- `field(CSVRecord, String...)`
- `includesYear(String, LocalDate, LocalDate)`
- `number(CSVRecord, String...)`

### com.towermarsh.opendata.plugin.electric.NesoExtraction

- `cleanUp()`
- `empty()`
- `equals(Object)`
- `hashCode()`
- `resources()`
- `toString()`
- `workingDirectory()`

### com.towermarsh.opendata.plugin.electric.NesoResource

- `equals(Object)`
- `file()`
- `hashCode()`
- `name()`
- `toString()`
- `url()`
- `withFile(Path)`

### com.towermarsh.opendata.plugin.electric.NesoResourceDownloader

- `download(NesoSettings, String, Predicate, Logger)`

### com.towermarsh.opendata.plugin.electric.NesoResourceReader

- `read(NesoExtraction, NesoSettings, Function, Function)`

### com.towermarsh.opendata.plugin.electric.NesoSettings

- `baseUrl()`
- `connectTimeout()`
- `datasetId()`
- `endDate()`
- `equals(Object)`
- `from(PluginDefinition, String)`
- `hashCode()`
- `requestTimeout()`
- `retryPolicy()`
- `startDate()`
- `toString()`

### com.towermarsh.opendata.plugin.electricdemand.ElectricDemandFinalise

- `finalise(NesoExtraction, PluginMetrics, boolean, boolean)`

### com.towermarsh.opendata.plugin.electricdemand.ElectricDemandInitialise

- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.electricdemand.ElectricDemandPlugin

- `execute(PluginExecutionContext)`
- `validateConfiguration(PluginDefinition)`

### com.towermarsh.opendata.plugin.electricdemand.extract.ElectricDemandExtract

- `extract(NesoSettings)`

### com.towermarsh.opendata.plugin.electricdemand.load.ElectricDemandLoad

- `load(List, PluginExecutionContext)`

### com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord

- `equals(Object)`
- `hashCode()`
- `settlementDate()`
- `settlementPeriod()`
- `toString()`
- `values()`

### com.towermarsh.opendata.plugin.electricdemand.transform.ElectricDemandTransform

- `parse(CSVRecord)`
- `transform(NesoExtraction, NesoSettings)`

### com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyFinalise

- `finalise(NesoExtraction, PluginMetrics, boolean, boolean)`

### com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyInitialise

- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyPlugin

- `execute(PluginExecutionContext)`
- `validateConfiguration(PluginDefinition)`

### com.towermarsh.opendata.plugin.electricsupply.extract.ElectricSupplyExtract

- `extract(NesoSettings)`

### com.towermarsh.opendata.plugin.electricsupply.load.ElectricSupplyLoad

- `load(List, PluginExecutionContext)`

### com.towermarsh.opendata.plugin.electricsupply.transform.ElectricSupplyTransform

- `parse(CSVRecord)`
- `transform(NesoExtraction, NesoSettings)`

### com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord

- `dateTimeUtc()`
- `equals(Object)`
- `hashCode()`
- `toString()`
- `values()`

### com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement

- `equals(Object)`
- `fileName()`
- `hashCode()`
- `path()`
- `requireText(String, String)`
- `sha256()`
- `sizeBytes()`
- `statementDate()`
- `text()`
- `toString()`

### com.towermarsh.opendata.plugin.octopus.common.extract.PdfTextExtractor

- `extract(Path)`

### com.towermarsh.opendata.plugin.octopus.common.load.ElectricityRecordUpsertAdapter

- `bindInsert(PreparedStatement, ElectricityRecord, UUID)`
- `bindKey(PreparedStatement, ElectricityRecord, int)`
- `bindUpdate(PreparedStatement, ElectricityRecord, UUID)`

### com.towermarsh.opendata.plugin.octopus.common.load.GasRecordUpsertAdapter

- `bindInsert(PreparedStatement, GasRecord, UUID)`
- `bindKey(PreparedStatement, GasRecord, int)`
- `bindUpdate(PreparedStatement, GasRecord, UUID)`

### com.towermarsh.opendata.plugin.octopus.common.load.OctopusBillingTarget

- `electricityTable()`
- `gasTable()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.plugin.octopus.common.transform.model.BillingRecordValidation

- `normaliseText(String, String, boolean)`

### com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord

- `billDate()`
- `billPeriodEnd()`
- `billPeriodStart()`
- `endReadingDate()`
- `endReadingType()`
- `endReadingValue()`
- `energyUsedKwh()`
- `equals(Object)`
- `hashCode()`
- `meterId()`
- `mpan()`
- `standingChargeRatePDay()`
- `standingChargeTotalGbp()`
- `startReadingDate()`
- `startReadingType()`
- `startReadingValue()`
- `tariffName()`
- `tariffPeriodEnd()`
- `tariffPeriodStart()`
- `toString()`
- `totalCostGbp()`
- `unitRatePKwh()`

### com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord

- `billDate()`
- `billPeriodEnd()`
- `billPeriodStart()`
- `consumptionM3()`
- `endReadingDate()`
- `endReadingType()`
- `endReadingValue()`
- `energyUsedKwh()`
- `equals(Object)`
- `hashCode()`
- `meterId()`
- `mprn()`
- `standingChargeRatePDay()`
- `standingChargeTotalGbp()`
- `startReadingDate()`
- `startReadingType()`
- `startReadingValue()`
- `tariffName()`
- `tariffPeriodEnd()`
- `tariffPeriodStart()`
- `toString()`
- `totalCostGbp()`
- `unitRatePKwh()`

### com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult

- `electricityRecords()`
- `equals(Object)`
- `gasRecords()`
- `hashCode()`
- `statements()`
- `toString()`
- `totalRecords()`

### com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser

- `convertOctopusDate(String)`
- `countPdfFiles()`
- `extractSections(String, Pattern, Pattern)`
- `findPdfFiles()`
- `getBillPeriod(String)`
- `getElectricitySections(String)`
- `getGasSections(String)`
- `getMeterReadings(String)`
- `getTariffPeriod(String)`
- `newElectricityRecord(String, String, String, String)`
- `newGasRecord(String, String, String, String)`
- `parseAll()`
- `parseAll(List)`
- `parseAllFromFile(Path)`
- `parseElectricity()`
- `parseElectricityFromFile(Path)`
- `parseExtracted(String, String, LocalDate)`
- `parseGas()`
- `parseGasFromFile(Path)`
- `requiredDate(String, String)`
- `requiredDecimal(String, String)`
- `requiredText(String, String)`
- `toJoinedText(String)`

### com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.MeterReading

- `date()`
- `equals(Object)`
- `hashCode()`
- `toString()`
- `type()`
- `value()`

### com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.PdfEntry

- `billDate()`
- `equals(Object)`
- `hashCode()`
- `path()`
- `toString()`

### com.towermarsh.opendata.plugin.octopus.extract.OctopusExtract

- `extract(OctopusConfiguration, PluginExecutionContext)`
- `statementDate(Path)`

### com.towermarsh.opendata.plugin.octopus.extract.OctopusProcessedFileRepository

- `findProcessedFileKeys()`

### com.towermarsh.opendata.plugin.octopus.load.OctopusLoad

- `load(OctopusParseResult, OctopusConfiguration, PluginExecutionContext)`

### com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceRepository

- `markCompleted(Connection, ExtractedOctopusStatement, UUID)`
- `persistBatch(Connection, OctopusParseResult, UUID)`
- `save(OctopusParseResult, UUID)`

### com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult

- `equals(Object)`
- `hashCode()`
- `inserted()`
- `skipped()`
- `toString()`
- `updated()`

### com.towermarsh.opendata.plugin.octopus.OctopusConfiguration

- `archiveDirectory()`
- `equals(Object)`
- `from(PluginDefinition)`
- `hashCode()`
- `inputDirectory()`
- `toString()`
- `workingDirectory()`

### com.towermarsh.opendata.plugin.octopus.OctopusFinalise

- `finalise(OctopusConfiguration, List, OctopusParseResult, PluginMetrics, boolean, boolean)`

### com.towermarsh.opendata.plugin.octopus.OctopusInitialise

- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.octopus.OctopusPlugin

- `configuration()`
- `execute(PluginExecutionContext)`
- `validateConfiguration(PluginDefinition)`

### com.towermarsh.opendata.plugin.octopus.transform.OctopusTransform

- `transform(List)`

### com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment

- `equals(Object)`
- `fileName()`
- `hashCode()`
- `path()`
- `requireText(String, String)`
- `sha256()`
- `sizeBytes()`
- `toString()`

### com.towermarsh.opendata.plugin.octopusadjustment.extract.OctopusAdjustmentExtract

- `candidatePattern(String)`
- `extract(OctopusAdjustmentConfiguration, PluginExecutionContext)`
- `matchesCandidate(String, String)`

### com.towermarsh.opendata.plugin.octopusadjustment.extract.OctopusAdjustmentProcessedFileRepository

- `findProcessedFileKeys()`

### com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentLoad

- `load(OctopusAdjustmentParseResult, OctopusAdjustmentConfiguration, PluginExecutionContext)`

### com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceRepository

- `markCompleted(Connection, ExtractedOctopusAdjustment, UUID)`
- `persistBatch(Connection, OctopusAdjustmentParseResult, UUID)`
- `save(OctopusAdjustmentParseResult, UUID)`

### com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult

- `equals(Object)`
- `hashCode()`
- `inserted()`
- `skipped()`
- `toString()`
- `updated()`

### com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration

- `accountNumber()`
- `archiveDirectory()`
- `equals(Object)`
- `from(PluginDefinition)`
- `hashCode()`
- `inputDirectory()`
- `requireSafeAccountNumber(String)`
- `toString()`
- `workingDirectory()`

### com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentFinalise

- `finalise(OctopusAdjustmentConfiguration, List, OctopusAdjustmentParseResult, PluginMetrics, boolean, boolean)`

### com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentInitialise

- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentPlugin

- `configuration()`
- `execute(PluginExecutionContext)`
- `validateConfiguration(PluginDefinition)`

### com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult

- `electricityRecords()`
- `equals(Object)`
- `gasRecords()`
- `hashCode()`
- `sources()`
- `toString()`
- `totalRecords()`

### com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentTransform

- `transform(List)`

### com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor

- `extract(Path)`
- `extractSection(Sheet, int, String, DataFormatter, FormulaEvaluator, List)`
- `findFollowingRow(Sheet, int, String, DataFormatter, FormulaEvaluator)`
- `findLabel(Sheet, int, String, DataFormatter, FormulaEvaluator)`
- `findPeriodName(Sheet, DataFormatter, FormulaEvaluator)`
- `findRow(Sheet, String, DataFormatter, FormulaEvaluator)`
- `findSourceColumnReference(Sheet, DataFormatter, FormulaEvaluator)`
- `format(Cell, DataFormatter, FormulaEvaluator)`
- `parseAmount(String, Cell)`
- `parsePeriod(String, Integer)`
- `value(Row, int, DataFormatter, FormulaEvaluator)`

### com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor.ColumnMeaning

- `columnIndex()`
- `consumptionBasis()`
- `equals(Object)`
- `hashCode()`
- `tariffType()`
- `toString()`

### com.towermarsh.opendata.plugin.ofgem.extract.OfgemWorkbookDownloader

- `archive(Path, LocalDate)`
- `download()`

### com.towermarsh.opendata.plugin.ofgem.load.OfgemLoad

- `load(PluginExecutionContext, ResolvedDownload, OfgemPriceCapWorkbookData)`

### com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceRepository

- `clearCurrentFlag(Connection)`
- `completeRun(Connection, long, int, int)`
- `deleteLevels(Connection, long)`
- `findPeriodId(Connection, OfgemPriceCapPeriod)`
- `generatedKey(PreparedStatement, String)`
- `insertLevels(Connection, long, long, List)`
- `insertPeriod(Connection, OfgemPriceCapPeriod, long)`
- `insertRun(Connection, long, ResolvedDownload)`
- `insertSourceFile(Connection, long, ResolvedDownload)`
- `localFileName(Path)`
- `persist(Connection, PluginDefinition, ResolvedDownload, OfgemPriceCapWorkbookData)`
- `persist(PluginDefinition, ResolvedDownload, OfgemPriceCapWorkbookData)`
- `requireDatasetId(Connection, String, String)`
- `setPeriod(PreparedStatement, OfgemPriceCapPeriod, long)`
- `updatePeriod(Connection, long, OfgemPriceCapPeriod, long)`

### com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult

- `equals(Object)`
- `hashCode()`
- `inserted()`
- `skipped()`
- `toString()`
- `updated()`

### com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration

- `archiveDirectory()`
- `archiveOriginalFile()`
- `connectTimeout()`
- `downloadPath()`
- `equals(Object)`
- `from(PluginDefinition)`
- `hashCode()`
- `outputFilename()`
- `publicationEndpoint()`
- `requestTimeout()`
- `retryPolicy()`
- `toString()`
- `workingDirectory()`

### com.towermarsh.opendata.plugin.ofgem.OfgemFinalise

- `complete(PluginExecutionContext, ResolvedDownload, OfgemPriceCapWorkbookData, PluginMetrics)`

### com.towermarsh.opendata.plugin.ofgem.OfgemInitialise

- `configuration()`
- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.ofgem.OfgemPlugin

- `configuration()`
- `execute(PluginExecutionContext)`
- `validateConfiguration(PluginDefinition)`

### com.towermarsh.opendata.plugin.ofgem.transform.OfgemConsumptionBasis

- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.plugin.ofgem.transform.OfgemPaymentMethod

- `code()`
- `heading()`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel

- `amountGbp()`
- `consumptionBasisCode()`
- `equals(Object)`
- `hashCode()`
- `paymentMethodCode()`
- `regionCode()`
- `requireText(String, String)`
- `sourceCell()`
- `sourceSheet()`
- `tariffTypeCode()`
- `toString()`
- `vatIncluded()`

### com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod

- `current()`
- `effectiveFrom()`
- `effectiveTo()`
- `equals(Object)`
- `hashCode()`
- `periodName()`
- `requireText(String, String)`
- `sourceColumnReference()`
- `toString()`

### com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData

- `equals(Object)`
- `hashCode()`
- `levels()`
- `period()`
- `toString()`

### com.towermarsh.opendata.plugin.ofgem.transform.OfgemRegion

- `code()`
- `fromDisplayName(String)`
- `valueOf(String)`
- `values()`

### com.towermarsh.opendata.plugin.ofgem.transform.validate.OfgemWorkbookDataValidator

- `validate(OfgemPriceCapWorkbookData)`

### com.towermarsh.opendata.plugin.OpenDataPlugin

- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.openmeteo.extract.OpenMeteoDownloader

- `buildRequest(LocalDate, LocalDate)`
- `buildUri(LocalDate, LocalDate)`
- `download()`
- `download(LocalDate, LocalDate)`
- `encode(String)`

### com.towermarsh.opendata.plugin.openmeteo.extract.OpenMeteoExtract

- `extract()`
- `extract(LocalDate, LocalDate)`

### com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoLoad

- `load(OpenMeteoConfiguration, List, PluginExecutionContext)`

### com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult

- `equals(Object)`
- `hashCode()`
- `inserted()`
- `skipped()`
- `toString()`
- `updated()`

### com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoRepository

- `acquireApplicationLock(Connection, OpenMeteoConfiguration)`
- `combine(SQLException, SQLException)`
- `createStageTable(Connection)`
- `execute(Connection, String)`
- `insertLocation(Connection, OpenMeteoConfiguration, String)`
- `insertMissing(Connection, OpenMeteoConfiguration, long, UUID)`
- `resetPooledSession(Connection)`
- `save(Connection, OpenMeteoConfiguration, List, UUID)`
- `save(OpenMeteoConfiguration, List, UUID)`
- `stage(Connection, List, int)`
- `updateExisting(Connection, OpenMeteoConfiguration, long, UUID)`
- `upsertLocation(Connection, OpenMeteoConfiguration)`

### com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration

- `connectTimeout()`
- `dailyTable()`
- `databaseBatchSize()`
- `databaseLockTimeout()`
- `defaultStartDaysAgo()`
- `endDate()`
- `endpoint()`
- `equals(Object)`
- `from(PluginDefinition)`
- `hashCode()`
- `includeCurrentDate()`
- `latitude()`
- `locationKey()`
- `locationName()`
- `locationTable()`
- `longitude()`
- `requestTimeout()`
- `resolveDateRange(LocalDate)`
- `retryPolicy()`
- `slug(String)`
- `startDate()`
- `targetSchema()`
- `timezone()`
- `toString()`

### com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration.DateRange

- `endDate()`
- `equals(Object)`
- `hashCode()`
- `startDate()`
- `toString()`

### com.towermarsh.opendata.plugin.openmeteo.OpenMeteoFinalise

- `complete(PluginMetrics)`

### com.towermarsh.opendata.plugin.openmeteo.OpenMeteoInitialise

- `configuration()`
- `execute(LocalDate, LocalDate)`
- `execute(PluginExecutionContext)`

### com.towermarsh.opendata.plugin.openmeteo.OpenMeteoPlugin

- `configuration()`
- `execute(LocalDate, LocalDate)`
- `execute(PluginExecutionContext)`
- `validateConfiguration(PluginDefinition)`

### com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord

- `daylightMinutes()`
- `equals(Object)`
- `hashCode()`
- `latitude()`
- `locationName()`
- `longitude()`
- `maximumTemperatureC()`
- `meanTemperatureC()`
- `minimumTemperatureC()`
- `observationDate()`
- `sunrise()`
- `sunset()`
- `toString()`
- `weatherCode()`
- `weatherDescription()`

### com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse

- `daily()`
- `equals(Object)`
- `hashCode()`
- `latitude()`
- `longitude()`
- `timezone()`
- `toString()`

### com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse.Daily

- `daylightDurationSeconds()`
- `equals(Object)`
- `hashCode()`
- `maximumTemperatures()`
- `meanTemperatures()`
- `minimumTemperatures()`
- `sunrise()`
- `sunset()`
- `time()`
- `toString()`
- `weatherCodes()`

### com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponseExtractor

- `extract(String)`

### com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoTransform

- `transform(String)`

### com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoTransformer

- `transform(OpenMeteoResponse, OpenMeteoConfiguration)`

### com.towermarsh.opendata.plugin.openmeteo.transform.validate.OpenMeteoResponseValidator

- `validate(OpenMeteoResponse)`
- `validateLength(String, List, int)`

### com.towermarsh.opendata.plugin.PluginDescriptor

- `configurationVersion()`
- `description()`
- `displayName()`
- `enabled()`
- `equals(Object)`
- `hashCode()`
- `id()`
- `implementationClass()`
- `requireText(String, String)`
- `toString()`

### com.towermarsh.opendata.plugin.PluginExecutionContext

- `clock()`
- `database()`
- `definition()`
- `descriptor()`
- `dryRun()`
- `equals(Object)`
- `hashCode()`
- `runId()`
- `toString()`

### com.towermarsh.opendata.plugin.PluginLogContext

- `current()`
- `open(String, UUID)`

### com.towermarsh.opendata.plugin.PluginLogContext.Entry

- `equals(Object)`
- `hashCode()`
- `pluginId()`
- `runId()`
- `toString()`

### com.towermarsh.opendata.plugin.PluginLogContext.Scope

- `close()`

### com.towermarsh.opendata.plugin.PluginMetrics

- `equals(Object)`
- `hashCode()`
- `inserted()`
- `read()`
- `skipped()`
- `toString()`
- `updated()`

### com.towermarsh.opendata.plugin.PluginRegistrar

- `pluginId()`
- `register(DatabaseResourceManager)`

### com.towermarsh.opendata.setup.InitialisationRequest

- `administrator()`
- `administratorPassword()`
- `aesKeyFile()`
- `applicationPassword()`
- `applicationUser()`
- `database()`
- `equals(Object)`
- `hashCode()`
- `jdbcUrl(String)`
- `port()`
- `requirePassword(String, String)`
- `requireText(String, String)`
- `server()`
- `toString()`
- `trustServerCertificate()`
- `validateIdentifier(String, String)`

### com.towermarsh.opendata.setup.InitialisationService

- `asDisabled(PluginRegistration)`
- `initialise(InitialisationRequest, Consumer)`
- `prepareKey(Path)`
- `resolvePlugins()`

### com.towermarsh.opendata.setup.SqlServerInitialiser

- `createApplicationUser(Connection, InitialisationRequest)`
- `createDatabase(Connection, InitialisationRequest)`
- `createSqlLogin(Connection, InitialisationRequest)`
- `identifier(String)`
- `initialise(InitialisationRequest, Consumer)`
- `installPluginSchemas(InitialisationRequest, List, Consumer)`
- `runResource(Connection, String, String)`

### com.towermarsh.opendata.setup.SqlServerInitialiser.AdministratorDatabase

- `close()`
- `getConnection()`

### com.towermarsh.opendata.util.DateTimeParsers

- `formatDate(LocalDate)`
- `formatDate(LocalDate, DateTimeFormatter)`
- `parse(String, TemporalQuery, List)`
- `parse(String, TemporalQuery, List, String)`
- `parseDate(String)`
- `parseDate(String, List)`
- `parseInstant(String)`

### com.towermarsh.opendata.util.FileArchives

- `moveAll(Path, List, Function, Function)`

### com.towermarsh.opendata.util.PathDigestSupport

- `countFiles(Path)`
- `fileName(Path)`
- `listFiles(Path, Predicate, Comparator)`
- `sha256(Path)`

### com.towermarsh.opendata.validation.PluginPropertyValues

- `booleanValue(String, boolean)`
- `decimal(String, BigDecimal)`
- `doubleValue(String, double)`
- `duration(String, Duration)`
- `httpRetryPolicy()`
- `httpTimeout(HttpTimeoutProperty)`
- `httpTimeout(HttpTimeoutProperty, Duration)`
- `integer(String, int)`
- `invalid(String, String, Exception)`
- `longValue(String, long)`
- `missing(String)`
- `optionalDate(String)`
- `optionalDateTime(String)`
- `optionalTime(String)`
- `parse(String, String, ValueParser, String)`
- `parseOptional(String, ValueParser, String)`
- `parseRequired(String, ValueParser, String)`
- `parseValue(String, String, ValueParser, String)`
- `path(String, Path)`
- `raw(String)`
- `requiredDate(String)`
- `requiredDateTime(String)`
- `requiredDouble(String)`
- `requiredPath(String)`
- `requiredText(String)`
- `requiredTime(String)`
- `text(String, String)`
- `uri(String, URI)`

### com.towermarsh.opendata.validation.ValueParser

- `parse(String)`


## Post-baseline note
Phase 6.1 consolidates ValidationRules and PropertyParsers into API DataValues and replaces Common ValueParser with DataValues.Parser<T>. The preceding inventory intentionally represents the baseline commit, not the current branch. Regenerate from fresh Javadoc after strict verification.


## Batch 6.2 update (4.5.0)
Common JDBC `PersistenceResult` replaces four provider persistence records and provides `toMetrics(read)`. The two-count `JdbcUpsertResult` and API `PluginMetrics` retain distinct contracts. Processed-file adapters and source metadata records remain distinct. No new module dependencies. Generated Javadoc and full verification pending.
