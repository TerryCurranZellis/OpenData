# ADR-0071 — Phase 7.0: Consolidated source and Javadoc inventory

Status: inventory generated; architectural migration proposals for review. No Java changes in this batch.

Evidence baseline: `bb88bdc314d34ceeb834b36448e75f74cd2d6892` (owner-supplied consolidated Javadoc). The owner reported a successful local build of the consolidated baseline. This report does not represent a new independent Maven run.

## Inventory coverage

| Module | Production Java files | Test Java files |
|---|---:|---:|
| opendata-api | 55 | 18 |
| opendata-common | 27 | 15 |
| opendata-core | 158 | 57 |
| opendata-launcher | 2 | 11 |
| opendata-plugins | 116 | 23 |
| Total | 358 | 124 |

Counts include package-info and module-info. The complete file inventory is [phase-7-source-inventory.csv](phase-7-source-inventory.csv). The complete generated member index is [phase-7-javadoc-member-inventory.csv](phase-7-javadoc-member-inventory.csv).

Javadoc type index entries: 326 (includes navigation entries). Member entries: 3007; callable labels: 1928; indexed constructors: 344; other callable labels: 1584; mapped to a source compilation unit: 3007; unmatched: 0. Nested types are mapped to their enclosing source file by qualified-name prefix. The index can contain fields, record components, constructors, enum-generated methods and inherited or generated members; it is not a count of hand-written method bodies.

All indexed member owners map to current production source files.

## Mechanical candidate groups

165 exact displayed method labels occur in more than one indexed owner. The following is an index-based screening result, **not** a declaration of equivalent implementations. Displayed labels do not capture return type, qualified parameter type, behaviour, visibility or exception semantics. Generated record/enum methods and interface implementations naturally repeat.

| Method label | Distinct owners |
|---|---:|
| `equals(Object)` | 78 |
| `hashCode()` | 78 |
| `toString()` | 78 |
| `values()` | 27 |
| `valueOf(String)` | 25 |
| `execute(PluginExecutionContext)` | 13 |
| `requireText(String, String)` | 9 |
| `description()` | 8 |
| `close()` | 7 |
| `name()` | 7 |
| `code()` | 6 |
| `configuration()` | 6 |
| `displayName()` | 6 |
| `load()` | 6 |
| `pluginId()` | 6 |
| `validateConfiguration(PluginDefinition)` | 6 |
| `current()` | 5 |
| `database()` | 5 |
| `getConnection()` | 5 |
| `connectTimeout()` | 4 |
| `datasetId()` | 4 |
| `defaults()` | 4 |
| `descriptor()` | 4 |
| `enabled()` | 4 |
| `file()` | 4 |
| `fileName()` | 4 |
| `from(PluginDefinition)` | 4 |
| `loadApplicationProperties()` | 4 |
| `loadPluginProperties(String)` | 4 |
| `parse(Path)` | 4 |
| `requestTimeout()` | 4 |
| `status()` | 4 |
| `type()` | 4 |
| `value()` | 4 |
| `workingDirectory()` | 4 |

### High-interest same-name groups

