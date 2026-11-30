# OpenData 4.3.0 — Core, API and Common refactoring review

## Scope and boundaries

This review is based on the source in the `TerryCurranZellis/OpenData` GitHub repository and has been implemented on branch `refactor/4.3.0-core-api-common` (draft PR #4). The changes focus on `opendata-core`, `opendata-api` and `opendata-common`. Plugin Java sources have deliberately been left unchanged. Plugin Maven parent references and launcher tests were updated only to preserve build compatibility.

The intended dependency graph remains:

- **API**: dependency-light public contracts, types and shared validation.
- **Common**: reusable provider-facing infrastructure, depending on API.
- **Core**: CLI, GUI, application configuration, ETL orchestration, reflection and database integration, depending on API. No Core-to-Common dependency is introduced.
- **Plugins/launcher**: depend on the appropriate shared modules and compile in the existing Maven reactor order.

`pom.xml` declares API, Common, Core, Plugins and Launcher in order. Maven determines the actual compilation order from dependencies rather than the textual module ordering alone.

## Completed changes

| Review area | v4.3.0 implementation | Compatibility |
| --- | --- | --- |
| Generic extract | `ExtractService<T>` works with any `DataParser<T>` | Existing Map-based callers can infer or specify the Map type |
| Generic persistence | `DatabaseRepository<T>` and `LoadService<T>` accept record subtypes | `SqlServerRepository` remains Map-based |
| Common SQL safety | `foundation.SqlNames` lives in dependency-free API | `common.validation.SqlIdentifiers` delegates to it with unchanged methods |
| SQL Server import | Quoted/validated identifiers, stable field order, uniform-column check, and correct JDBC batch status handling | Invalid table and column identifiers now fail fast; tests added |
| Application configuration | Generic `ApplicationPropertyValues.parse<T>` eliminates repeated parsing and maps errors consistently | Existing `integer`, `bool`, `duration` methods are retained |
| Reflection | `Class.asSubclass` and bounded `Class<? extends ...>` replace raw reflective return/casts | Plugin constructors and registration conventions are unchanged |
| Value models | `DataFile`, `DataSourceDefinition`, `DatasetDefinition`, `ImportResult`, and `DownloadResult` are records | Existing JavaBeans-style getter methods remain available |
| Exceptions | Removed Core `OpenDataConfigurationException`, Core `PluginDefinitionException` and unused API `ValidationException`; configuration failures use API `ConfigurationException` | Core tests and the one affected Launcher test updated; other checked errors retain their distinct semantics |
| Version | Maven reactor POMs and application metadata updated from 4.2.0 to 4.3.0 | Plugin Java source files untouched |

## Technical decisions

The existing generic JDBC transaction, batch and upsert utilities already use typed callbacks and upper-bounded input contracts. They were not converted into new class hierarchies simply to increase use of generics.

The checked exceptions `DiscoveryException`, `DownloadException`, `ImportException`, `PluginException` and `OpenDataException` distinguish failures with existing checked method contracts. They were deliberately preserved. `DatabaseAccessException` is also retained because it is a concrete contract for persistence errors and is asserted in tests.

Records are appropriate for immutable value carriers. Existing getter names are retained to reduce disruption to JavaBeans-based consumers. The representation change still merits checking any external binary/reflective consumers before release.

The Java language source target remains `--release 24` and full builds require JDK 26, as configured in the parent POM. No preview language features are required; JavaFX remains as configured in Core.

## Acceptance and risk

The GitHub Actions build-and-quality workflow runs Maven `clean verify`, test suites, Checkstyle, SpotBugs, dependency analysis and Javadocs. The current run should be consulted on [draft PR #4](https://github.com/TerryCurranZellis/OpenData/pull/4) for the authoritative completion status; this document does not claim that an in-progress run has passed.

The SQL identifier policy deliberately accepts only simple one- or two-part unquoted identifiers. Schemas, table names, or columns needing spaces or custom SQL quoting must be assessed before upgrading. The SQL Server repository and JavaFX GUI should additionally be exercised against representative real configuration and data sources before promoting 4.3.0 to production.

The initial code review identified further possible improvements, but these were not applied without a clear maintenance or test benefit: a wholesale migration of plugin implementation classes, a change in checked exception semantics, or changing the public service/plugin registration lifecycle.

## Developer verification

From the repository root with JDK 26 and Maven 3.9+:

```powershell
mvn --batch-mode --no-transfer-progress -Dquality.failOnViolation=true clean verify
mvn --batch-mode --no-transfer-progress -DskipTests install javadoc:javadoc
mvn --batch-mode --no-transfer-progress -DskipTests javadoc:aggregate
```

Keep draft PR #4 unmerged until the tests, plugin compatibility and GUI smoke tests have been reviewed.
