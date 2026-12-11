# Refactoring plan and approval register

**Baseline:** `367e96019035017e22206ef9fd1c966d3b4e3561` (main)  
**Target:** 4.5.0 — ADR-0069 Phase 6.0  
**Status:** All proposals approved and addressed; 4.5.0 release preparation; acceptance pending.  
**Date:** 10 December 2026

Review each row independently. Set decision to Approved, Rejected, Deferred or Amend; blank/Proposed is not approval. Retain rejected entries and reasons. Implemented/Verified are subsequent states, never implied by approval. No Java change until approval AND source/call-site/test verification. Amendments require renewed approval.

| ID | Proposal | Evidence / risk | Recommendation | Decision | Reviewer notes |
|---|---|---|---|---|---|
| P6-001 | Consolidate compatible text validation via API ValidationRules | Source confirmed; medium: null, trim/strip, messages | Approve only behaviour-preserving subset | Approved | Approved |
| P6-002 | Common three-count persistence result | Source confirmed; medium: Octopus negative counts, public type changes | Amend/assess caller compatibility | Approved | Approved |
| P6-003 | API SHA-256 validation primitive | Source confirmed; medium: exception contract | Approve preserving behaviour | Approved | Approved |
| P6-004 | Retain thin processed-file repositories | Already shared SQL; low | Retain | Approved | Approved |
| P6-005 | Retain distinct metadata records | Source confirmed; domain distinctions | Retain | Approved | Approved |
| P6-006 | Compare SQL identifier validation | Candidate; security-sensitive | Investigate only | Approved | Approved |
| P6-007 | Retain application identity facade | ADR documents delegation | Retain; test packaging | Approved | Approved |
| P6-008 | Audit remaining timeout/directory/default literals | Historical implementation documented | Investigate only | Approved | Approved |
| P6-009 | Review Ofgem payment enum mapping | Candidate; domain semantics | Investigate only | Approved | Approved |
| P6-010 | Audit Maven metadata | POM paths confirmed; contents not reviewed | Investigate only | Approved | Approved |
| P6-011 | Flatten provider-local model/validate subpackages | Tree confirms remaining nested packages; ADR protects shared family hierarchies | Assess move impact first | Approved | Approved |

## Implementation sequence after approval
1. Establish tests for current semantics (including null, Unicode whitespace, invalid hashes, negative and overflow counts).
2. Apply P6-001/003 as isolated changes if approved; verify exact exceptions and messages.
3. Assess caller references for P6-002 before replacing any record; no accidental change to counts.
4. Review P6-006–011 individually; produce detailed evidence and renewed approval for any actual change.
5. Run strict Maven verification, Javadoc and documentation builds, provider dry-runs and maintainer live integration checks. No database migration without independent approval.

## Coverage gate
This is a first review pack, not a completed exhaustive semantic audit. Source inventory and exact Javadoc signature groups are complete for retrieved inputs; full source bodies, private methods, literals, resources, imports, POM contents and caller graphs remain to be audited. No proposal is represented as implemented or verified.

## Batch allocation (10 December 2026)

| Batch | Proposals | Status |
|---|---|---|
| 6.1 | P6-001, P6-003; parsing review | Implemented subset; verification pending |
| 6.2 | P6-002, P6-004, P6-005 | Implemented / retain decisions; verification pending |
| 6.3 | P6-006 | Implemented; verification pending |
| 6.4 | P6-009 | Implemented; verification pending |
| 6.5 | P6-007, P6-010 | Implemented / retained; verification pending |
| 6.6 | P6-011 | Implemented; verification pending |
| 6.7 | Final regression, dependencies, docs and Javadoc | Release preparation implemented; acceptance pending |
| 6.6a | P6-008 | Implemented targeted cleanup; verification pending |

### Batch 6.1 implementation
API ValidationRules owns two explicit legacy text contracts and SHA-256 normalisation. Core SourceFileMetadata, API PluginDescriptor and four provider records delegate while preserving caller messages, null behaviour, trim order and digest requirements. ConfigurationValidation already delegates; InitialisationRequest retains strip and password rules. ExtractedOctopusStatement does not gain stricter hash validation. Regression tests cover null, Unicode whitespace, control characters and SHA-256. Core and Common remain independent.

Parsing review: ApplicationPropertyValues returns typed defaults without conversion and catches RuntimeException; PluginPropertyValues parses textual defaults, supports checked ValueParser exceptions and uses different missing-value/diagnostic rules. Both already use API PropertyParsers for booleans. CsvFields and NesoCsv already share generic nullable conversion; NESO comma/null rules are local. No new single-caller abstraction or parser behavioural change in this batch. Further source/call-site review needed to identify safe parsing consolidation.

