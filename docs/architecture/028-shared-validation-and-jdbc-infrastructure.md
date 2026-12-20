# Shared Validation and JDBC Infrastructure

**Document ID:** ARCH-028
**Version:** 4.5.1  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Minimum Java version:** 24

---

## Purpose

OpenData plugins share configuration and JDBC execution mechanics without
sharing provider-specific business rules or SQL. The Version 2.0.0 refactor
removes repeated text, number, boolean, date, duration, path and SQL-identifier
parsing and centralises transaction, batch and row-level upsert control flow.

The 4.1.0 review also introduces an API-owned generic helper,
`CollectionCopies.immutableOrEmpty(List<? extends T>)`. This replaces
duplicate nullable-list copying logic in both OpenMeteo response models,
accepts subtype lists without casts, and preserves immutability and rejection
of null elements. The API module owns its dedicated JUnit tests so this
provider-neutral operation remains independently testable.

The design deliberately does **not** introduce a universal repository, an ORM,
reflection-generated SQL or provider-neutral business keys. Each plugin retains
its own schema knowledge, SQL statements, natural keys, provenance rules and
persistence strategy.

::: {.landscape}
![Shared validation and database persistence components](../diagrams/generated/database-persistence-components.svg){width=22.5cm}
:::

## Shared validation ownership

API owns dependency-free validation and typed property access for Core and providers.
The `com.towermarsh.opendata.validation` package is exported by API in 4.5.0.
Core remains independent of Common.

| Component | Responsibility |
|---|---|
| `PluginPropertyValues` (API) | Typed access to values in a resolved `PluginDefinition` |
| `com.towermarsh.opendata.foundation.DataValues` (API) | Reusable text, range, duration and date-order rules for Core and plugins |
| `SqlNames` (API) | Validation and SQL Server bracket quoting of configured identifiers |
| `DataValues.Parser<T>` (API) | Extension point for a plugin-specific value type |

API also owns the JDK-only `JdbcQueries` helper, which scopes prepared
statements and result sets without assuming connection or transaction ownership.
Core and provider repositories retain their SQL and exception contracts. In 4.5.1, JdbcQueries also executes single updates and generated-key inserts, and API owns AbstractJdbcUpsertAdapter, JdbcUpsertAdapter and JdbcCompletedFileKeys. Provider locks, row-count policies and connection ownership remain local.

`PluginPropertyValues` reports the plugin and property names when conversion
fails but does not echo the source value. This prevents a sensitive property
value being copied into logs or exception messages.

The declared `PluginPropertyType` remains useful registration metadata. Runtime
configuration records are still responsible for choosing the required Java
method and applying domain constraints after conversion.

## Shared JDBC package

The Common package `com.towermarsh.opendata.common.database.jdbc` retains transaction and upsert mechanics pending later ADR-0071 batches. Core must not depend on Common. API now owns the generic JDBC batch executor and typed binder in `com.towermarsh.opendata.database`.

| Component | Responsibility |
|---|---|
| `JdbcTransactionTemplate` | Borrow connection, disable auto-commit, commit, roll back and restore state |
| `JdbcConnectionCleanup` | Remove connection-scoped state before a pooled session is returned |
| `JdbcTransaction<T>` | Typed transaction callback |
| `JdbcBatchExecutor` (API) | Execute typed prepared-statement batches with subtype record collections and supertype binders |
| `JdbcStatementBinder<T>` (API) | Bind one record to a prepared statement |
| `JdbcUpsertAdapter<T,C>` (API) | Define record-specific existence, insert and update SQL operations |
| `JdbcUpsertExecutor` | Execute typed exists/insert/update loops, accepting subtype records and supertype adapters |
| `JdbcUpsertResult` | Combine inserted and updated counts safely |

Checked failures leaving `JdbcTransactionTemplate` are wrapped in the
Common compatibility `DatabaseAccessException`; the independent API database
exception contract is available to Core. Runtime exceptions retain their original type.
Rollback and cleanup failures are attached as suppressed exceptions rather than
concealing the primary failure. Checked and unchecked cleanup failures do not
prevent the template from attempting to restore the original auto-commit mode;
an original transaction error retains precedence even if cleanup also fails.
The 4.1.0 regression tests cover cleanup callback exceptions, rollback failures,
auto-commit restoration and error suppression.

For 4.1.0, `JdbcBatchExecutor.execute` accepts `Iterable<? extends T>`
paired with `JdbcStatementBinder<? super T>`. `JdbcUpsertExecutor.execute`
accepts `Iterable<? extends T>` paired with `JdbcUpsertAdapter<? super T, C>`.
This uses Java's variance rules to share the same binding or persistence logic
across subtype records without unsafe casts. Dedicated JDBC tests verify both.
`JdbcBatchExecutor` treats `SUCCESS_NO_INFO` as one estimated affected row,
rejects failed or unrecognised negative update-count entries, and throws
`SQLException` if the accumulated `int` affected-row count would overflow.
Tests check overflow both within and across batches; this protects metric
accuracy rather than silently reporting a wrapped negative count. Since 4.5.1, `executeLong` supports long totals and both entry points validate one returned count per submitted command. Core inserts and configuration batches use the same executor. Transaction ownership is unchanged.

