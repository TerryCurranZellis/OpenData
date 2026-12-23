# Architecture Traceability

**Document ID:** ARCH-024
**Version:** 4.6.0  
**Status:** Current 4.6.0 traceability; release acceptance pending
**Baseline date:** 15 August 2026  

---

| Decision/capability | Implementation evidence | Verification |
|---|---|---|
| Packaged plugin manifest | `ClasspathPluginRegistry`, plugin index/properties | catalogue tests |
| Persistent plugin lifecycle registry | `JdbcPluginRegistry`, `core.plugin_registry`, CLI lifecycle commands | registry/CLI tests; live SQL pending |
| Database-backed configuration | registration service and JDBC property source | configuration tests; live registration pending |
| Shared typed property parsing | `PluginPropertyValues`, `PluginPropertyType`, `DataValues` | shared and provider configuration tests |
| Shared value validation | `DataValues`, `SqlNames` | boundary, date, duration and identifier tests |
| ADR-0071 module ownership | Four reactor modules, API-owned contracts and Core service implementations | `ModuleBoundariesTest` |
| ADR-0075 duration and presentation | `DurationConstants`, `DurationFormat`, `DurationFormatter`, `NumberFormatter` | foundation tests and runtime log review |
| ADR-0075 monetary precision | `CurrencyConstants`, `CurrencyFormatter`, `CurrencyResolution`, `MonetaryPrecision` | exact-decimal and provider tests |
| ADR-0075 Unicode handling | `ByteOrderMark`, `TextEncoding`, `UnicodeText`, Core `UnicodeJsonParser` | strict decoding, round-trip and live JDBC evidence |
| Documentation quality | `JavaDocumentationAudit.java`, strict root aggregate Javadoc | zero source findings and successful aggregate invocation reported; fresh verification pending |
| Shared transaction ownership | `JdbcTransactionTemplate`, `JdbcTransaction`, `JdbcConnectionCleanup` | commit, rollback, suppressed failure and state-restoration tests |
| Shared JDBC batches | `JdbcBatchExecutor`, `JdbcStatementBinder` | batch threshold and result-count tests |
| Shared typed upserts | `JdbcUpsertExecutor`, `JdbcUpsertAdapter`, `JdbcUpsertResult` | insert/update/count tests and Octopus repository tests |
| Ofgem period replacement | `OfgemPersistenceRepository` plus shared transaction/batch infrastructure | focused repository tests; live SQL pending |
| OpenMeteo staging and cleanup | `OpenMeteoRepository`, temporary table, application lock and cleanup callback | focused repository tests; live SQL pending |
| Octopus typed energy adapters | electricity/gas adapters plus generic upsert executor | insert/update/rollback tests; live SQL pending |
| Repeated/all plugin selection | command parser and `PluginSelectionResolver` | parser/selection tests |
| Bounded parallel execution | coordinator and thread factory | coordinator tests |
| Contextual JUL | log context/formatter | focused tests/source review |
| Side-effect-free dry run | no-op audit, unavailable data resource, provider dry-run branches | coordinator and provider dry-run tests |
| Ordered SQL scripts | `/sql`, `core.schema_version`, registry migration | fresh/repeat live install pending |
| Manifest documentation engine | manifests/templates/scripts | documentation validation/build |
| Processing refactor documentation | ARCH-028, ADR-0049, provider architecture/reference and final audit | Documentation Batches 1–2 |

## Required integration evidence

- `mvn -Dquality.failOnViolation=true clean verify` on the release candidate;
- documentation validation and all manifest-driven document builds;
- fresh and repeat SQL installation;
- provider write, rollback, idempotency, archive and permission tests;
- register/list/disable/enable/unregister acceptance;
- repeated/multi/all run and dry-run acceptance; and
- secret/private-key release scan.
