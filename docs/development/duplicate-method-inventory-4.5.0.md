# Duplicate method inventory

**Baseline:** `367e96019035017e22206ef9fd1c966d3b4e3561` (main)  
**Target:** 4.5.0 — ADR-0069 Phase 6.0  
**Status:** Draft for review; no implementation authorised.  
**Date:** 10 December 2026

## Source-confirmed review

| ID | Evidence | Recommendation |
|---|---|---|
| P6-001 | ValidationRules, ConfigurationValidation, SourceFileMetadata, ExtractedOctopusStatement, ExtractedOctopusAdjustment, PluginDescriptor, InitialisationRequest, OfgemPriceCapLevel, OfgemPriceCapPeriod: requireText(String,String) | Reuse API primitives only where null exception, whitespace handling and messages remain equivalent. ConfigurationValidation already delegates and must preserve ConfigurationException. InitialisationRequest uses strip rather than trim; keep password validation separate. |
| P6-002 | OctopusPersistenceResult, OctopusAdjustmentPersistenceResult, OfgemPersistenceResult, OpenMeteoPersistenceResult each hold three long counts | Consider common persistence result; Octopus currently accepts negatives while others reject; explicit decision required. JdbcUpsertResult only has two counts; PluginMetrics also has read count. Do not conflate. |
| P6-003 | SourceFileMetadata and ExtractedOctopusAdjustment lowercase SHA-256 with Locale.ROOT and match 64 hex chars | Consider API validation helper; preserve distinct messages, null handling. ExtractedOctopusStatement currently does not enforce hex length; do not silently tighten. |
| P6-004 | OctopusProcessedFileRepository and OctopusAdjustmentProcessedFileRepository both delegate to JdbcCompletedFileKeys.read | Retain thin provider adapters by default: table names and error context differ; underlying SQL already shared. |
| P6-005 | SourceFileMetadata and both extracted Octopus records expose filename, size, hash | Retain records; URI/time vs Path/date/text represent different domain concepts. Share validation only. |

## Mechanical signature matches
165 labels appear in multiple declaring types. These are candidates, not proven duplicates. Generated equals/hashCode/toString, enum values/valueOf, record accessors, interface implementations (execute, parse, registry, audit), and deliberate facades normally remain. Do not remove implementation based on this table. Different-signature semantic matches and private methods require further source review.

### `activeConnections()` (2)

- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabasePoolSnapshot`

### `apply(ConfigurationEditSession, String, Map)` (2)

- `com.towermarsh.opendata.config.ConfigurationEditService`
- `com.towermarsh.opendata.gui.ConfigurationManagementGateway`

### `archiveDirectory()` (3)

- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`

### `billDate()` (3)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.PdfEntry`

### `billPeriodEnd()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `billPeriodStart()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `close()` (7)

- `com.towermarsh.opendata.core.database.DatabaseConnectionManager`
- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabaseResourceManager`
- `com.towermarsh.opendata.database.UnavailableDatabaseResourceManager`
- `com.towermarsh.opendata.gui.JavaFxLogHandler`
- `com.towermarsh.opendata.plugin.PluginLogContext.Scope`
- `com.towermarsh.opendata.setup.SqlServerInitialiser.AdministratorDatabase`

### `close(Connection)` (2)

- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabaseResourceManager`

### `close(PreparedStatement)` (2)

- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabaseResourceManager`

### `close(ResultSet)` (2)

- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabaseResourceManager`

### `code()` (4)

- `com.towermarsh.opendata.domain.energy.PaymentMethod`
- `com.towermarsh.opendata.domain.weather.WmoWeatherCode`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPaymentMethod`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemRegion`

### `completed(PluginRunResult)` (3)

- `com.towermarsh.opendata.core.plugin.JdbcPluginRunAudit`
- `com.towermarsh.opendata.core.plugin.NoOpPluginRunAudit`
- `com.towermarsh.opendata.core.plugin.PluginRunAudit`

### `completeRun(long, IngestionRunCompletion)` (2)

- `com.towermarsh.opendata.core.database.audit.IngestionAuditRepository`
- `com.towermarsh.opendata.core.database.audit.SqlServerIngestionAuditRepository`

### `configuration()` (6)

- `com.towermarsh.opendata.plugin.octopus.OctopusPlugin`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentPlugin`
- `com.towermarsh.opendata.plugin.ofgem.OfgemInitialise`
- `com.towermarsh.opendata.plugin.ofgem.OfgemPlugin`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoInitialise`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoPlugin`

### `configurationVersion()` (2)

- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.plugin.PluginDescriptor`

### `connectTimeout()` (4)

- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`

### `contentType()` (2)

- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.download.strategy.ResolvedDownload`

### `create(ResolvedPlugin)` (2)

- `com.towermarsh.opendata.core.plugin.PluginFactory`
- `com.towermarsh.opendata.core.plugin.ReflectionPluginFactory`

### `current()` (5)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod`
- `com.towermarsh.opendata.plugin.PluginLogContext`

### `database()` (5)

- `com.towermarsh.opendata.config.ApplicationRuntimeConfiguration`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot`
- `com.towermarsh.opendata.gui.PluginAdministrationGateway.AdministrationContext`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`
- `com.towermarsh.opendata.setup.InitialisationRequest`

### `databaseUser()` (2)