Maven, SpotBugs, Checkstyle and Javadoc generation have not been run. Batch 6.1 is not verified; regenerate Javadoc after successful build. Maintainer approval recorded in ea5d544.

## Revised Batch 6.1 — DataValues consolidation (approved by maintainer)

| Task | Scope | Status |
|---|---|---|
| 6.1a | Shared text and hash validation | Implemented in 5ff9316; verification pending |
| 6.1b | Merge ValidationRules and PropertyParsers into API DataValues | Implemented; verification pending |
| 6.1c | Generic checked parser and date/time review | DataValues.Parser<T> replaces Common ValueParser; DateTimeParsers retained for its multi-format and UTC policy |
| 6.1d | Core and Common property conversion | Implemented shared DataValues.parse; typed defaults, missing values, diagnostics retained |
| 6.1e | Provider parsing | Octopus and Ofgem monetary conversion now uses DataValues.parse with contextual failures; NESO missing/comma rules remain local; further source review pending |
| 6.1f | Remove superseded classes | ValidationRules, PropertyParsers and ValueParser removed; identified callers migrated; full compile pending |
| 6.1g | Tests, Javadoc, docs | Source Javadocs, package inventories, focused tests and active references updated; generated Javadoc and strict Maven verify pending |

The new generic method translates checked and unchecked conversion failures into the caller's chosen exception type, retaining original causes. No new module dependency, database migration, default change or SQL identifier grammar change. Direct code search used the default branch plus known Phase 6.1a changes; a full repository grep/compile is required to confirm no references were missed. The public class/interface removals require recompilation of external plugins; no compatibility facade retained. DateTimeParsers retains explicit format ordering, strict resolution and UTC fallback; do not replace ISO-only configuration semantics with flexible dataset parsing. Historical inventories and ADRs retain their original names.

### Additional consolidation candidates (approved for implementation)

| ID | Candidate | Evidence and proposed approach | Decision |
|---|---|---|---|
| P6-012 | Common FileArchives and PathDigestSupport | Both own JDK filesystem operations. Consider FileOperations for listing/counting/path names/archive moves, with digest computation either retained or moved into a cohesive digest helper. Preserve exception and archive contracts. | Approved |
| P6-013 | API HttpRequests and Common HttpRequestHeaders | Common header helper filters stale User-Agent and sets application identity; API already owns shared request execution. Consider API header application, preserving Core explicit override policy and existing header tests. No timeout/default changes (P6-008 deferred). | Approved |
| P6-014 | PluginPropertyType and PropertiesPluginDefinitionLoader | Loader has type switch covering 11 declared types; consider enum-owned conversion/validation or shared converter registry. Preserve blank handling, boolean diagnostic cause chain and persisted format; do not change types or defaults. | Approved |
| P6-015 | InitialisationRequest and SqlNames | Existing grammars differ: setup requires leading letter, general SQL names permit underscore. Covered by approved P6-006 in Batch 6.3; do not unify grammar silently. | Covered by P6-006 |
| P6-016 | DiscoveryTextNormalizer / CollectionCopies / ExceptionMessages | Source reviewed: different responsibilities (search token policy, immutable collection copying, root cause traversal). Retain distinct, avoid generic utility dumping ground. | Approved retain |

Batch 6.1 is implemented for the identified subset, not an exhaustive parsing audit. Run strict reactor build before Batch 6.2. Additional candidates require review, not automatic implementation.

## Batch 6.1h — Additional approved consolidation (P6-012 through P6-016)

| ID | Outcome | Status |
|---|---|---|
| P6-012 | Common FileOperations combines FileArchives and PathDigestSupport, including digest streaming, list/count and archive moves. Identified provider callers and tests migrated; old types removed. | Implemented; verify pending |
| P6-013 | API HttpRequests.applyHeaders replaces Common HttpRequestHeaders; existing strategies and tests migrated. Core explicit User-Agent overrides unchanged. | Implemented; verify pending |
| P6-014 | API PluginPropertyType owns the 11 declared conversion functions; Core loader delegates instead of switching. Blank values, persisted types and diagnostic policy unchanged. | Implemented; verify pending |
| P6-015 / P6-006 | API SqlNames owns one bounded identifier grammar. Setup retains strip, leading-letter requirement, original messages and password semantics; ordinary SQL names still allow leading underscore. | Implemented subset; verify pending |
| P6-016 | DiscoveryTextNormalizer, CollectionCopies and ExceptionMessages retained after source comparison. | Review complete; no code change |

