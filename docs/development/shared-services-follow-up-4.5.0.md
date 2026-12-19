# Shared services follow-up review — 4.5.0

Baseline: `aa1a130a43599ff8bd54751adb7f22c35cb598f2` on `docs/4.5.0-phase-6-proposals`.

Related decisions: ADR-0065, ADR-0069 and the existing module-boundary tests.

## Implemented in this review branch

- Move PluginPropertyValues, package documentation and existing tests to API,
  preserving the package name and behaviour. Export the package from API.
- Permit Core to use that API-owned package and guard against duplicate
  implementations in Common or Core.
- Introduce the JDK-only JdbcQueries helper and apply it to
  SqlServerRepository.tableExists, DatabaseHealthCheck.check and
  JdbcCompletedFileKeys.read. Keep parameter binding, SQL, error translation,
  transaction and connection ownership in their existing repositories.
- Add query resource-scope regression tests using Core's existing test dependencies.

## Outstanding consolidation proposals

| ID | Evidence | Proposed disposition |
|---|---|---|
| SS-01 | Core CsvDataParser and Common CsvRecordReader both open a reader and a Commons CSV parser | Share a single CSV engine. Prefer a Core-supplied API parser capability, or explicitly revise the Core/Common boundary to use Common as a lower-level infrastructure dependency. Do not add Commons CSV to the JDK-only API without an architecture decision. Preserve charset, trim versus ignore-surrounding-spaces, dialect, mapping, filter and exceptions. |
| SS-02 | Core SqlServerRepository.insert and Common JdbcBatchExecutor both bind, batch and count | Shared JDBC batch primitive with long result counts, preserve single-batch behaviour in Core and bounded batches in providers. Review invalid negative counts (Core currently accepts -1), overflow and exception contracts before replacing. |
| SS-03 | Core configuration JDBC transaction wrappers and Common JdbcTransactions | Review callback and error contracts, commit/rollback, connection cleanup and pooled auto-commit restoration before migrating. |
| SS-04 | Other repositories use prepareStatement/executeQuery | Migrate compatible queries to JdbcQueries in small batches; preserve generated keys, locking, multi-result and transaction-specific behaviours. |
| SS-05 | ApplicationPropertyValues and PluginPropertyValues | Both already delegate typed conversion to DataValues. Retain separate facades for case normalisation, defaults and exception contracts. |

No database schema changes, external dependencies, or new Core/Common dependency.
The full Maven reactor, Checkstyle, SpotBugs and SQL Server integration checks
have not been executed in this environment. Do not merge before local verification.