- `com.towermarsh.opendata.config.ApplicationBootstrapProperties`
- `com.towermarsh.opendata.core.database.DatabaseHealthCheck.Result`

### `datasetId()` (4)

- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.ImportResult`
- `com.towermarsh.opendata.plugin.electric.NesoSettings`

### `decrypt(String)` (2)

- `com.towermarsh.opendata.config.AesConfigurationPasswordCipher`
- `com.towermarsh.opendata.config.ConfigurationPasswordCipher`

### `defaults()` (4)

- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.foundation.HttpRetryPolicy`
- `com.towermarsh.opendata.parser.CsvParserOptions`
- `com.towermarsh.opendata.parser.ExcelParserOptions`

### `defaultValue()` (2)

- `com.towermarsh.opendata.config.model.HttpTimeoutProperty`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`

### `definition()` (2)

- `com.towermarsh.opendata.core.plugin.ResolvedPlugin`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`

### `deleteQuietly(Path)` (2)

- `com.towermarsh.opendata.download.HttpDataDownloader`
- `com.towermarsh.opendata.download.strategy.DirectHttpDownloadStrategy`

### `description()` (8)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.domain.weather.WmoWeatherCode`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.gui.PluginTableEntry`
- `com.towermarsh.opendata.model.DataSourceDefinition`
- `com.towermarsh.opendata.plugin.PluginDescriptor`

### `descriptor()` (4)

- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.PluginState`
- `com.towermarsh.opendata.config.PluginRegistration`
- `com.towermarsh.opendata.core.plugin.ResolvedPlugin`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`

### `discover(LinkDiscoveryRequest)` (2)

- `com.towermarsh.opendata.discovery.HtmlLinkDiscoverer`
- `com.towermarsh.opendata.discovery.JsoupHtmlLinkDiscoverer`

### `displayName()` (6)

- `com.towermarsh.opendata.app.ExecutionStatus`
- `com.towermarsh.opendata.cli.PluginCommand`
- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.core.plugin.PluginRunStatus`
- `com.towermarsh.opendata.gui.PluginRegistrationCandidate`
- `com.towermarsh.opendata.plugin.PluginDescriptor`

### `download()` (2)

- `com.towermarsh.opendata.plugin.ofgem.extract.OfgemWorkbookDownloader`
- `com.towermarsh.opendata.plugin.openmeteo.extract.OpenMeteoDownloader`

### `download(URI, Path)` (2)

- `com.towermarsh.opendata.download.DataDownloader`
- `com.towermarsh.opendata.download.HttpDataDownloader`

### `downloadedAt()` (2)

- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.model.DataFile`

### `dryRun()` (2)

- `com.towermarsh.opendata.cli.CommandLineArguments`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`

### `duration(String, Duration)` (2)

- `com.towermarsh.opendata.config.ApplicationPropertyValues`
- `com.towermarsh.opendata.validation.PluginPropertyValues`

### `electricityRecords()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult`

### `enabled()` (4)

- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.config.model.PluginEndpointDefinition`
- `com.towermarsh.opendata.gui.PluginTableEntry`
- `com.towermarsh.opendata.plugin.PluginDescriptor`

### `encrypt(String)` (2)

- `com.towermarsh.opendata.config.AesConfigurationPasswordCipher`
- `com.towermarsh.opendata.config.ConfigurationPasswordCipher`

### `endDate()` (3)

- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration.DateRange`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`

### `endReadingDate()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `endReadingType()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `endReadingValue()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `energyUsedKwh()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `equals(Object)` (82)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.cli.CommandLineArguments`
- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertResult`
- `com.towermarsh.opendata.config.ApplicationBootstrapProperties`
- `com.towermarsh.opendata.config.ApplicationRuntimeConfiguration`
- `com.towermarsh.opendata.config.ConfigurationBackupFile.DecodedBackup`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.PluginState`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.StoredProperty`
- `com.towermarsh.opendata.config.DatabasePoolConfiguration`
- `com.towermarsh.opendata.config.ExecutionConfiguration`
- `com.towermarsh.opendata.config.LoggingConfiguration`
- `com.towermarsh.opendata.config.model.CredentialReference`
- `com.towermarsh.opendata.config.model.LinkDiscoveryDefinition`
- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.config.model.PluginEndpointDefinition`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.config.PluginRegistration`
- `com.towermarsh.opendata.core.database.audit.IngestionRunCompletion`
- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.core.database.DatabaseHealthCheck.Result`
- `com.towermarsh.opendata.core.plugin.PluginExecutionSummary`
- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.core.plugin.ResolvedPlugin`
- `com.towermarsh.opendata.database.DatabasePoolSnapshot`
- `com.towermarsh.opendata.discovery.DiscoveredLink`
- `com.towermarsh.opendata.discovery.HighestScoringLinkSelector.ScoredLink`
- `com.towermarsh.opendata.discovery.LinkDiscoveryRequest`
- `com.towermarsh.opendata.download.DownloadResult`
- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.download.strategy.ResolvedDownload`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`
- `com.towermarsh.opendata.foundation.HttpRetryPolicy`
- `com.towermarsh.opendata.gui.ConfigurationDisplayEntry`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section`
- `com.towermarsh.opendata.gui.LogSnapshot`
- `com.towermarsh.opendata.gui.PluginAdministrationGateway.AdministrationContext`
- `com.towermarsh.opendata.gui.PluginRegistrationCandidate`
- `com.towermarsh.opendata.gui.PluginTableDataService.LatestRun`
- `com.towermarsh.opendata.gui.PluginTableEntry`
- `com.towermarsh.opendata.model.DataFile`
- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.DataSourceDefinition`
- `com.towermarsh.opendata.model.ImportResult`
- `com.towermarsh.opendata.parser.CsvParserOptions`
- `com.towermarsh.opendata.parser.ExcelParserOptions`
- `com.towermarsh.opendata.plugin.electric.NesoExtraction`
- `com.towermarsh.opendata.plugin.electric.NesoResource`
- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord`
- `com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.MeterReading`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.PdfEntry`
- `com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult`
- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`
- `com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult`
- `com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor.ColumnMeaning`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData`
- `com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration.DateRange`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse.Daily`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse`
- `com.towermarsh.opendata.plugin.PluginDescriptor`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`
- `com.towermarsh.opendata.plugin.PluginLogContext.Entry`
- `com.towermarsh.opendata.plugin.PluginMetrics`
- `com.towermarsh.opendata.setup.InitialisationRequest`