No module dependency or persisted configuration changes. Public filesystem helper removals require rebuilding external plugins. Default-branch code search plus branch source inspection identified callers; full compile and repository grep remain required. Generated Javadoc must be refreshed; historical ADRs and inventory snapshots preserve their original names. P6-008 remains deferred.

## Batch 6.2 — Persistence results and generic data handling

**Baseline:** 4294fb01a5fd050f4a2b8ba2847f16c6733e6380. Maintainer confirmed preceding code valid on 10 December 2026.

| ID | Outcome | Status |
|---|---|---|
| P6-002 | Four provider-specific three-count records replaced by Common JDBC PersistenceResult; repositories, loaders, tests and active references migrated. | Implemented; verification pending |
| P6-004 | Retain provider-specific processed-file repository adapters. Both already delegate SQL and key normalisation to JdbcCompletedFileKeys. | Review complete; retain |
| P6-005 | Retain SourceFileMetadata and the two extracted Octopus records, whose URI, date, text and validation contracts differ. Shared validation already delegated to DataValues. | Review complete; retain |

PersistenceResult.toMetrics(read) preserves the caller's actual read count, without assuming that it equals inserted + updated + skipped. Counts remain long. The common constructor rejects negative counts; this intentionally tightens the former Octopus record (which had no guard), but its sole production constructor obtains inserted/updated from validated JdbcUpsertResult and uses zero skipped. OpenMeteo's negative-count diagnostic loses its trailing period. JdbcUpsertResult remains a separate two-count execution result with checked addition; PluginMetrics remains the API execution contract. Electric loaders already use generic JdbcUpsertExecutor.executePrepared; no transaction, SQL, dry-run or locking changes. Ofgem replacement and OpenMeteo staging are not equivalent to row-by-row upserts.

Regression tests cover negative counts, independent read counts and large long values. Existing repository tests migrated. External plugins using removed types must update imports and recompile. Full Maven, SpotBugs, Checkstyle and generated Javadoc verification pending; no new dependencies or database changes.

## Batch 6.3 — SQL identifier validation (P6-006 / P6-015)

Maintainer confirmed readiness following Batch 6.2. Reviewed SqlNames, InitialisationRequest, SqlServerInitialiser, SqlServerRepository, JdbcCompletedFileKeys, OpenMeteoConfiguration and OpenMeteoRepository. P6-015 already consolidated identifier grammar. This batch removes SqlServerInitialiser's unchecked private bracket-quoting helper and uses SqlNames.quote for database creation, login/user creation and setup script database substitution. Setup still requires a leading letter and uses strip; general SQL names permit a leading underscore. Password escaping, hostname checks, fixed SQL and parameter binding are unchanged. Removed orphaned setup Javadoc. Added boundary and malformed identifier tests. No SQL resource, schema, configuration or dependency changes. Full reactor and live setup verification pending.

## Batch 6.4 — Energy classifications and enums (P6-009)

Reviewed API PaymentMethod and TariffType and provider OfgemPaymentMethod, OfgemConsumptionBasis and OfgemRegion against extractor and JDBC bindings. ADR-0065 Phase 4b deliberately preserves OfgemPaymentMethod as a provider heading adapter: OTHER is not direct debit, and declaration order determines workbook section order. Retain that adapter and provider-specific region and consumption basis enums; no duplicate independent persisted payment codes remain. Add code() to TariffType and OfgemConsumptionBasis, consistent with PaymentMethod and OfgemRegion. Replace extractor's private ColumnMeaning record and static list with package-local OfgemOutputColumn enum, explicit zero-based indexes 2–9, original order and identical mappings; no provider layout metadata in API. Regression fixture checks all 48 extracted rows, classification codes, VAT flags and source-cell positions. API tests check tariff codes. No change to database strings, schema, validation of arbitrary record inputs, transaction semantics or module edges. Full reactor and Javadoc refresh pending. Batch 6.3 verification was not independently confirmed.

## Batch 6.5 — Application identity and Maven metadata (P6-007 / P6-010)

Baseline: 6a6b24c828d55dbd665ca1b997a3f0e58425e5b9. Reviewed all six reactor POMs, API ApplicationIdentity and filtered application-metadata.properties, Core ApplicationInfo and existing identity/boundary tests. Retain the API identity and Core presentation facade; tests strengthen consistency of product name, version, runtime and User-Agent with filtered metadata. Manifest version precedence and development fallback remain unchanged. Packaging itself requires local verification.

