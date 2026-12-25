# Shared Validation and JDBC Reference

**Document ID:** REF-SHARED-VALIDATION-JDBC-001
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Minimum Java version:** 24

---

## `PluginPropertyValues`

Construct one reader from the resolved definition:

```java
var properties = new PluginPropertyValues(definition);
```

| Method | Result |
|---|---|
| `requiredText(name)` | required trimmed text |
| `text(name, defaultValue)` | trimmed text or default |
| `integer(name, defaultValue)` | `int` |
| `longValue(name, defaultValue)` | `long` |
| `doubleValue(name, defaultValue)` | optional/defaulted `double` |
| `requiredDouble(name)` | required `double` |
| `decimal(name, defaultValue)` | `BigDecimal` |
| `booleanValue(name, defaultValue)` | accepts true/false, yes/no, 1/0 and on/off |
| `duration(name, defaultValue)` | ISO-8601 `Duration` |
| `requiredDate(name)` | ISO `LocalDate` |
| `optionalDate(name)` | optional ISO `LocalDate` |
| `requiredPath(name)` | `Path` |
| `uri(name, defaultValue)` | `URI` |
| `parseRequired(...)` | required caller-defined type |
| `parse(...)` | defaulted caller-defined type |

Conversion exceptions identify the plugin and property without including the
configured value.

Example:

```java
var properties = new PluginPropertyValues(definition);
var batchSize = DataValues.requireRange(
        properties.integer("database.batch-size", 500),
        1,
        10_000,
        "database.batch-size");
```

Both `com.towermarsh.opendata.validation.PluginPropertyValues` and `com.towermarsh.opendata.foundation.DataValues` are owned by API and available to Core and plugins without a dependency on Common.

## ADR-0075 foundation helpers

All these types belong to the exported JDK-only API `foundation` package.

| Component | Public operations and use |
|---|---|
| `DurationConstants`, `DurationFormat`, `DurationFormatter` | Fixed intervals and predefined elapsed-duration formats; `formatElapsed` preserves the historical contract |
| `NumberFormatter` | `formatInteger(long)`, `formatDecimal(BigDecimal)` and explicit scale/rounding overload |
| `CurrencyFormatter` | `formatAmount` / `formatAmountWithCode` with explicit `Currency` and `RoundingMode` |
| `CurrencyConstants`, `CurrencyResolution` | Resolve explicit currency identity and record default provenance |
| `MonetaryPrecision` | `roundAmount`, `minorToMajor` and `majorToMinor`; no currency conversion |
| `TextEncoding`, `ByteOrderMark` | Strict readers, writers, charset resolution and BOM handling |
| `UnicodeText` | `requireWellFormed`, `requireUtf16Capacity`, `requireEncodedCapacity`, `nfcForComparison`, `diagnosticPrefix` |

Human-facing formatting is not a storage representation. Parse source decimal
text directly, validate SQL precision and scale, bind exact `BigDecimal` and
preserve SQL NULL. For text, distinguish UTF-16 units from encoded bytes;
use national JDBC bindings for national columns and check legacy capacities
before binding. Keep the existing database collation and never silently
normalise keys, payloads or credentials. See [ARCH-028](../architecture/028-shared-validation-and-jdbc-infrastructure.md)
and [ADR-0075](../decisions/ADR-0075-shared-constants-formatting-and-foundation-utility-enhancements.md).

## `JdbcQueries`

`JdbcQueries.query(connection, sql, binder, reader)` binds parameters and executes a prepared query. Its result reader consumes the result set before the helper closes both statement and result set. The caller owns the connection, transaction, SQL and exception translation. An overload supports queries without parameters.

In 4.5.1, `JdbcQueries.update(connection, sql, binder)` returns the JDBC affected-row count; the caller decides which counts are acceptable. `insertReturningKey(connection, sql, binder, description)` reads the first generated long key and rejects missing or SQL-null keys. An overload accepts a caller-supplied update-count validator before key retrieval. Both close statements and key result sets without closing the connection. `AbstractJdbcUpsertAdapter`, `JdbcUpsertAdapter` and `JdbcCompletedFileKeys` now reside in the API database package. Reused prepared statements in multi-record loops retain their existing lifetime.

## `DataValues`