### `execute(LocalDate, LocalDate)` (2)

- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoInitialise`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoPlugin`

### `execute(PluginExecutionContext)` (13)

- `com.towermarsh.opendata.plugin.electricdemand.ElectricDemandInitialise`
- `com.towermarsh.opendata.plugin.electricdemand.ElectricDemandPlugin`
- `com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyInitialise`
- `com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyPlugin`
- `com.towermarsh.opendata.plugin.octopus.OctopusInitialise`
- `com.towermarsh.opendata.plugin.octopus.OctopusPlugin`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentInitialise`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentPlugin`
- `com.towermarsh.opendata.plugin.ofgem.OfgemInitialise`
- `com.towermarsh.opendata.plugin.ofgem.OfgemPlugin`
- `com.towermarsh.opendata.plugin.OpenDataPlugin`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoInitialise`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoPlugin`

### `exists(Connection, T, C)` (2)

- `com.towermarsh.opendata.common.database.jdbc.AbstractJdbcUpsertAdapter`
- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertAdapter`

### `export(Path, boolean, List, boolean)` (2)

- `com.towermarsh.opendata.config.ConfigurationBackupService`
- `com.towermarsh.opendata.config.ConfigurationDefaultsExporter`

### `extract(NesoSettings)` (2)

- `com.towermarsh.opendata.plugin.electricdemand.extract.ElectricDemandExtract`
- `com.towermarsh.opendata.plugin.electricsupply.extract.ElectricSupplyExtract`

### `extract(Path)` (2)

- `com.towermarsh.opendata.plugin.octopus.common.extract.PdfTextExtractor`
- `com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor`

### `field(CSVRecord, String...)` (2)

- `com.towermarsh.opendata.common.csv.CsvFields`
- `com.towermarsh.opendata.plugin.electric.NesoCsv`

### `file()` (4)

- `com.towermarsh.opendata.download.DownloadResult`
- `com.towermarsh.opendata.gui.LogSnapshot`
- `com.towermarsh.opendata.gui.PluginRegistrationCandidate`
- `com.towermarsh.opendata.plugin.electric.NesoResource`

### `fileName()` (4)

- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.discovery.DiscoveredLink`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`

### `filePath()` (2)

- `com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader`
- `com.towermarsh.opendata.model.DataFile`

### `finalise(NesoExtraction, PluginMetrics, boolean, boolean)` (2)

- `com.towermarsh.opendata.plugin.electricdemand.ElectricDemandFinalise`
- `com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyFinalise`

### `find(String)` (3)

- `com.towermarsh.opendata.core.plugin.ClasspathPluginRegistry`
- `com.towermarsh.opendata.core.plugin.JdbcPluginRegistry`
- `com.towermarsh.opendata.core.plugin.PluginRegistry`

### `findProcessedFileKeys()` (2)

- `com.towermarsh.opendata.plugin.octopus.extract.OctopusProcessedFileRepository`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.OctopusAdjustmentProcessedFileRepository`

### `flush()` (2)

- `com.towermarsh.opendata.core.logging.LoggingManager`
- `com.towermarsh.opendata.gui.JavaFxLogHandler`

### `format(Cell, DataFormatter, FormulaEvaluator)` (2)

- `com.towermarsh.opendata.parser.ExcelDataParser`
- `com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor`

### `from(PluginDefinition)` (4)

- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`

### `gasRecords()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult`

### `generatedKey(PreparedStatement, String)` (2)

- `com.towermarsh.opendata.core.database.audit.SqlServerIngestionAuditRepository`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceRepository`

### `getConnection()` (5)

- `com.towermarsh.opendata.core.database.DatabaseConnectionManager`
- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabaseResourceManager`
- `com.towermarsh.opendata.database.UnavailableDatabaseResourceManager`
- `com.towermarsh.opendata.setup.SqlServerInitialiser.AdministratorDatabase`

### `getDatasetId()` (2)

- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.ImportResult`

### `getName()` (2)

- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.DataSourceDefinition`

### `getPoolSnapshot()` (3)

- `com.towermarsh.opendata.core.database.DatabaseConnectionManager`
- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabaseResourceManager`

