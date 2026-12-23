# ADR-0071: Module Simplification and Generic Framework Services

| Attribute | Value |
|---|---|
| Status | Completed (owner accepted 23 December 2026); shared release acceptance tracked under ADR-0075 |
| Date | 2026-12-19 |
| Project | OpenData |
| Baseline | 4.5.0 |
| Scope | API, Core, Common, Plugins and Launcher |
| Decision type | Architecture and phased refactoring |

## 1. Context

The consolidated development baseline is commit `04fefbedac18900c0f2622d639dfba8e648b2349` on main.
ADR-0065 and ADR-0069 reduced duplicate utilities, but the existing prohibition
on Core depending on Common leaves shared parsing, JDBC and download
implementations split across modules. Common also contains functionality whose
logical owner is API or Core.

The project owner agreed in principle to retire Common and expose generic
framework services, returning typed records rather than restricting parsed
results to maps of strings.

## 2. Decision

Retain four Maven modules after migration:

| Module | Responsibility |
|---|---|
| opendata-api | Contracts, shared immutable records and dependency-free foundational operations, including validation and JDK-only JDBC helpers where appropriate |
| opendata-core | Service implementations, HTTP downloading, file parsing, connection pooling, configuration, orchestration, CLI and GUI |
| opendata-plugins | Provider-specific extraction, transformation, validation and persistence policy |
| opendata-launcher | Runtime assembly and startup |

Core and Plugins depend on API, not on each other. Launcher assembles their
implementations. During migration Common remains temporarily available;
remove it only when every required consumer and test has migrated. No reverse
dependencies, split packages, duplicated implementations or provider imports
from framework modules are permitted.

Retain approved specialist libraries (Commons CSV, Apache POI, Jackson,
PDFBox, Jsoup, DBCP and others where required). Retirement of the OpenData
Common module is not removal of Apache Commons libraries.

### 4.5.1 test ownership amendment (20 December 2026)

Launcher is exclusively the executable NetBeans/CLI/GUI startup and runtime
assembly module; it owns no tests or JUnit dependency. API unit tests remain
independent of sibling modules. Core owns framework unit tests and repository-wide
architecture/Javadoc guards. Plugins owns provider tests, including integration
tests requiring the real packaged catalogue, configuration hooks, registration
SQL and Core service implementations.

Plugins may depend on Core **only in Maven test scope**. This is an explicit
test-only exception to the production boundary; neither production imports nor
compile/runtime dependencies on Core are permitted in Plugins. Core and API
must not depend on Plugins, including in test scope. No cyclic reactor
dependencies, production JPMS changes or provider dependency leakage into the
published runtime are introduced. Cross-module configuration/registry tests
retain their test package names for package-private Core access under
classpath-based Surefire; production APIs are not widened for testing.
Provider-specific CSV, Excel, JSON and HTTP integration tests live in the
appropriate provider or shared Electric packages. Generic HTML/HTTP integration
belongs in Core. ModuleBoundariesTest enforces the test-scope exception and
startup-only Launcher. The full reactor test run remains required.

## 3. Generic parsing

Expose typed parsing service contracts in API. The primary
file parsing operation returns `List<T>` for the requested record type.
The legacy `com.towermarsh.opendata.parser.DataParser<T>` and its factory
remain Core-owned compatibility adapters for generic map-based ingestion;
they are not provider service contracts. CSV, Excel, JSON and PDF consumers
use the specialised API interfaces where appropriate. Do not duplicate engines
or widen API solely to expose the legacy adapter. This allocation was approved
by the owner on 23 December 2026 (R71-01).
Core owns resource lifetimes, character encoding, CSV dialects, Excel sheet
selection and JSON decoding. Provide a format-neutral row abstraction and
caller-supplied typed mapper for tabular data; keep source-specific alias,
missing-value, date and semantic conversion rules in plugins.

JSON supports direct typed array deserialisation and explicit extraction and
mapping for nested structures and parallel arrays (including OpenMeteo).
Do not force arbitrary JSON, complex Ofgem workbooks or PDF documents into a
flat row model. Support specialised extraction where required without
duplicating generic resource handling. Do not expose third-party parser
objects in API contracts. Preserve source lineage, ordering, failure
diagnostics and dry-run semantics. Consider bounded or streaming processing
for large sources as a separate requirement; do not require it for the initial
List<T> contract.

The precise service signatures, options, context construction and migration
compatibility are to be established and tested in Phase 7.0/7.3 rather than
treated as final from illustrative examples.

## 4. Other shared services