| Method | Rule |
|---|---|
| `requireNonBlank(value, message)` | reject null/Unicode-blank; preserve all characters |
| `nonBlankText(value)` | optional original non-blank text |
| `requireText(value, name)` | non-null, non-blank, trimmed text |
| `requireText(value, name, maximumLength)` | text with maximum length |
| `requirePositive(duration, name)` | duration greater than zero |
| `requireNonNegative(value, name)` | integer zero or greater |
| `requireRange(int, min, max, name)` | inclusive integer range |
| `requireRange(double, min, max, name)` | finite inclusive decimal range |
| `requireDateOrder(start, end, name)` | start must not follow end |

Keep the missing-value contracts distinct. Application optional properties test
Unicode blankness before legacy trim; plugin optional properties use
`trimmedNonEmpty` (trim then test emptiness). Setup labels use strip, while
passwords must retain significant whitespace. Configuration backup booleans
remain canonical; do not replace strict authenticated values with permissive
boolean aliases. Endpoint uniqueness uses `requireUnique` with Locale.ROOT.
Use these methods after conversion to express domain constraints. Do not add a
plugin-local copy of a rule already represented here.

## `SqlNames`

Configured schema and table names cannot be passed as prepared-statement
parameters. Validate them before SQL composition:

```java
var table = SqlNames.qualify(schema, tableName);
```

| Method | Result |
|---|---|
| `requireSafe(value, name)` | validates one unquoted identifier |
| `quote(value, name)` | validates and returns `[identifier]` |
| `qualify(schema, table)` | returns `[schema].[table]` |

Only identifiers matching `[A-Za-z_][A-Za-z0-9_]*` and the SQL Server maximum
identifier length accepted by the implementation are permitted. These methods
are not substitutes for prepared-statement parameters for data values.

## `JdbcTransactionTemplate`

Construct the template from the supplied database resource manager:

```java
var transactions = new JdbcTransactionTemplate(database);
```

Basic transaction:

```java
return transactions.execute(
        "Unable to persist example data",
        connection -> persist(connection, records));
```

Transaction with connection-scoped cleanup:

```java
return transactions.execute(
        "Unable to persist staged data",
        connection -> persistStaged(connection, records),
        connection -> {
            execute(connection, "DROP TABLE IF EXISTS #ExampleStage");
            execute(connection, "SET XACT_ABORT OFF");
            if (!connection.getAutoCommit()) {
                connection.commit(); // finish the cleanup transaction only
            }
        });
```

The template:

1. borrows one connection;
2. records and disables auto-commit;
3. runs the callback;
4. commits on success;
5. rolls back on failure;
6. runs optional cleanup only after a successful commit or rollback;
7. restores the original auto-commit value only after successful cleanup;
8. closes the borrowed handle through try-with-resources.

If rollback fails, or cleanup or auto-commit restoration fails, the shared lifecycle
requests JDBC connection termination with `abort` and retains secondary errors as
suppressed exceptions. It never resets auto-commit after a failed rollback or cleanup.
A post-commit cleanup failure does not undo the committed data. Actual connection
termination and pool eviction depend on the JDBC driver and pool implementation.
Cleanup callbacks must complete any SQL transaction they start. Transaction isolation
is not modified; nested transactions and savepoint-based nesting are not supported.

Do not commit or roll back inside the normal transaction callback. The callback
may execute savepoints only when the plugin has a documented need.

## `JdbcBatchExecutor`

```java
var loaded = JdbcBatchExecutor.execute(
        connection,
        INSERT_SQL,
        records,
        configuration.databaseBatchSize(),
        (statement, record) -> bindRecord(statement, record));
```

The API package `com.towermarsh.opendata.database` owns both `JdbcBatchExecutor`
and `JdbcStatementBinder` as of 4.5.1. The generic signature accepts
`Iterable<? extends T>` with `JdbcStatementBinder<? super T>`.
Use `execute` for an int affected-row count and `executeLong` for a long count.
The executor rejects blank SQL, null records and non-positive batch sizes.
It counts non-negative results, estimates `SUCCESS_NO_INFO` as one,
rejects failed or unrecognised negative counts, mismatched result-array lengths,
and overflow of the selected count range. An empty iterable submits no batch.
The helper closes its prepared statement but never commits, rolls back,
changes auto-commit or closes the caller's connection.
A driver BatchUpdateException is propagated with its original update counts.
The caller remains responsible for all-or-nothing transactions.

## `JdbcUpsertAdapter` and `JdbcUpsertExecutor`

Use the generic executor when each record follows the same natural-key flow:

```java
var result = JdbcUpsertExecutor.execute(
        connection,
        records,
        runId,
        adapter);
```