### `hasChanges()` (2)

- `com.towermarsh.opendata.config.ConfigurationRecoveryPlan`
- `com.towermarsh.opendata.config.ConfigurationSynchronisationPlan`

### `hashCode()` (82)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.cli.CommandLineArguments`
- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertResult`
- `com.towermarsh.opendata.config.ApplicationBootstrapProperties`
- `com.towermarsh.opendata.config.ApplicationRuntimeConfiguration`
- `com.towermarsh.opendata.config.ConfigurationBackupFile.DecodedBackup`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.PluginState`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.StoredProperty`
- `com.towermarsh.opendata.config.DatabasePoolConfiguration`
- `com.towermarsh.opendata.config.ExecutionConfiguration`
- `com.towermarsh.opendata.config.LoggingConfiguration`
- `com.towermarsh.opendata.config.model.CredentialReference`
- `com.towermarsh.opendata.config.model.LinkDiscoveryDefinition`
- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.config.model.PluginEndpointDefinition`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.config.PluginRegistration`
- `com.towermarsh.opendata.core.database.audit.IngestionRunCompletion`
- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.core.database.DatabaseHealthCheck.Result`
- `com.towermarsh.opendata.core.plugin.PluginExecutionSummary`
- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.core.plugin.ResolvedPlugin`
- `com.towermarsh.opendata.database.DatabasePoolSnapshot`
- `com.towermarsh.opendata.discovery.DiscoveredLink`
- `com.towermarsh.opendata.discovery.HighestScoringLinkSelector.ScoredLink`
- `com.towermarsh.opendata.discovery.LinkDiscoveryRequest`
- `com.towermarsh.opendata.download.DownloadResult`
- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.download.strategy.ResolvedDownload`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`
- `com.towermarsh.opendata.foundation.HttpRetryPolicy`
- `com.towermarsh.opendata.gui.ConfigurationDisplayEntry`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section`
- `com.towermarsh.opendata.gui.LogSnapshot`
- `com.towermarsh.opendata.gui.PluginAdministrationGateway.AdministrationContext`
- `com.towermarsh.opendata.gui.PluginRegistrationCandidate`
- `com.towermarsh.opendata.gui.PluginTableDataService.LatestRun`
- `com.towermarsh.opendata.gui.PluginTableEntry`
- `com.towermarsh.opendata.model.DataFile`
- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.DataSourceDefinition`
- `com.towermarsh.opendata.model.ImportResult`
- `com.towermarsh.opendata.parser.CsvParserOptions`
- `com.towermarsh.opendata.parser.ExcelParserOptions`
- `com.towermarsh.opendata.plugin.electric.NesoExtraction`
- `com.towermarsh.opendata.plugin.electric.NesoResource`
- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord`
- `com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.MeterReading`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.PdfEntry`
- `com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult`
- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`
- `com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult`
- `com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor.ColumnMeaning`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData`
- `com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration.DateRange`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse.Daily`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse`
- `com.towermarsh.opendata.plugin.PluginDescriptor`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`
- `com.towermarsh.opendata.plugin.PluginLogContext.Entry`
- `com.towermarsh.opendata.plugin.PluginMetrics`
- `com.towermarsh.opendata.setup.InitialisationRequest`

### `hrefPattern()` (2)

- `com.towermarsh.opendata.config.model.LinkDiscoveryDefinition`
- `com.towermarsh.opendata.discovery.LinkDiscoveryRequest`

### `id()` (3)

- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section`
- `com.towermarsh.opendata.plugin.PluginDescriptor`

### `idleConnections()` (2)

- `com.towermarsh.opendata.core.database.SQLServerResource`
- `com.towermarsh.opendata.database.DatabasePoolSnapshot`

### `implementationClass()` (2)

- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.plugin.PluginDescriptor`

### `initialise(InitialisationRequest, Consumer)` (2)

- `com.towermarsh.opendata.setup.InitialisationService`
- `com.towermarsh.opendata.setup.SqlServerInitialiser`

### `initialize()` (2)

- `com.towermarsh.opendata.gui.ConfigurationManagementController`
- `com.towermarsh.opendata.gui.OpenDataMainController`

### `inputDirectory()` (2)

- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`

### `insert(Connection, T, C)` (2)

- `com.towermarsh.opendata.common.database.jdbc.AbstractJdbcUpsertAdapter`
- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertAdapter`

### `insert(String, List)` (2)

- `com.towermarsh.opendata.core.database.SqlServerRepository`
- `com.towermarsh.opendata.core.database.DatabaseRepository`

### `inserted()` (6)

- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertResult`
- `com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult`
- `com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult`
- `com.towermarsh.opendata.plugin.PluginMetrics`

### `integer(String, int)` (2)

- `com.towermarsh.opendata.config.ApplicationPropertyValues`
- `com.towermarsh.opendata.validation.PluginPropertyValues`

### `isEncrypted(String)` (2)

- `com.towermarsh.opendata.config.AesConfigurationPasswordCipher`
- `com.towermarsh.opendata.config.ConfigurationPasswordCipher`

### `isSuccessful()` (2)

- `com.towermarsh.opendata.download.DownloadResult`
- `com.towermarsh.opendata.model.ImportResult`

### `key()` (2)

- `com.towermarsh.opendata.config.model.HttpTimeoutProperty`
- `com.towermarsh.opendata.config.model.PluginDirectoryProperty`

### `latitude()` (3)

- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse`

