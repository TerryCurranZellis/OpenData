# ADR-0071 — P7-C06: Consolidate JDBC batch execution

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0. P7-C01 through P7-C05 have been validated by the owner.

## Ownership and contract

The JDK-only JdbcBatchExecutor and JdbcStatementBinder are relocated from Common to API's existing exported com.towermarsh.opendata.database package. No third-party dependency or module edge changes. Both execute (int count) and executeLong (long count) delegate to one typed batch loop. The executor closes its prepared statement but does not obtain or close connections, commit, roll back, change isolation, set auto-commit or infer SQL. The caller owns the transaction. A driver BatchUpdateException remains intact, including partial update counts. No automatic retries.

The original bounded int count contract remains for OpenMeteo staging and Ofgem level insertion; overflow is checked before subsequent batches can execute. Core SqlServerRepository retains the long count contract and its one-batch-per-list behaviour, identifier validation, first-record column order and ImportException translation. Inconsistent columns are now checked before borrowing a connection; no writes take place on malformed input.

## Configuration batch migration

Core JdbcConfigurationPropertiesSource application upserts and plugin replacement upserts and JdbcConfigurationSnapshotStore application and plugin insertions now delegate to the same executor. Existing SQL, encryption flags, timestamps, ordering, transaction callbacks, commit and rollback remain unchanged. The plugin snapshot additions are flattened to a typed record list before binding. Empty batches execute no statement batch (the connection/transaction wrappers remain unchanged, including plugin property DELETE on an empty replacement).

## Result policy

- Non-negative counts are summed, including zero.
- SUCCESS_NO_INFO estimates one affected row; not proof of an exact count.
- EXECUTE_FAILED and any other negative code (including -1, previously accepted by Core) throw SQLException.
- A null, short or excess result array throws SQLException; one count per submitted command is expected on successful JDBC batch completion.
- The selected int or long result range is checked without arithmetic wraparound.
- Statement closure is deterministic on success and failure. Failure reporting does not imply already executed batches were rolled back; the caller's existing transaction policy determines that.

Configuration writers previously ignored batch result codes. They now fail on invalid or explicitly failed counts so the existing transaction wrappers can roll back. No new exact affected-row requirement is imposed on legitimate zero results. No changes to SQL script GO parsing (P7-C08), query execution (P7-C07), or transaction management (P7-C09).

## Tests and verification

The previous Common Mockito batch tests are relocated to Core, which already declares Mockito, leaving API production dependencies JDK-only. Tests cover subtype binding, exact batch boundaries, overflow within/across batches, long totals, zero and sentinel counts, invalid result cardinality, driver exception identity, empty input, resource closure and caller connection ownership. Core repository tests verify original column order, prevalidation and long totals. Configuration tests use realistic returned JDBC counts and verify rollback on an explicit failed result. Launcher boundary tests prevent direct addBatch/executeBatch outside the API engine and reintroduction of the old Common classes.

Local Maven clean install, quality checks, live SQL Server insert/repeat-load tests, and configuration save/synchronisation validation remain acceptance gates. Dry runs do not exercise database writes. Generated Javadoc and historical diagrams remain pending final reconciliation.