- `parse`: 17 indexed callable entries across 16 owners. `plugin.electricdemand.transform.ElectricDemandTransform`, `plugin.electricsupply.transform.ElectricSupplyTransform`, `config.PropertiesPluginDefinitionLoader`, `parser.CsvDataParser`, `parser.DataParser`, `parser.ExcelDataParser`, `parser.JsonDataParser`, `config.model.DatasetFormat`, and others.
- `read`: 8 indexed callable entries across 8 owners. `plugin.PluginMetrics`, `config.JdbcConfigurationSnapshotStore`, `common.database.jdbc.JdbcCompletedFileKeys`, `plugin.electric.NesoResourceReader`, `config.ConfigurationBackupFile`, `common.csv.CsvRecordReader`, `config.ConfigurationPropertyReader`, `database.JdbcQueries.ResultReader`.
- `download`: 9 indexed callable entries across 8 owners. `plugin.ofgem.extract.OfgemWorkbookDownloader`, `plugin.openmeteo.extract.OpenMeteoDownloader`, `plugin.electric.NesoCkanClient`, `plugin.electric.NesoResourceDownloader`, `download.DataDownloader`, `download.HttpDataDownloader`, `download.strategy.DirectHttpDownloadStrategy`, `download.strategy.HtmlLinkDiscoveryStrategy`.
- `execute`: 27 indexed callable entries across 24 owners. `config.ConfigurationRegistrationService`, `common.database.jdbc.JdbcTransaction`, `common.database.jdbc.JdbcUpsertExecutor`, `common.database.jdbc.JdbcTransactions`, `plugin.openmeteo.load.OpenMeteoRepository`, `common.database.jdbc.JdbcBatchExecutor`, `common.database.SqlScriptExecutor`, `gui.PluginExecutionGateway`, and others.
- `executeBatch`: 0 indexed callable entries across 0 owners. .
- `validate`: 5 indexed callable entries across 5 owners. `config.ConfigurationEditService`, `plugin.ofgem.transform.OfgemWorkbookDataValidator`, `plugin.openmeteo.transform.OpenMeteoResponseValidator`, `config.PluginDefinitionValidator`, `config.ConfigurationMigrationRegistry`.
- `requireText`: 10 indexed callable entries across 9 owners. `config.ConfigurationValidation`, `core.database.audit.SourceFileMetadata`, `foundation.DataValues`, `plugin.octopus.common.extract.ExtractedOctopusStatement`, `plugin.octopusadjustment.extract.ExtractedOctopusAdjustment`, `plugin.ofgem.transform.OfgemPriceCapLevel`, `plugin.ofgem.transform.OfgemPriceCapPeriod`, `plugin.PluginDescriptor`, and others.
- `getConnection`: 5 indexed callable entries across 5 owners. `core.database.DatabaseConnectionManager`, `core.database.SQLServerResource`, `database.DatabaseResourceManager`, `database.UnavailableDatabaseResourceManager`, `setup.SqlServerInitialiser.AdministratorDatabase`.
- `close`: 13 indexed callable entries across 7 owners. `core.database.DatabaseConnectionManager`, `core.database.SQLServerResource`, `database.DatabaseResourceManager`, `database.UnavailableDatabaseResourceManager`, `gui.JavaFxLogHandler`, `plugin.PluginLogContext.Scope`, `setup.SqlServerInitialiser.AdministratorDatabase`.
- `commit`: 0 indexed callable entries across 0 owners. .
- `rollback`: 0 indexed callable entries across 0 owners. .
- `extract`: 10 indexed callable entries across 9 owners. `plugin.openmeteo.extract.OpenMeteoExtract`, `plugin.electricdemand.extract.ElectricDemandExtract`, `plugin.electricsupply.extract.ElectricSupplyExtract`, `plugin.octopusadjustment.extract.OctopusAdjustmentExtract`, `plugin.octopus.extract.OctopusExtract`, `plugin.octopus.common.extract.PdfTextExtractor`, `plugin.ofgem.extract.OfgemPriceCapWorkbookExtractor`, `plugin.openmeteo.transform.OpenMeteoResponseExtractor`, and others.
- `transform`: 7 indexed callable entries across 7 owners. `plugin.octopus.transform.OctopusTransform`, `plugin.octopusadjustment.transform.OctopusAdjustmentTransform`, `etl.TransformService`, `plugin.electricdemand.transform.ElectricDemandTransform`, `plugin.electricsupply.transform.ElectricSupplyTransform`, `plugin.openmeteo.transform.OpenMeteoTransformer`, `plugin.openmeteo.transform.OpenMeteoTransform`.
- `load`: 19 indexed callable entries across 18 owners. `foundation.ApplicationIdentity`, `gui.ConfigurationManagementGateway`, `gui.LogViewerService`, `gui.OpenDataHelpContent`, `gui.PluginTableDataLoader`, `gui.PluginTableDataService`, `config.ApplicationRuntimeConfiguration`, `plugin.electricdemand.load.ElectricDemandLoad`, and others.

## Current dependency structure

- API: JDK-only production contracts/helpers; JUnit test dependencies.
- Core: API, CSV, POI, Jackson, Jsoup, JavaFX, SQL Server JDBC, DBCP and other framework libraries. No Common dependency.
- Common: API, Commons CSV, Jsoup and SpotBugs annotations; tests with JUnit/Mockito.
- Plugins: API and Common; also CSV, Jackson, POI and PDFBox.
- Launcher: Core and runtime Common/Plugins.
- Root POM explicitly lists all five reactor modules. Core and API have module descriptors; the other modules are currently classpath-oriented. Review launcher/module-path packaging before removing Common.

Existing boundary tests enforce the lack of a Core-to-Common or Plugins-to-Core dependency. Preserve the separation of API and implementations via injected services.

## Evidence limits

All production/test Java paths and all generated Javadoc member index entries were inventoried. Selected implementation bodies and imports were checked for the high-priority CSV, HTTP, discovery, Excel, JSON, JDBC and PDF paths. The generated index does not expose private implementation logic reliably. This is not an exhaustive body-by-body semantic equivalence proof, nor a complete compiler-resolved call graph. Each migration must inspect all callers, private helpers, tests and resource/packaging references before removing a class. No source changes, Maven tests, or live database tests were executed during Phase 7.0.