### `list()` (3)

- `com.towermarsh.opendata.core.plugin.ClasspathPluginRegistry`
- `com.towermarsh.opendata.core.plugin.JdbcPluginRegistry`
- `com.towermarsh.opendata.core.plugin.PluginRegistry`

### `load()` (6)

- `com.towermarsh.opendata.foundation.ApplicationIdentity`
- `com.towermarsh.opendata.gui.ConfigurationManagementGateway`
- `com.towermarsh.opendata.gui.LogViewerService`
- `com.towermarsh.opendata.gui.OpenDataHelpContent`
- `com.towermarsh.opendata.gui.PluginTableDataLoader`
- `com.towermarsh.opendata.gui.PluginTableDataService`

### `load(List, PluginExecutionContext)` (2)

- `com.towermarsh.opendata.plugin.electricdemand.load.ElectricDemandLoad`
- `com.towermarsh.opendata.plugin.electricsupply.load.ElectricSupplyLoad`

### `load(Map)` (2)

- `com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader`
- `com.towermarsh.opendata.config.ApplicationRuntimeConfiguration`

### `load(String, Map)` (2)

- `com.towermarsh.opendata.config.PluginDefinitionLoader`
- `com.towermarsh.opendata.config.PropertiesPluginDefinitionLoader`

### `loadApplicationProperties()` (4)

- `com.towermarsh.opendata.config.ClasspathConfigurationPropertiesSource`
- `com.towermarsh.opendata.config.ConfigurationPropertiesSource`
- `com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource`
- `com.towermarsh.opendata.config.PropertiesFileConfigurationPropertiesSource`

### `loadPluginProperties(String)` (4)

- `com.towermarsh.opendata.config.ClasspathConfigurationPropertiesSource`
- `com.towermarsh.opendata.config.ConfigurationPropertiesSource`
- `com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource`
- `com.towermarsh.opendata.config.PropertiesFileConfigurationPropertiesSource`

### `locationName()` (2)

- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`

### `longitude()` (3)

- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse`

### `main(String[])` (2)

- `com.towermarsh.opendata.launcher.OpenDataLauncher`
- `com.towermarsh.opendata.OpenData`

### `message()` (2)

- `com.towermarsh.opendata.core.database.audit.IngestionRunCompletion`
- `com.towermarsh.opendata.download.DownloadResult`

### `meterId()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `name()` (7)

- `com.towermarsh.opendata.config.model.CredentialReference`
- `com.towermarsh.opendata.config.model.PluginEndpointDefinition`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section`
- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.DataSourceDefinition`
- `com.towermarsh.opendata.plugin.electric.NesoResource`

### `normaliseId(String)` (2)

- `com.towermarsh.opendata.core.plugin.ClasspathPluginRegistry`
- `com.towermarsh.opendata.core.plugin.JdbcPluginRegistry`

### `pageUri()` (2)

- `com.towermarsh.opendata.discovery.DiscoveredLink`
- `com.towermarsh.opendata.discovery.LinkDiscoveryRequest`

### `parse(CSVRecord)` (2)

- `com.towermarsh.opendata.plugin.electricdemand.transform.ElectricDemandTransform`
- `com.towermarsh.opendata.plugin.electricsupply.transform.ElectricSupplyTransform`

### `parse(Path)` (4)

- `com.towermarsh.opendata.parser.CsvDataParser`
- `com.towermarsh.opendata.parser.DataParser`
- `com.towermarsh.opendata.parser.ExcelDataParser`
- `com.towermarsh.opendata.parser.JsonDataParser`

### `parse(String)` (2)

- `com.towermarsh.opendata.config.model.DatasetFormat`
- `com.towermarsh.opendata.validation.ValueParser`

### `path()` (3)

- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.PdfEntry`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`

### `pluginId()` (6)

- `com.towermarsh.opendata.common.database.SqlResourcePluginRegistrar`
- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.gui.PluginRegistrationCandidate`
- `com.towermarsh.opendata.gui.PluginTableEntry`
- `com.towermarsh.opendata.plugin.PluginLogContext.Entry`
- `com.towermarsh.opendata.plugin.PluginRegistrar`

### `plugins()` (3)

- `com.towermarsh.opendata.config.ConfigurationCatalogue`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot`
- `com.towermarsh.opendata.config.ConfigurationSynchronisationPlan`

### `productName()` (2)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`

### `properties()` (3)

- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.PluginState`
- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.config.PluginRegistration`

### `property()` (2)

- `com.towermarsh.opendata.gui.ConfigurationDisplayEntry`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`

### `recordError(long, Long, Long, String, String, String, String)` (2)

- `com.towermarsh.opendata.core.database.audit.IngestionAuditRepository`
- `com.towermarsh.opendata.core.database.audit.SqlServerIngestionAuditRepository`

### `register(DatabaseResourceManager)` (2)

- `com.towermarsh.opendata.common.database.SqlResourcePluginRegistrar`
- `com.towermarsh.opendata.plugin.PluginRegistrar`

### `registerSourceFile(long, SourceFileMetadata)` (2)

- `com.towermarsh.opendata.core.database.audit.IngestionAuditRepository`
- `com.towermarsh.opendata.core.database.audit.SqlServerIngestionAuditRepository`

### `report()` (2)

- `com.towermarsh.opendata.config.ConfigurationRecoveryPlan`
- `com.towermarsh.opendata.config.ConfigurationSynchronisationPlan`

### `requestTimeout()` (4)

- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`

