# Adding a Plugin

**Document ID:** GUIDE-PLUGIN-001
**Version:** 4.6.0  
**Status:** Current 4.6.0 architecture
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

![Plugin development lifecycle](../diagrams/generated/plugin-development-lifecycle.svg)

## 1. Define the source and ownership

Before coding, record:

- publisher and dataset name;
- source URI and retrieval method;
- format, update frequency and expected volume;
- licence/terms and required attribution;
- stable business key and idempotency rule;
- target schema/tables;
- retention and archive requirements; and
- whether authentication or personal data is involved.

Update data-source notices and create an ADR for a durable new architectural
choice.

## 2. Copy the maintained template

Create a dedicated Java package inside `opendata-plugins`, then copy `docs/templates/plugin-java/.../example` to:

```text
opendata-plugins/src/main/java/com/towermarsh/opendata/plugin/<id>
```

Rename the package and every `Example` symbol. The stable plugin ID uses
lowercase letters, digits and hyphens at the CLI/resource boundary; Java package
names must remain valid lowercase identifiers.

The root class implements `OpenDataPlugin` and has a public
`PluginDefinition` constructor. `ReflectionPluginFactory` uses that constructor
before falling back to a no-argument constructor.

## 3. Implement the lifecycle stages

| Stage | Required outcome |
|---|---|
| `initialise` | Build typed configuration and orchestrate all stages |
| `extract` | Obtain and decode the provider source |
| `transform` | Produce immutable domain records and reject invalid response or record sets |
| `load` | Own provider SQL, idempotency and accurate load counts |
| `finalise` | Cleanup/archive/report without hiding primary failures |

Dry run may call the load stage to calculate metrics but must return before
provider database access, audit writes or archive movement.

## 4. Use shared typed configuration

Construct `PluginPropertyValues` inside the typed configuration factory. Do not
copy parsing helpers from another plugin.

```java
var properties = new PluginPropertyValues(definition);
var timeout = properties.httpTimeout(HttpTimeoutProperty.REQUEST_TIMEOUT);
```

Use:

- `PluginPropertyValues` for strings, numbers, booleans, durations, dates, paths,
  URIs and caller-defined types;
- `DataValues` for lengths, positive values, ranges and date ordering;
- `SqlNames` only for configurable schema/table identifiers that must be
  composed into SQL.

Conversion error messages must not expose property values. Apply domain
validation after conversion.

Use `DurationConstants` for genuinely shared fixed intervals, `DurationFormatter`
and `NumberFormatter` for human-facing diagnostics, and `CurrencyFormatter` /
`MonetaryPrecision` for explicitly identified monetary values. Preserve exact
`BigDecimal` input, native configuration formats and raw source values.
Use `TextEncoding` and `UnicodeText` for strict text decoding, well-formedness
and destination capacity, not global source normalisation.

## 4a. Use the injected shared services

Use `context.csvParser()`, `context.excelParser()`, `context.jsonParser()`,
`context.pdfTextExtractor()`, `context.httpTransport()` and `context.htmlDiscovery()`
where appropriate. Core implements these API contracts; a provider must not
import Core or instantiate parser-library objects. Keep data interpretation,
layout-specific processing and record validation in the provider. Use API
`DateTimeParsers` and `FileOperations` for shared conversion and file handling.

## 5. Add classpath registration properties

Create:

```text
opendata-plugins/src/main/resources/config/plugins/<id>.properties
```

Append the new plugin ID to the consolidated comma-separated `plugins` entry.
No new Maven module or Core dependency is needed.

```text
opendata-plugins/src/main/resources/config/plugins/index.properties
```

The descriptor includes `plugin.*`, `dataset.id`, one or more
`endpoint.<name>.*` groups and typed `property.<name>.*` groups. Classpath
properties are the registration source; `--register` writes them to SQL Server,
and ordinary runs resolve plugin configuration from the database.

For JavaFX development, the **Register** command scans this source-tree plugin
folder directly for new `.properties` definitions. A packaged/deployed GUI also
checks `<working directory>/config/plugins` first. The classpath
`index.properties` file is still required for CLI packaged registration, but
the GUI scanner ignores it because it is not a complete plugin definition.