- Provide Core-owned HTTP download and discovery services through API
  contracts; reuse the existing retry policy, timeouts, user agent and
  cleanup behaviour.
- Extend the existing PluginExecutionContext with explicit service access
  as appropriate. Preserve constructor injection and testability; no DI
  framework or direct Core dependency in providers.
- Consolidate compatible JDBC query, update, batch, upsert, script and
  transaction mechanics. Retain provider SQL, natural keys, database
  locks and transactional policy. Preserve resource ownership, rollback,
  exception and affected-row contracts.
- Move dependency-free validation, temporal conversion and filesystem
  operations to their appropriate API packages. Put framework-dependent
  implementations in Core and expose API contracts when plugins need them.

## 5. Phased implementation

| Phase | Scope |
|---|---|
| 7.0 | Complete source and dependency inventory, target class/package mapping and migration acceptance plan |
| 7.1 | Relocate dependency-free Common functionality and tests to API |
| 7.2 | Consolidate HTTP downloading and discovery |
| 7.3 | Define generic parser contracts, options, row mapping and service access |
| 7.4 | Consolidate CSV parsing and migrate CSV consumers |
| 7.5 | Consolidate Excel parsing, preserving complex workbook behaviour |
| 7.6 | Consolidate JSON parsing, preserving structured responses |
| 7.7 | Consolidate JDBC execution and transaction mechanics |
| 7.8 | Migrate remaining plugin consumers and verify behavioural parity |
| 7.9 | Remove redundant classes, packages and dependencies |
| 7.10 | Remove opendata-common from reactor, launcher and packaging (P7-C09B implemented; owner continued to C10) |
| 7.11 | Full regression, acceptance, Javadoc, diagrams and documentation reconciliation |

Each implementation batch must be independently buildable and reviewable.
Use the existing Maven/JDK baseline and quality gates; retain module-owned
tests and update architecture checks as responsibilities change. No schema
or release version change is authorised by this ADR alone.

## Implementation progress (20 December 2026)

The owner confirmed P7-C10 following its constructor-safety correction and
authorised P7-C11. The thirteen implementation batches C01–C11 including C09A
and C09B have been implemented. Common is retired; API owns foundational
utilities and generic JDBC, and Core owns CSV, Excel, JSON, PDF, HTTP and HTML
discovery engines. Provider interpretation and persistence policy remain local.
P7-C11 consolidates remaining identified text and uniqueness checks while
preserving distinct configuration and secret policies.

At the original 20 December review, Phase 7.11 remained open. All 55 production package descriptors were inspected;
selected incomplete Javadoc and obsolete guidance were corrected. Complete
repository-wide member Javadoc coverage, tag/link correctness, regenerated
Javadoc, diagrams and manuals, local strict Maven build and the owner's
post-merge end-to-end SQL Server test are not yet verified. That source review alone did not authorise closure or merge. See
[closure evidence and outstanding gates](../development/phase-7-p7-c11-validation-and-closure.md).
ADR-0072 is a separate future proposal brought into this branch without
implementing any new formats.

## Final decision and handover — 23 December 2026

The owner accepted the architecture follow-up R71-01–04 and authorised
finalisation of ADR-0071. The architectural implementation is completed and
accepted. The combined repository-wide documentation, strict build and
packaged/live SQL Server release acceptance gates are carried forward into
ADR-0075 P11, without claiming that those checks have already been executed.
This handover does not authorise merging or tagging the 4.6.0 release, or
commencing ADR-0072 before the remaining shared acceptance gates pass.
See [closure evidence](../development/phase-7-p7-c11-validation-and-closure.md).

## 6. Acceptance criteria

- Four-module reactor with no dependency or reference to the retired Common
  artifact in active build, runtime assembly or packaging.
- A single authoritative implementation of each equivalent generic operation.
- Typed parser results and reusable format-specific engines; no mandatory
  conversion to Map<String,String> for typed consumers.
- Existing six plugins preserve data interpretation, provenance, metrics,
  database isolation, error reporting and dry-run behaviour.
- Maven clean verify, Checkstyle, SpotBugs, module boundary tests,
  documentation validation and relevant live SQL Server acceptance pass.
- Updated package documentation, ADR register, developer guides and diagrams.

## 7. Related decisions

Builds on ADR-0065 (generic utilities), ADR-0068 (provider package layout),
ADR-0069 (shared metadata and values), ADR-0067 (launcher), ADR-0049 (shared
validation and JDBC) and ADR-0023 (format parser adapters).
Amends the Common-module allocation in earlier module decisions when the
migration is complete, not before. Preserve the historical ADRs.