### `requiredText(String)` (2)

- `com.towermarsh.opendata.config.ApplicationPropertyValues`
- `com.towermarsh.opendata.validation.PluginPropertyValues`

### `requireEnabled(String)` (3)

- `com.towermarsh.opendata.core.plugin.ClasspathPluginRegistry`
- `com.towermarsh.opendata.core.plugin.JdbcPluginRegistry`
- `com.towermarsh.opendata.core.plugin.PluginRegistry`

### `requireText(String, String)` (9)

- `com.towermarsh.opendata.config.ConfigurationValidation`
- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.foundation.ValidationRules`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod`
- `com.towermarsh.opendata.plugin.PluginDescriptor`
- `com.towermarsh.opendata.setup.InitialisationRequest`

### `retryPolicy()` (3)

- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`

### `run()` (2)

- `com.towermarsh.opendata.config.JdbcConfigurationPropertiesSource.SqlWork`
- `com.towermarsh.opendata.core.plugin.JdbcPluginRegistry.SqlWork`

### `runId()` (3)

- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`
- `com.towermarsh.opendata.plugin.PluginLogContext.Entry`

### `select(List, List)` (2)

- `com.towermarsh.opendata.discovery.DiscoveredLinkSelector`
- `com.towermarsh.opendata.discovery.HighestScoringLinkSelector`

### `server()` (2)

- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot`
- `com.towermarsh.opendata.setup.InitialisationRequest`

### `sha256()` (3)

- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`

### `shouldMask(String, Map)` (2)

- `com.towermarsh.opendata.config.ConfigurationValueProtection`
- `com.towermarsh.opendata.gui.ConfigurationDisplayMasker`

### `show()` (3)

- `com.towermarsh.opendata.gui.InitialisationWizard`
- `com.towermarsh.opendata.gui.OpenDataExecutionWindow`
- `com.towermarsh.opendata.gui.OpenDataSplashScreen`

### `sizeBytes()` (3)

- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`

### `skipped()` (5)

- `com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult`
- `com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult`
- `com.towermarsh.opendata.plugin.PluginMetrics`

### `source()` (2)

- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section`
- `com.towermarsh.opendata.model.DatasetDefinition`

### `standingChargeRatePDay()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `standingChargeTotalGbp()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `start(Stage)` (2)

- `com.towermarsh.opendata.gui.OpenDataAboutApplication`
- `com.towermarsh.opendata.gui.OpenDataGuiApplication`

### `startDate()` (3)

- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration.DateRange`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`

### `started(UUID, String, String, Instant)` (3)

- `com.towermarsh.opendata.core.plugin.JdbcPluginRunAudit`
- `com.towermarsh.opendata.core.plugin.NoOpPluginRunAudit`
- `com.towermarsh.opendata.core.plugin.PluginRunAudit`

### `startReadingDate()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `startReadingType()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `startReadingValue()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `startRun(String, URI, String)` (2)

- `com.towermarsh.opendata.core.database.audit.IngestionAuditRepository`
- `com.towermarsh.opendata.core.database.audit.SqlServerIngestionAuditRepository`

### `status()` (4)

- `com.towermarsh.opendata.core.database.audit.IngestionRunCompletion`
- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.gui.PluginTableDataService.LatestRun`

### `successful()` (3)

- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.download.DownloadResult`
- `com.towermarsh.opendata.model.ImportResult`

### `sunrise()` (2)

- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse.Daily`

### `sunset()` (2)

- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse.Daily`

### `tableExists(String)` (2)

- `com.towermarsh.opendata.core.database.DatabaseRepository`
- `com.towermarsh.opendata.core.database.SqlServerRepository`

### `tariffName()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `tariffPeriodEnd()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `tariffPeriodStart()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `text(String, String)` (2)

- `com.towermarsh.opendata.config.ApplicationPropertyValues`
- `com.towermarsh.opendata.validation.PluginPropertyValues`

### `textPattern()` (2)

- `com.towermarsh.opendata.config.model.LinkDiscoveryDefinition`
- `com.towermarsh.opendata.discovery.LinkDiscoveryRequest`

### `timezone()` (2)

- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse`

### `toString()` (82)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.cli.CommandLineArguments`
- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertResult`
- `com.towermarsh.opendata.config.ApplicationBootstrapProperties`
- `com.towermarsh.opendata.config.ApplicationRuntimeConfiguration`
- `com.towermarsh.opendata.config.ConfigurationBackupFile.DecodedBackup`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.PluginState`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.StoredProperty`
- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot`
- `com.towermarsh.opendata.config.DatabasePoolConfiguration`
- `com.towermarsh.opendata.config.ExecutionConfiguration`
- `com.towermarsh.opendata.config.LoggingConfiguration`
- `com.towermarsh.opendata.config.model.CredentialReference`
- `com.towermarsh.opendata.config.model.LinkDiscoveryDefinition`
- `com.towermarsh.opendata.config.model.PluginDefinition`
- `com.towermarsh.opendata.config.model.PluginEndpointDefinition`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.config.PluginRegistration`
- `com.towermarsh.opendata.core.database.audit.IngestionRunCompletion`
- `com.towermarsh.opendata.core.database.audit.SourceFileMetadata`
- `com.towermarsh.opendata.core.database.DatabaseHealthCheck.Result`
- `com.towermarsh.opendata.core.plugin.PluginExecutionSummary`
- `com.towermarsh.opendata.core.plugin.PluginRunResult`
- `com.towermarsh.opendata.core.plugin.ResolvedPlugin`
- `com.towermarsh.opendata.database.DatabasePoolSnapshot`
- `com.towermarsh.opendata.discovery.DiscoveredLink`
- `com.towermarsh.opendata.discovery.HighestScoringLinkSelector.ScoredLink`
- `com.towermarsh.opendata.discovery.LinkDiscoveryRequest`
- `com.towermarsh.opendata.download.DownloadResult`
- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.download.strategy.ResolvedDownload`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`
- `com.towermarsh.opendata.foundation.HttpRetryPolicy`
- `com.towermarsh.opendata.gui.ConfigurationDisplayEntry`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Section`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot`
- `com.towermarsh.opendata.gui.LogSnapshot`
- `com.towermarsh.opendata.gui.PluginAdministrationGateway.AdministrationContext`
- `com.towermarsh.opendata.gui.PluginRegistrationCandidate`
- `com.towermarsh.opendata.gui.PluginTableDataService.LatestRun`
- `com.towermarsh.opendata.gui.PluginTableEntry`
- `com.towermarsh.opendata.model.DataFile`
- `com.towermarsh.opendata.model.DatasetDefinition`
- `com.towermarsh.opendata.model.DataSourceDefinition`
- `com.towermarsh.opendata.model.ImportResult`
- `com.towermarsh.opendata.parser.CsvParserOptions`
- `com.towermarsh.opendata.parser.ExcelParserOptions`
- `com.towermarsh.opendata.plugin.electric.NesoExtraction`
- `com.towermarsh.opendata.plugin.electric.NesoResource`
- `com.towermarsh.opendata.plugin.electric.NesoSettings`
- `com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord`
- `com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord`
- `com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.MeterReading`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.PdfEntry`
- `com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult`
- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`
- `com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult`
- `com.towermarsh.opendata.plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor.ColumnMeaning`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData`
- `com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration.DateRange`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoConfiguration`
- `com.towermarsh.opendata.plugin.openmeteo.transform.model.DailyWeatherRecord`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse.Daily`
- `com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse`
- `com.towermarsh.opendata.plugin.PluginDescriptor`
- `com.towermarsh.opendata.plugin.PluginExecutionContext`
- `com.towermarsh.opendata.plugin.PluginLogContext.Entry`
- `com.towermarsh.opendata.plugin.PluginMetrics`
- `com.towermarsh.opendata.setup.InitialisationRequest`

### `totalCostGbp()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `totalRecords()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult`

### `transform(List)` (3)

- `com.towermarsh.opendata.plugin.octopus.transform.OctopusTransform`
- `com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentTransform`
- `com.towermarsh.opendata.etl.TransformService`

### `transform(NesoExtraction, NesoSettings)` (2)

- `com.towermarsh.opendata.plugin.electricdemand.transform.ElectricDemandTransform`
- `com.towermarsh.opendata.plugin.electricsupply.transform.ElectricSupplyTransform`

### `type()` (4)

- `com.towermarsh.opendata.config.model.PluginEndpointDefinition`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.gui.ConfigurationManagementSnapshot.Row`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.MeterReading`

### `type(String, String)` (2)

- `com.towermarsh.opendata.config.ConfigurationEditPolicy`
- `com.towermarsh.opendata.config.ConfigurationEditSession`

### `unitRatePKwh()` (2)

- `com.towermarsh.opendata.plugin.octopus.common.transform.model.ElectricityRecord`
- `com.towermarsh.opendata.plugin.octopus.common.transform.model.GasRecord`

### `update(Connection, T, C)` (2)

- `com.towermarsh.opendata.common.database.jdbc.AbstractJdbcUpsertAdapter`
- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertAdapter`

### `updated()` (6)

- `com.towermarsh.opendata.common.database.jdbc.JdbcUpsertResult`
- `com.towermarsh.opendata.plugin.octopus.load.OctopusPersistenceResult`
- `com.towermarsh.opendata.plugin.octopusadjustment.load.OctopusAdjustmentPersistenceResult`
- `com.towermarsh.opendata.plugin.ofgem.load.OfgemPersistenceResult`
- `com.towermarsh.opendata.plugin.openmeteo.load.OpenMeteoPersistenceResult`
- `com.towermarsh.opendata.plugin.PluginMetrics`

### `url()` (2)

- `com.towermarsh.opendata.model.DataSourceDefinition`
- `com.towermarsh.opendata.plugin.electric.NesoResource`

### `userAgent()` (2)

- `com.towermarsh.opendata.download.HttpDownloadOptions`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`

### `validateConfiguration(PluginDefinition)` (6)

