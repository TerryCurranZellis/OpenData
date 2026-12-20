# Release 4.5.0 — test ownership inventory

11 December 2026. File-level inventory, not executed coverage. Exact same-module naming is only a candidate association; other types may be exercised through grouped or launcher integration tests. Interfaces, declarative enums and trivial carriers do not necessarily need independent tests. Every unconfirmed association requires review using source and JaCoCo evidence before claiming complete appropriate coverage.

| Production type (module-relative path) | Same-module named test | Evidence status |
|---|---|---|
| `opendata-api/com/towermarsh/opendata/config/model/AuthenticationType.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/CredentialLocation.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/CredentialReference.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/DatasetFormat.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/DownloadStrategyType.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/EndpointType.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/HttpMethod.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/HttpTimeoutProperty.java` | `HttpTimeoutPropertyTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/config/model/LinkDiscoveryDefinition.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/PluginDefinition.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/PluginDirectoryProperty.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/PluginEndpointDefinition.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/PluginPropertyDefinition.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/config/model/PluginPropertyType.java` | `PluginPropertyTypeTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/database/DatabaseAccessException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/database/DatabaseException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/database/DatabasePoolSnapshot.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/database/DatabaseResourceManager.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/database/SqlBatchParser.java` | `SqlBatchParserTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/database/UnavailableDatabaseResourceManager.java` | `UnavailableDatabaseResourceManagerTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/domain/energy/PaymentMethod.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/domain/energy/TariffType.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/domain/weather/WmoWeatherCode.java` | `WmoWeatherCodeTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/exception/ConfigurationException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/exception/DiscoveryException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/exception/DownloadException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/exception/ImportException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/exception/OpenDataException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/exception/PluginException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/foundation/ApplicationIdentity.java` | `ApplicationIdentityTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/foundation/CollectionCopies.java` | `CollectionCopiesTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/foundation/DataValues.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/foundation/DiscoveryTextNormalizer.java` | `DiscoveryTextNormalizerTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/foundation/DurationFormatter.java` | `DurationFormatterTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/foundation/ExceptionMessages.java` | `ExceptionMessagesTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/foundation/HttpRequests.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/foundation/HttpRetryPolicy.java` | `HttpRetryPolicyTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/foundation/SqlNames.java` | `SqlNamesTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/plugin/OpenDataPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/plugin/PluginDescriptor.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/plugin/PluginExecutionContext.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/plugin/PluginLogContext.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-api/com/towermarsh/opendata/plugin/PluginMetrics.java` | `PluginMetricsTest.java` | Named test; execution pending |
| `opendata-api/com/towermarsh/opendata/plugin/PluginRegistrar.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/csv/CsvFields.java` | `CsvFieldsTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/csv/CsvRecordReader.java` | `CsvRecordReaderTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/SqlResourcePluginRegistrar.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/SqlScriptExecutor.java` | `SqlScriptExecutorTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/AbstractJdbcUpsertAdapter.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcBatchExecutor.java` | `JdbcBatchExecutorTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcCompletedFileKeys.java` | `JdbcCompletedFileKeysTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcConnectionCleanup.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcStatementBinder.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcTransaction.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcTransactionTemplate.java` | `JdbcTransactionTemplateTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcTransactions.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcUpsertAdapter.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcUpsertExecutor.java` | `JdbcUpsertExecutorTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/JdbcUpsertResult.java` | `JdbcUpsertResultTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/common/database/jdbc/PersistenceResult.java` | `PersistenceResultTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/download/strategy/DirectHttpDownloadStrategy.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/download/strategy/HtmlLinkDiscoveryStrategy.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/download/strategy/HtmlLinkResolver.java` | `HtmlLinkResolverTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/download/strategy/ResolvedDownload.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/util/DateTimeParsers.java` | `DateTimeParsersTest.java` | Named test; execution pending |
| `opendata-common/com/towermarsh/opendata/util/FileOperations.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-common/com/towermarsh/opendata/validation/PluginPropertyValues.java` | `PluginPropertyValuesTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/OpenData.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/app/ApplicationInfo.java` | `ApplicationInfoTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/app/ExecutionStatus.java` | `ExecutionStatusTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/app/OpenDataApplication.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/cli/CommandLineArguments.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/cli/CommandLineArgumentsProcessor.java` | `CommandLineArgumentsProcessorTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/cli/CommandLineProcessingException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/cli/PluginCommand.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/AesConfigurationPasswordCipher.java` | `AesConfigurationPasswordCipherTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ApplicationBootstrapProperties.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ApplicationBootstrapPropertiesLoader.java` | `ApplicationBootstrapPropertiesLoaderTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ApplicationPropertyValues.java` | `ApplicationPropertyValuesTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ApplicationRuntimeConfiguration.java` | `ApplicationRuntimeConfigurationTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ClasspathConfigurationPropertiesSource.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationBackupDecoder.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationBackupFile.java` | `ConfigurationBackupFileTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationBackupService.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationCatalogue.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationDatabaseSnapshot.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationDefaultsExporter.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationEditPolicy.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationEditService.java` | `ConfigurationEditServiceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationEditSession.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationInspectionService.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationMaintenance.java` | `ConfigurationMaintenanceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationMergePlanner.java` | `ConfigurationMergePlannerTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationMigrationRegistry.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationPasswordCipher.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationPropertiesSource.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationPropertyReader.java` | `ConfigurationPropertyReaderTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationRecoveryPlan.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationRecoveryPlanner.java` | `ConfigurationRecoveryPlannerTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationRecoveryService.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationRegistrationPlanner.java` | `ConfigurationRegistrationPlannerTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationRegistrationService.java` | `ConfigurationRegistrationServiceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationSynchronisationPlan.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationSynchronisationPlanner.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationSynchronisationService.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationValidation.java` | `ConfigurationValidationTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/ConfigurationValueProtection.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/DatabasePoolConfiguration.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/ExecutionConfiguration.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/HttpTimeoutProperties.java` | `HttpTimeoutPropertiesTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/JdbcConfigurationPropertiesSource.java` | `JdbcConfigurationPropertiesSourceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/JdbcConfigurationSnapshotStore.java` | `JdbcConfigurationSnapshotStoreTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/LoggingConfiguration.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/PluginConfigurationDirectoryScanner.java` | `PluginConfigurationDirectoryScannerTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/PluginDefinitionLoader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/PluginDefinitionValidator.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/PluginRegistration.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/PluginRegistrationResolver.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/config/PropertiesFileConfigurationPropertiesSource.java` | `PropertiesFileConfigurationPropertiesSourceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/config/PropertiesPluginDefinitionLoader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/DatabaseConnectionManager.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/DatabaseHealthCheck.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/DatabaseRepository.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/SQLServerResource.java` | `SQLServerResourceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/database/SqlServerRepository.java` | `SqlServerRepositoryTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/database/audit/IngestionAuditRepository.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/audit/IngestionRunCompletion.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/audit/IngestionStatus.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/audit/SourceFileMetadata.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/database/audit/SqlServerIngestionAuditRepository.java` | `SqlServerIngestionAuditRepositoryTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/logging/ContextualLogFormatter.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/logging/LoggingManager.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/ClasspathPluginRegistry.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/JdbcPluginRegistry.java` | `JdbcPluginRegistryTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/plugin/JdbcPluginRunAudit.java` | `JdbcPluginRunAuditTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/plugin/NoOpPluginRunAudit.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginExceptionHandler.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginExecutionCoordinator.java` | `PluginExecutionCoordinatorTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginExecutionSummary.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginExecutionSupport.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginFactory.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginFailureReport.java` | `PluginFailureReportTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginRegistrarLocator.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginRegistry.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginRegistryException.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginRunAudit.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginRunResult.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginRunStatus.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginSelectionResolver.java` | `PluginSelectionResolverTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/core/plugin/PluginThreadFactory.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/ReflectionPluginFactory.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/core/plugin/ResolvedPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/discovery/DiscoveredLink.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/discovery/DiscoveredLinkSelector.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/discovery/HighestScoringLinkSelector.java` | `HighestScoringLinkSelectorTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/discovery/HtmlLinkDiscoverer.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/discovery/JsoupHtmlLinkDiscoverer.java` | `JsoupHtmlLinkDiscovererTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/discovery/LinkDiscoveryRequest.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/download/DataDownloader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/download/DownloadResult.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/download/HttpDataDownloader.java` | `HttpDataDownloaderTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/download/HttpDownloadOptions.java` | `HttpDownloadOptionsTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/etl/ExtractService.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/etl/LoadService.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/etl/TransformService.java` | `TransformServiceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/ConfigurationDisplayEntry.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/ConfigurationDisplayMasker.java` | `ConfigurationDisplayMaskerTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/ConfigurationManagementComparison.java` | `ConfigurationManagementComparisonTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/ConfigurationManagementController.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/ConfigurationManagementGateway.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/ConfigurationManagementSnapshot.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/GuiLauncher.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/InitialisationWizard.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/JavaFxLogHandler.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/LogSnapshot.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/LogViewerService.java` | `LogViewerServiceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataAboutApplication.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataDialogs.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataExecutionWindow.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataGuiApplication.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataHelpContent.java` | `OpenDataHelpContentTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataHelpLauncher.java` | `OpenDataHelpLauncherTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataInformationDialogs.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataMainController.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/OpenDataSplashScreen.java` | `OpenDataSplashScreenTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/PluginAdministrationGateway.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/PluginDetailGateway.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/PluginExecutionGateway.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/PluginRegistrationCandidate.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/PluginRow.java` | `PluginRowTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/PluginSelectionSupport.java` | `PluginSelectionSupportTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/PluginTableDataLoader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/gui/PluginTableDataService.java` | `PluginTableDataServiceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/gui/PluginTableEntry.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/model/DataFile.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/model/DataSourceDefinition.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/model/DatasetDefinition.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/model/ImportResult.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/parser/CsvDataParser.java` | `CsvDataParserTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/parser/CsvParserOptions.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/parser/DataFormat.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/parser/DataParser.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/parser/DataParserFactory.java` | `DataParserFactoryTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/parser/ExcelDataParser.java` | `ExcelDataParserTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/parser/ExcelParserOptions.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/parser/JsonDataParser.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-core/com/towermarsh/opendata/setup/InitialisationRequest.java` | `InitialisationRequestTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/setup/InitialisationService.java` | `InitialisationServiceTest.java` | Named test; execution pending |
| `opendata-core/com/towermarsh/opendata/setup/SqlServerInitialiser.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-launcher/com/towermarsh/opendata/launcher/OpenDataLauncher.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoCkanClient.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoCsv.java` | `NesoCsvTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoExtraction.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoResource.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoResourceDownloader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoResourceReader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electric/NesoSettings.java` | `NesoSettingsTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/ElectricDemandFinalise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/ElectricDemandInitialise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/ElectricDemandPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/RegisterPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/extract/ElectricDemandExtract.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/load/ElectricDemandLoad.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/transform/DemandRecord.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricdemand/transform/ElectricDemandTransform.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/ElectricSupplyFinalise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/ElectricSupplyInitialise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/ElectricSupplyPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/RegisterPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/extract/ElectricSupplyExtract.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/load/ElectricSupplyLoad.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/transform/ElectricSupplyTransform.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/electricsupply/transform/GenerationMixRecord.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/OctopusConfiguration.java` | `OctopusConfigurationTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/OctopusFinalise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/OctopusInitialise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/OctopusPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/RegisterPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/extract/ExtractedOctopusStatement.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/extract/PdfTextExtractor.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/load/ElectricityRecordUpsertAdapter.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/load/GasRecordUpsertAdapter.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/load/OctopusBillingTarget.java` | `OctopusBillingTargetTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/transform/OctopusParseResult.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/transform/OctopusStatementParser.java` | `OctopusStatementParserTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/transform/model/BillingRecordValidation.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/transform/model/ElectricityRecord.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/common/transform/model/GasRecord.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/extract/OctopusExtract.java` | `OctopusExtractTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/extract/OctopusProcessedFileRepository.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/load/OctopusLoad.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/load/OctopusPersistenceRepository.java` | `OctopusPersistenceRepositoryTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopus/transform/OctopusTransform.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentConfiguration.java` | `OctopusAdjustmentConfigurationTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentFinalise.java` | `OctopusAdjustmentFinaliseTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentInitialise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/OctopusAdjustmentPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/RegisterPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/extract/ExtractedOctopusAdjustment.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/extract/OctopusAdjustmentExtract.java` | `OctopusAdjustmentExtractTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/extract/OctopusAdjustmentProcessedFileRepository.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/load/OctopusAdjustmentLoad.java` | `OctopusAdjustmentLoadTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/load/OctopusAdjustmentPersistenceRepository.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/transform/OctopusAdjustmentParseResult.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/octopusadjustment/transform/OctopusAdjustmentTransform.java` | `OctopusAdjustmentTransformTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/OfgemConfiguration.java` | `OfgemConfigurationTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/OfgemFinalise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/OfgemInitialise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/OfgemPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/RegisterPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/extract/OfgemOutputColumn.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/extract/OfgemPriceCapWorkbookExtractor.java` | `OfgemPriceCapWorkbookExtractorTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/extract/OfgemWorkbookDownloader.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/load/OfgemLoad.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/load/OfgemPersistenceRepository.java` | `OfgemPersistenceRepositoryTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemConsumptionBasis.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPaymentMethod.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPriceCapLevel.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPriceCapPeriod.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemPriceCapWorkbookData.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemRegion.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/ofgem/transform/OfgemWorkbookDataValidator.java` | `OfgemWorkbookDataValidatorTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoConfiguration.java` | `OpenMeteoConfigurationTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoFinalise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoInitialise.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/OpenMeteoPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/RegisterPlugin.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/extract/OpenMeteoDownloader.java` | `OpenMeteoDownloaderTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/extract/OpenMeteoExtract.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/load/OpenMeteoLoad.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/load/OpenMeteoRepository.java` | `OpenMeteoRepositoryTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/transform/DailyWeatherRecord.java` | `DailyWeatherRecordTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoResponse.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoResponseExtractor.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoResponseValidator.java` | `OpenMeteoResponseValidatorTest.java` | Named test; execution pending |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoTransform.java` | — | Review grouped/indirect coverage or exemption |
| `opendata-plugins/com/towermarsh/opendata/plugin/openmeteo/transform/OpenMeteoTransformer.java` | — | Review grouped/indirect coverage or exemption |

## Coverage acceptance procedure

Run the full reactor with JaCoCo; inspect each module's target/site/jacoco/index.html and Plugins integration reports (4.5.1 amendment; Launcher contains no tests). Map grouped tests to the classes they exercise. For uncovered behavioural code add focused tests or documented, reviewed justification (e.g. interface, declarative enum, trivial carrier or manual GUI integration). File naming alone is not coverage evidence. Four focused tests added in batch 6.7: PluginMetricsTest, HttpTimeoutPropertyTest, JdbcUpsertResultTest and HttpDownloadOptionsTest. No full test execution available during this review.
