# Module dependency review

**Baseline:** `367e96019035017e22206ef9fd1c966d3b4e3561` (main)  
**Target:** 4.5.0 — ADR-0069 Phase 6.0  
**Status:** Draft for review; no implementation authorised.  
**Date:** 10 December 2026

## Governing architecture (ARCH-005)

| Consumer | Allowed internal dependencies |
|---|---|
| API | None |
| Common | API |
| Core | API |
| Plugins | API, Common |
| Launcher | API, Core, Common, Plugins |

Core and Common must remain independent; runtime scope is not an exception. Shared electric and octopus.common family packages are explicitly retained in ADR-0069. Provider-to-provider implementation imports are forbidden. API precedes dependants in the reactor; Core/Common relative order is not a dependency. Launcher is last.

## Proposal impact
- P6-001 and P6-003: pure JDK validation in API foundation; no Common import into Core. Preserve local exception adapters.
- P6-002: Common JDBC or provider-neutral persistence abstraction only if no Core consumer requires it; otherwise reconsider API contract. No new dependency edge.
- P6-004/005: retain provider-owned wrappers and distinct records; no cross-provider references.
- P6-006–010: retain existing ownership until implementation/source review confirms compatibility.
- P6-011: flatten provider-local nested model/validate packages only if approved; preserve shared family packages, update imports, tests, module exports if applicable, docs/templates and reflective/resource references.

## Required verification
Inspect every module POM and descriptor and compile imports before any move. Run ModuleBoundariesTest, JavadocInventoryTest and full reactor `mvn -Dquality.failOnViolation=true clean verify`. Compare package inventories and ensure launcher-only provider assembly. Dry-run must not write provider data, audit rows or archives. No tests run in this review; actual POM/import graph has not yet been independently validated.


## Phase 6.1 update
DataValues and nested Parser<T> are in existing exported API foundation package, using JDK only. Core, Common and Plugins consume API; no new dependency edges or package exports. SqlNames stays in API and delegates general validation. Common DateTimeParsers remains local; Core does not import Common. Full reactor verification pending.


## Phase 6.1h consolidation (4.5.0)
Common FileOperations replaces FileArchives and PathDigestSupport; API HttpRequests.applyHeaders replaces Common HttpRequestHeaders; PluginPropertyType owns conversion functions for declared configuration types. SqlNames shares bounded SQL identifier validation while setup preserves its stricter leading-letter policy. No defaults or module edges changed. Verification and generated Javadoc refresh pending.


## Batch 6.2 update (4.5.0)
Common JDBC `PersistenceResult` replaces four provider persistence records and provides `toMetrics(read)`. The two-count `JdbcUpsertResult` and API `PluginMetrics` retain distinct contracts. Processed-file adapters and source metadata records remain distinct. No new module dependencies. Generated Javadoc and full verification pending.


## Batch 6.3 (4.5.0)
SqlNames is the shared identifier grammar and bracket-quoting implementation for Core setup, generic repositories and provider JDBC paths. Setup retains its stricter leading-letter policy; passwords and JDBC hosts have separate validation. SqlServerInitialiser delegates quoting to SqlNames. No module dependency changes; full verification pending.


## Batch 6.4 classification review (4.5.0)
OfgemOutputColumn owns the eight explicit Annex 9 C:J mappings in the provider extraction package. TariffType and OfgemConsumptionBasis expose code() without changing persisted strings. OfgemPaymentMethod retains its workbook-heading adapter to API PaymentMethod; OfgemRegion remains provider-local. No new module edges or schema changes. Verification pending.


## Batch 6.5 — POM audit
All six reactor POMs reviewed. API has no internal dependencies; Core and Common each depend on API; Plugins depends on API/Common; Launcher depends on Core and runtime Common/Plugins. Parent dependency management entries do not create dependencies. Reactor order remains API, Core, Common, Plugins, Launcher. Version coordinates remain 4.4.0 pending release decision; no library version changes. Local effective-POM and build verification pending.


## Batch 6.6 — Package ownership
Provider-local Ofgem and OpenMeteo model/validate subpackages flattened into transform. All six provider production trees now have exactly four packages excluding shared family trees. Existing module edges and provider registration class names unchanged. Added package-layout regression test; full build pending.