The adapter supplies:

```java
boolean exists(Connection connection, T record, C context);
void insert(Connection connection, T record, C context);
void update(Connection connection, T record, C context);
```

The 4.1.0 upsert executor likewise accepts `Iterable<? extends T>` with a
`JdbcUpsertAdapter<? super T, C>`; an adapter for a supertype may process
subtype records while preserving the context type.

`JdbcUpsertResult.plus(...)` combines typed results from separate record sets.
Use a set-based staging strategy instead when volume or concurrency makes one
existence query per record inappropriate.

## Error handling

- conversion and validation errors use `IllegalArgumentException`;
- JDBC callbacks may throw checked exceptions;
- checked transaction failures are wrapped in `DatabaseAccessException`;
- runtime exceptions retain their original type;
- rollback and cleanup failures are suppressed on the primary exception;
- exception messages must not include credentials or sensitive property values.

## API metadata

Preserve the original introduction version in `@since`. New APIs introduced
in 4.6.0 use `@since 4.6.0`; changed types use `@version 4.6.0`. A retained obsolete public method uses both Java `@Deprecated`
and Javadoc `@deprecated`, including the supported replacement.

## Consolidated provider shared helpers

`context.csvParser().read(file, options, mapper, filter)` maps CSV records into a typed list using the
API `CsvParserService`, `CsvParserOptions` and `DataRow` contracts (4.5.1).
Core `CsvDataParser` owns the single Commons CSV engine; Common `CsvRecordReader`
and `CsvFields` have been retired. The caller supplies aliases, conversion and
filtering rules; the service owns reading and resource closure.
API `FileOperations.listFiles` filters and orders regular
files, `listEntries` supports directory scanning, and `countFiles` supports diagnostics.
`moveCompleted` centralises atomic replacement with fallback or no-overwrite publication,
`deleteTree` removes caller-owned staging trees, and `moveAll` preserves archive semantics.
The same API package owns `DateTimeParsers` for date/time conversion and formatting.
Use strict ISO helpers at configuration and protocol boundaries and explicit provider
formatters for source-specific inputs. `DataValues.requireValue`
validates non-null typed values; `requireUnique` accepts a caller-provided key
set and checked exception factory. `JdbcUpsertExecutor.executePrepared` preserves
update-then-insert semantics, one transaction and dry-run isolation;
The historical `bindNullableDecimals` helper retains its compatibility contract.
Use `bindNullableExactDecimals` for exact `BigDecimal` measures and preserve
SQL NULL rather than converting missing values to zero. Provider-specific SQL and date/business-key mappings remain local.

### Shared transaction lifecycle (4.5.1)

`JdbcTransactionTemplate` and `JdbcUpsertExecutor.executePrepared` delegate to the public API `JdbcTransactions` utility, which also serves Core configuration and registry transactions. It owns commit, rollback, connection cleanup and safe restoration of auto-commit on the borrowed connection. `executeFresh` retains the snapshot store's strict initially auto-commit policy; `execute` retains the existing caller-owned mode. The public entry points retain connection ownership and their existing exception contracts. Prepared statements close before commit; dry runs do not borrow a connection. `AbstractJdbcUpsertAdapter<T,C>` is available to other providers with compatible existence/insert/update SQL and typed parameter bindings.


## Phase 6.1h consolidation (4.5.0)
FileOperations (originally Common, relocated to API in 4.5.1) replaces FileArchives and PathDigestSupport; API HttpRequests.applyHeaders replaces Common HttpRequestHeaders; PluginPropertyType owns conversion functions for declared configuration types. SqlNames shares bounded SQL identifier validation while setup preserves its stricter leading-letter policy. No defaults or module edges changed. Verification and generated Javadoc refresh pending.


## Batch 6.2 update (4.5.0)
Originally Common JDBC, now API-owned `PersistenceResult` replaces four provider persistence records and provides `toMetrics(read)`. The two-count `JdbcUpsertResult` and API `PluginMetrics` retain distinct contracts. Processed-file adapters and source metadata records remain distinct. No new module dependencies. Generated Javadoc and full verification pending.


## Batch 6.3 (4.5.0)
SqlNames is the shared identifier grammar and bracket-quoting implementation for Core setup, generic repositories and provider JDBC paths. Setup retains its stricter leading-letter policy; passwords and JDBC hosts have separate validation. SqlServerInitialiser delegates quoting to SqlNames. No module dependency changes; full verification pending.