- `com.towermarsh.opendata.plugin.electricdemand.ElectricDemandPlugin`
- `com.towermarsh.opendata.plugin.electricsupply.ElectricSupplyPlugin`
- `com.towermarsh.opendata.plugin.octopus.OctopusPlugin`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentPlugin`
- `com.towermarsh.opendata.plugin.ofgem.OfgemPlugin`
- `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoPlugin`

### `value()` (4)

- `com.towermarsh.opendata.config.ConfigurationDatabaseSnapshot.StoredProperty`
- `com.towermarsh.opendata.config.model.PluginPropertyDefinition`
- `com.towermarsh.opendata.gui.ConfigurationDisplayEntry`
- `com.towermarsh.opendata.plugin.octopus.common.transform.OctopusStatementParser.MeterReading`

### `valueOf(String)` (24)

- `com.towermarsh.opendata.app.ExecutionStatus`
- `com.towermarsh.opendata.app.OpenDataApplication.AdministrationAction`
- `com.towermarsh.opendata.cli.PluginCommand`
- `com.towermarsh.opendata.config.model.AuthenticationType`
- `com.towermarsh.opendata.config.model.CredentialLocation`
- `com.towermarsh.opendata.config.model.DatasetFormat`
- `com.towermarsh.opendata.config.model.DownloadStrategyType`
- `com.towermarsh.opendata.config.model.EndpointType`
- `com.towermarsh.opendata.config.model.HttpMethod`
- `com.towermarsh.opendata.config.model.HttpTimeoutProperty`
- `com.towermarsh.opendata.config.model.PluginDirectoryProperty`
- `com.towermarsh.opendata.config.model.PluginPropertyType`
- `com.towermarsh.opendata.core.database.audit.IngestionStatus`
- `com.towermarsh.opendata.core.plugin.PluginRunStatus`
- `com.towermarsh.opendata.database.SqlBatchParser.Mode`
- `com.towermarsh.opendata.domain.energy.PaymentMethod`
- `com.towermarsh.opendata.domain.energy.TariffType`
- `com.towermarsh.opendata.domain.weather.WmoWeatherCode`
- `com.towermarsh.opendata.foundation.HttpRequests.Failure`
- `com.towermarsh.opendata.parser.DataFormat`
- `com.towermarsh.opendata.plugin.octopus.common.load.OctopusBillingTarget`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemConsumptionBasis`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPaymentMethod`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemRegion`

### `values()` (26)

- `com.towermarsh.opendata.app.ExecutionStatus`
- `com.towermarsh.opendata.app.OpenDataApplication.AdministrationAction`
- `com.towermarsh.opendata.cli.PluginCommand`
- `com.towermarsh.opendata.config.model.AuthenticationType`
- `com.towermarsh.opendata.config.model.CredentialLocation`
- `com.towermarsh.opendata.config.model.DatasetFormat`
- `com.towermarsh.opendata.config.model.DownloadStrategyType`
- `com.towermarsh.opendata.config.model.EndpointType`
- `com.towermarsh.opendata.config.model.HttpMethod`
- `com.towermarsh.opendata.config.model.HttpTimeoutProperty`
- `com.towermarsh.opendata.config.model.PluginDirectoryProperty`
- `com.towermarsh.opendata.config.model.PluginPropertyType`
- `com.towermarsh.opendata.core.database.audit.IngestionStatus`
- `com.towermarsh.opendata.core.plugin.PluginRunStatus`
- `com.towermarsh.opendata.database.SqlBatchParser.Mode`
- `com.towermarsh.opendata.domain.energy.PaymentMethod`
- `com.towermarsh.opendata.domain.energy.TariffType`
- `com.towermarsh.opendata.domain.weather.WmoWeatherCode`
- `com.towermarsh.opendata.foundation.HttpRequests.Failure`
- `com.towermarsh.opendata.parser.DataFormat`
- `com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord`
- `com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord`
- `com.towermarsh.opendata.plugin.octopus.common.load.OctopusBillingTarget`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemConsumptionBasis`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemPaymentMethod`
- `com.towermarsh.opendata.plugin.ofgem.transform.OfgemRegion`

### `version()` (3)

- `com.towermarsh.opendata.app.ApplicationInfo`
- `com.towermarsh.opendata.config.ConfigurationBackupFile.DecodedBackup`
- `com.towermarsh.opendata.foundation.ApplicationIdentity`

### `workingDirectory()` (4)

- `com.towermarsh.opendata.plugin.electric.NesoExtraction`
- `com.towermarsh.opendata.plugin.octopus.OctopusConfiguration`
- `com.towermarsh.opendata.plugin.octopusadjustment.OctopusAdjustmentConfiguration`
- `com.towermarsh.opendata.plugin.ofgem.OfgemConfiguration`


## Post-baseline note
Phase 6.1 consolidates ValidationRules and PropertyParsers into API DataValues and replaces Common ValueParser with DataValues.Parser<T>. The preceding inventory intentionally represents the baseline commit, not the current branch. Regenerate from fresh Javadoc after strict verification.


## Batch 6.2 update (4.5.0)
Common JDBC `PersistenceResult` replaces four provider persistence records and provides `toMetrics(read)`. The two-count `JdbcUpsertResult` and API `PluginMetrics` retain distinct contracts. Processed-file adapters and source metadata records remain distinct. No new module dependencies. Generated Javadoc and full verification pending.