## Core configuration persistence

The Core module cannot depend on Common's JDBC transaction helpers under the
4.1.0 module-boundary rules. Its `JdbcConfigurationPropertiesSource` therefore
owns a small local transaction wrapper for application-property upserts and
plugin-property replacements. Deleting a plugin's previous configuration and
inserting the replacement values must commit or roll back together. The
connection's original auto-commit mode is restored before it returns to the
pool. JUnit/Mockito tests cover both successful commits and failed writes;
these do not replace SQL Server integration tests.

## Core SQL Server connection-pool lifecycle

Core owns the Apache DBCP-backed `SQLServerResource` singleton. Pool
initialisation and shutdown are synchronised on the same lock so closing an
old pool cannot race with registering a replacement using the same name.
Shutdown clears the singleton only when it still refers to the resource being
closed. Unit tests cover closure, reinitialisation and stale-reference close
behaviour without requiring a live database connection.

## Persistence strategy selection

A plugin selects shared mechanics according to its data and SQL strategy.

| Strategy | Recommended shared component | Plugin remains responsible for |
|---|---|---|
| Direct prepared-statement batch | `JdbcBatchExecutor` | SQL and parameter binding |
| Record-by-record natural-key upsert | `JdbcUpsertAdapter` and `JdbcUpsertExecutor` | natural key, existence SQL, insert SQL and update SQL |
| Temporary staging plus set-based SQL | `JdbcTransactionTemplate` and `JdbcBatchExecutor` | staging table, locks and set-based update/insert statements |
| Complex transactional replacement | `JdbcTransactionTemplate` with optional batch execution | provenance, replacement scope and generated-key processing |

## Current plugin use

### Ofgem

`OfgemConfiguration` uses shared property and validation components.
`OfgemPersistenceRepository` uses `JdbcTransactionTemplate` and
`JdbcBatchExecutor`, while retaining explicit ingestion-run, source-file,
period-replacement and generated-key SQL.

### OpenMeteo

`OpenMeteoConfiguration` uses shared typed conversion, coordinate/range rules
and SQL identifier validation. `OpenMeteoRepository` uses the transaction and
batch components while retaining its SQL Server application lock, temporary
staging table and set-based update/insert strategy. A transaction cleanup hook
removes the temporary table and resets `XACT_ABORT` before the pooled session is
returned.

The former public `OpenMeteoConfiguration.sqlIdentifier` method remains as a
deprecated delegating compatibility method. New code calls
`SqlIdentifiers.requireSafe` or `SqlIdentifiers.qualify` directly.

### Octopus

`OctopusConfiguration` uses shared path conversion. Electricity and gas SQL are
implemented by separate typed adapters because their columns differ. Both use
one `JdbcUpsertExecutor` control flow, and statement-file completion remains in
the same `JdbcTransactionTemplate` transaction.

## Dependency rules

- plugin code may depend on `validation` and `database.jdbc`;
- shared packages must not import a provider package;
- a plugin must not import another provider plugin;
- configuration parsing belongs in the typed configuration record, not in the
  root plugin facade;
- provider-specific SQL remains in the provider's `load` package;
- no shared helper may infer table names, natural keys or column mappings from
  reflection.

## API lifecycle rules

Public APIs originally introduced in Version 2.0.0 retain their historical
`@since 2.0.0` tags. Types materially changed for 4.1.0 must also include
`@version 4.1.0` and `@author Terry Curran`.

When an obsolete public method remains for source compatibility, it must
carry `@Deprecated(since = "<deprecation release>")` and a Javadoc
`@deprecated` tag naming its replacement.

and a Javadoc `@deprecated` tag that names the replacement. Private helpers with
no external callers should normally be removed rather than retained as dead
deprecated wrappers.

## Testing requirements

New plugins must test:

- missing, blank, default and invalid typed properties;
- domain ranges and date ordering after conversion;
- safe configured SQL identifiers where identifiers are configurable;
- transaction commit, rollback and original auto-commit restoration;
- batch boundaries and `SUCCESS_NO_INFO` counting where batching is used;
- inserted and updated counts for typed upsert adapters;
- connection cleanup when temporary tables or SQL Server `SET` options are used;
- repeat-load behaviour against a real SQL Server instance.

Mock JDBC tests verify orchestration but do not replace SQL Server integration
and permission tests.