Do not add provider selection code to the application main class.

## 5a. Add the plugin's own `RegisterPlugin`

Create `plugin.<id>.RegisterPlugin` in the same package as the plugin
implementation class, implementing `com.towermarsh.opendata.database.SqlResourcePluginRegistrar`
with a public no-argument constructor and `pluginId()` and `scriptResource()` methods.
The default registration method runs the idempotent SQL script at
`opendata-plugins/src/main/resources/sql/plugins/<id>.sql`.
Do not write
`USE [OpenData]`, `SET` options or `schema_version` inserts in the script.
Separate batches with `GO` lines and guard every object with
`IF ... IS NULL`. The registration service installs schemas for new registrations through CLI,
GUI **Register**, **Register from File** or first-run setup. Existing matching
registrations are preserved; do not rely on re-registration as a schema
migration mechanism. Grant the
`opendata_app` role on the plugin schema in the script when that role exists.

Implement initialisation, typed configuration, orchestration and finalisation in the `plugin.<id>` root alongside the entry point and registrar. Use `extract`, `transform` and `load` for their respective stages; keep models and validators directly in `transform`. The five-stage runtime lifecycle is unchanged.

## 6. Select the persistence strategy

Provider SQL remains in `plugin.<id>.load`; shared JDBC classes provide the
mechanics.

| Data pattern | Use |
|---|---|
| Simple insert batches | `JdbcTransactionTemplate` plus `JdbcBatchExecutor` |
| Natural-key row upserts | typed `JdbcUpsertAdapter` plus `JdbcUpsertExecutor` |
| Larger staged loads | transaction template, batch staging and provider set-based SQL |
| Period/snapshot replacement | transaction template with explicit provider replacement SQL |

Example transaction:

```java
return new JdbcTransactionTemplate(database).execute(
        "Unable to persist example data",
        connection -> persist(connection, records));
```

The plugin retains schema names, SQL, bindings, natural keys, lock strategy,
provenance and result semantics. Do not create a universal repository or use
reflection to generate SQL.

When temporary tables or `SET` options can survive a pooled logical connection,
provide `JdbcConnectionCleanup` to restore the session after success or failure.

## 7. Add SQL

Use ordered, idempotent SQL scripts for schema, tables, constraints, indexes,
permissions and verification. The application principal receives only required
rights. Prepared statements remain mandatory for values. Validate configured SQL
identifiers before composing schema or table names.

## 8. Apply API lifecycle metadata

New types use `@since 4.6.0`; existing types retain their original introduction
version. Changed types use `@version 4.6.0`. Document all explicit declarations,
including fields, private methods and constructors; document record components
and generic parameters. Declare and document default constructors where
appropriate, preserving accessibility. Follow the
[documentation standard](../standards/documentation-standard.md).
When an obsolete public procedure must remain temporarily, add both Java
`@Deprecated` and Javadoc `@deprecated`, with its actual deprecation version
and named replacement. Do not restore already removed compatibility methods.

## 9. Test

At minimum cover:

- required/default/invalid typed configuration;
- domain ranges and date ordering;
- endpoint construction and extraction failures;
- representative and malformed source fixtures;
- transformation and cross-record validation;
- dry-run absence of database and archive side effects;
- transaction commit, rollback and auto-commit restoration;
- configured batch boundaries or upsert insert/update branches;
- pooled-session cleanup where connection-local state is used;
- repeat load, accurate metrics and SQL Server permissions;
- registry loading and reflection construction; and
- deprecation annotations for any retained compatibility API.

Mock JDBC tests are not SQL Server integration tests.

## 10. Document and register

Add:

- plugin overview;
- operator/user chapter;
- configuration and schema reference;
- source-to-column mapping or data dictionary;
- failure/recovery notes;
- architecture/sequence and data-model diagrams;
- source notice and third-party notice changes; and
- ADR status updates.

Update the relevant generated-document manifests so new material is included in
the delivered manuals. Run documentation validation, diagram rendering,
`mvn clean verify`, the source audit, strict aggregate Javadoc, quality review and the release acceptance matrix.

See [Shared Validation and JDBC Reference](../reference/shared-validation-and-jdbc-reference.md).
