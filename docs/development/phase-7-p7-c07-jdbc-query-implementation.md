# ADR-0071 — P7-C07: Consolidate JDBC query and update execution

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0. P7-C01 through P7-C06 have been validated by the owner.

## API ownership

JdbcQueries adds update (with and without parameters) and insertReturningKey (with optional caller-defined update-count validation). The caller owns SQL, binding, row mapping, affected-count requirements, connection and transaction. The helper owns prepared statement and result-set closure. Generated-key inserts request RETURN_GENERATED_KEYS, validate the caller's count policy before reading the first long key, and reject missing or SQL-null keys. No retries or implicit commits. AbstractJdbcUpsertAdapter, JdbcUpsertAdapter and JdbcCompletedFileKeys move from Common to the existing exported API database package. AbstractJdbcUpsertAdapter delegates to JdbcQueries. Completed-file key normalization and lookup ownership remain unchanged.

## Migration

Core SqlServerIngestionAuditRepository, JdbcPluginRunAudit, JdbcPluginRegistry and JdbcConfigurationPropertiesSource now delegate single prepared operations. OfgemPersistenceRepository, OpenMeteoRepository, OctopusPersistenceRepository and OctopusAdjustmentPersistenceRepository likewise delegate their single prepared operations. Octopus adapters and completed-file extractors import the relocated API types. SQL, parameters, locks, row counts and existing transaction wrappers remain unchanged. Ofgem computes the source hash before preparing the source-file insert so the checked file I/O remains outside the SQL binder. Core ingestion audit now retains the cause of a SQLException; generated SQL-null keys fail explicitly.

Repeated prepared statements in JdbcUpsertExecutor and JdbcConfigurationSnapshotStore intentionally retain their current scope for reuse. The snapshot store's locked reads and single registration/recovery/version writes now use JdbcQueries, preserving query order and lock hints. Initialisation's database and login existence queries also use JdbcQueries, with administrative DDL and connection ownership unchanged. Transaction and SQL script consolidation remain P7-C09 and P7-C08. No universal repository, reflection, new schema, dependency or artifact-version changes.

## Regression

JdbcQueriesTest covers raw update counts, binder failures, generated keys, count validation before key retrieval, missing/null keys and resource ownership. JdbcCompletedFileKeysTest moves to Core with its existing Mockito support. Existing registry, audit, weather, Ofgem and Octopus tests remain applicable. Module boundary checks verify a single API owner for the relocated types.

Acceptance requires a local clean install with quality checks and SQL Server integration checks, including generated identity values, repeat provider runs, configuration persistence, registry changes and run audit completion. Dry runs alone cannot validate persistence. Generated Javadoc and diagrams remain pending reconciliation.
