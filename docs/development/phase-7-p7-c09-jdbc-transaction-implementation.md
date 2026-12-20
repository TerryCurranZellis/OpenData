# ADR-0071 — P7-C09: JDBC transaction management consolidation

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0. Owner requested continuation after P7-C08.

## Ownership and migration

Move JdbcConnectionCleanup, JdbcTransaction, JdbcTransactionTemplate, JdbcTransactions, JdbcUpsertExecutor, JdbcUpsertResult and PersistenceResult to the API database package. Delete the old Common JDBC package and descriptor. Core configuration property writes and plugin registry writes delegate to JdbcTransactions.execute; configuration snapshots delegate to executeFresh, preserving the existing strict initial auto-commit check and IOException propagation for backups. Existing SQL, locks, transaction scopes, connection borrowing, provider metric semantics, statement reuse and dry-run behaviour are retained. All six provider load paths use the relocated API types. No new third-party dependencies or module edges.

## Lifecycle and safety

The public JdbcTransactions utility has caller-owned execute overloads (with or without cleanup) and executeFresh. The borrowed-connection JdbcTransactionTemplate and prepared upsert facade keep their original exception contracts. Work and commit failures trigger rollback, including fatal Errors. Only after successful commit or rollback is the cleanup hook called, followed by restoration of the original auto-commit value. If rollback fails, neither cleanup nor auto-commit restoration runs, because resetting auto-commit can implicitly commit unresolved work. A begin, rollback, cleanup or restoration failure requests Connection.abort(Runnable::run); errors from the abort are retained as suppressed exceptions. The owner still closes the connection handle. Driver and DBCP pool eviction behaviour must be checked in a real SQL Server failure scenario; an abort attempt is not a guarantee of physical termination.

Post-commit cleanup failures remain visible as failures even though the primary data transaction has committed. No automatic retry is introduced. OpenMeteo retains its session-specific DROP TABLE and SET XACT_ABORT OFF cleanup; its separate cleanup commit now occurs only when both cleanup actions succeed. If either fails the shared lifecycle requests abort without restoring auto-commit. No changes to transaction isolation (existing levels are retained), savepoint semantics or SQL Server application locking; nested transaction ownership is not supported. The compatible execute mode permits an initially manual-commit connection only when the caller owns all pending work.

## Regression and acceptance

Relocate five existing Common tests to Core with its Mockito support; update three provider test imports. Expand transaction tests for original manual-commit mode, strict fresh-connection policy, checked backup errors, commit failure, begin failure, rollback failure, cleanup failure, restore failure, abort failure and suppressed exceptions. Change previous unsafe rollback/cleanup restoration expectations deliberately. Launcher module boundaries enforce a single API owner. Existing prepared-upsert dry-run and statement-closure tests, provider persistence, configuration and registry tests remain applicable. The shared JDBC reference, architecture and diagram source have been updated. Historical inventories and generated documentation remain unchanged.

Acceptance: local clean install with Checkstyle and SpotBugs; repeat all six provider loads against a disposable test database; configuration save/recovery/registration; test driver/pool behaviour on rollback and cleanup failure. No SQL/schema or Maven version changes. Dry-run alone does not validate transactions.

## Dependency-analysis correction

Following owner validation, Maven dependency analysis reported three unused Common dependencies after JDBC relocation. Remove Common's opendata-api, mockito-core and spotbugs-annotations declarations and its Mockito startup-agent override. The remaining two production utility classes use only the JDK; their three tests use JUnit Jupiter only. Keep the JUnit API and service-loaded engine, existing quality plugins and dependency-analysis enforcement. No Java source or Maven version changes. Local clean install remains the acceptance gate.