Parent dependencyManagement now owns versions of opendata-core, spotbugs-annotations (4.10.5) and log4j-to-jul (2.26.1); child declarations and scopes retained. Core's nine identical parent properties removed; the Mockito startup-agent expression is shared in the parent, while Core/Common/Plugins retain opt-in and API/Launcher remain opted out. Core overrides for jsoup (1.23.2 versus parent 1.24.1), SpotBugs plugin (4.10.4.0 versus 4.10.5.0), Enforcer (3.6.3 versus 3.7.0) and JaCoCo (0.8.15 versus 0.8.16) deliberately retained: changing versions is outside the approved audit. Core-specific JavaFX, timestamp and other local properties retained. Parent/compiler release 24, JDK 27 minimum, root-only legacy aggregate Javadoc, per-module plugin activation and dependency-analysis exclusions unchanged. Reactor declaration order API, Core, Common, Plugins, Launcher is consistent with internal dependencies; Core/Common are independent siblings. No new module edges or library upgrades.

All six POMs currently declare project/parent version 4.4.0 even though source changes target 4.5.0. This is a release decision rather than a duplicate-property cleanup: leave coordinates unchanged for now, and explicitly resolve version bump before release in Batch 6.7. Consequently the packaged runtime identity is expected to report 4.4.0 until version alignment. Full effective-POM comparison, strict Maven build, packaged manifest/resource check and generated Javadoc refresh remain outstanding.

## Batch 6.6 — Provider package restructuring (P6-011)

Moved OfgemWorkbookDataValidator, DailyWeatherRecord and OpenMeteoResponseValidator directly into their respective provider transform packages. Moved four corresponding test classes (including OfgemModelTest); migrated identified imports and merged three obsolete package inventories into the two surviving transform package-info files. All six providers now have exactly four production packages (root, extract, transform, load), excluding the deliberately retained shared electric and octopus.common family packages. No class or method behaviour changed, no module boundary crossed, and registration entry points remain unchanged. Reviewed seven plugin configuration resources for reflective references; no relocated type references found. Added a launcher boundary test to reject extra provider-local packages in main/test sources (missing provider-specific test trees are allowed). Updated architecture, standards, guides and template documentation. Old fully qualified class names are no longer available; external consumers must recompile. Generated Javadoc and baseline inventory snapshots have not been regenerated. Full Maven, source-wide reference and runtime verification remain pending.


## Batch 6.6a — Remaining configuration defaults (P6-008)

Maintainer explicitly reopened P6-008 before final acceptance. Reviewed API HttpTimeoutProperty, HttpRetryPolicy, PluginDirectoryProperty; Core HttpDownloadOptions, runtime/bootstrap/pool configuration, ConfigurationCatalogue and ConfigurationEditPolicy; Common PluginPropertyValues; provider configurations and packaged network property definitions. The existing canonical timeout/directory keys are reused by the edit allowlist; retry keys now have a single Java owner in HttpRetryPolicy and are reused by Common parsing and Core editing. The allowlist remains explicit; no new editable or displayable fields. HttpDownloadOptions delegates positive duration validation to DataValues, preserving null-check order and messages. Runtime defaults and bootstrap pool defaults already share their owners; no new global constants class. Packaged plugin definitions remain explicit release catalogue data rather than filtered or dynamically rewritten values. Added regression assertions comparing packaged connect/request/retry defaults to current fallback values and checking runtime logging/execution defaults.

Effective settings unchanged: Core generic download 20/180 seconds, Ofgem 30/120, OpenMeteo 30/60, Electric Demand/Supply 30/180; retry six total attempts, one-second nominal initial delay, ten retries maximum, 30-second delay cap; pool 8/8/1 with 30-second wait; parallel plugins 4 and shutdown 30 seconds; logs directory, 10 MiB limit, ten files, append true. Ofgem download.working-directory remains distinct from Octopus working.directory; required Octopus paths remain required. No persisted key renames, database writes, default changes or new module dependencies. Existing ADR-0070 synchronisation and masking policies unchanged. This is a targeted source/resource audit, not an exhaustive literal scan; full Maven, Javadoc and integration verification pending.

## Batch 6.7 — Release preparation
All six Maven coordinates and documentation generator metadata aligned to 4.5.0. Core inherits parent jsoup, SpotBugs, Enforcer and JaCoCo versions. See the 4.5.0 release record and test inventory for remaining acceptance gates. No claim of executed Maven, live integration or generated documentation verification is made.
