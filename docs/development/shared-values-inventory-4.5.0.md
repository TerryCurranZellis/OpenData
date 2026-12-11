# Shared values inventory — ADR-0069

**Target:** 4.5.0  
**Baseline:** 8 December 2026, plugin package refactoring branch (Electric rename included).  
**Status:** Initial inventory; not an exhaustive repository-wide audit.

| Area | Evidence | Action / owner |
|---|---|---|
| Product identity | Core ApplicationInfo; packaged application-metadata.properties; packaged config/application.properties has 4.0.0 | API application identity; Maven-filtered version; Core presentation delegates |
| HTTP User-Agent | HttpDownloadOptions 1.0; JsoupHtmlLinkDiscoverer 3.0; electric.NesoCkanClient 3.1; OpenMeteoDownloader 1.0; Ofgem registered header 0.1; template 2.0 | Uniform generated identity; handle stale SQL-backed endpoint headers at request boundary |
| HTTP defaults | Core 20/180 s; Ofgem 30/120 s; OpenMeteo 30/60 s; Electric 30/180 s | Shared defaults with intentional provider overrides; do not change existing effective timeouts in identity phase |
| Timeout keys/types | download.connect-timeout (Duration), connect-timeout-seconds (integer), http.connect-timeout-seconds (string) | Canonical http.connect-timeout and http.request-timeout with tested persisted-value migration |
| Pool defaults | Bootstrap/runtime max-total 8 and max-idle 8; DatabasePoolConfig defaults 12 and 4 | Review call paths before choosing canonical values; preserve effective behaviour |
| Pool wait units | database.pool.max-wait-seconds vs max-wait-millis | Review compatibility and precedence |
| Runtime defaults | ApplicationRuntimeConfiguration repeats defaults in factory and defaultPropertyValues | Define once; keep bootstrap seeding consistent |
| Maven metadata | Repeated module dependency and plugin versions | Audit parent dependency/plugin management; avoid unrelated upgrades |
| File/date/security/logging | Existing DateTimeParsers, PathDigestSupport, ValidationRules and JDBC helpers | Investigate duplicate implementations, not just matching literal values |

## Progress

| Phase | Status |
|---|---|
| 1 | Initial evidence recorded; wider inventory pending |
| 2 | Implemented: API ApplicationIdentity, Maven-filtered metadata, Core delegation; obsolete Core metadata loader and bootstrap version removed |
| 3 | Implemented: standard application User-Agent on known request paths, obsolete Ofgem header removed and stale registered headers ignored; shared timeout defaults and canonical HTTP timeout keys implemented; shared GET retry and network diagnostics added |
| 4 | Implemented: active pool defaults shared by bootstrap and runtime; logging/execution defaults reused for seeding; unused legacy DatabasePoolConfig and its tests removed |
| 5 | HTTP timeout keys/types standardised; SQL-backed legacy names converted on read; new registrations canonical; other property categories and optional physical migration pending |
| 6 | In progress: shared network error classification/retries, removal of repeated HTTP status handling and safer partial-file handling; remaining constants audit pending |
| 7 | Pending: clean Maven/Javadoc/documentation acceptance and remaining migration review |

Active timeout values and pool sizes are unchanged. HTTP timeout property names are canonicalised at load and registration boundaries. Explicitly supplied user-agent overrides remain supported by the generic Core HTTP clients; the application defaults use the shared identity. Existing SQL-backed Ofgem endpoint headers are ignored at the request boundary, not deleted from the database. Existing SQL-backed properties remain unchanged; conversion is in memory. Regression tests cover units, aliases, precedence and invalid values. The maintainer verified the preceding implementation batches by compiling and running locally; this batch requires fresh verification. Maven execution and documentation generation have not been verified in this environment.

The unused Phase-1 `ConfigurationLoader` / `StandardConfigurationValidator` path and its associated model and services have been removed. Its separate unprefixed HTTP defaults (30/120 seconds) no longer exist in Java. Existing runtime and plugin configuration are unchanged. The external-file registration tests are retained under a descriptive class name.

Network resilience: configurable retry policy added to Ofgem, OpenMeteo and the two Electric plugins. Generic Core downloader shares the policy. Previous timeout values retained. New tests cover retry bounds, transient and permanent statuses, rate limiting, nested DNS errors, interruption and property overrides. The legacy Jsoup path only receives improved diagnostics. No live provider or Maven acceptance has been performed for this batch.

Property type review: the registration loader now supports its existing DATE, TIME and DATETIME declarations (ISO local values). Packaged electricity and OpenMeteo date ranges declare DATE; electricity API base URLs declare URI; Ofgem working/archive directories declare PATH. Existing STRING declarations still load and retain their typed provider accessors. No persisted value conversion is required. Shared typed local-time/date-time and defaulted path accessors avoid provider-local conversions.

Retry policy refinement: default five retries (six attempts), configurable up to ten retries (eleven attempts). Equal jitter randomises exponential delays; server Retry-After remains a minimum subject to the 30-second cap. Existing explicitly configured attempt limits remain authoritative.

Configuration source cleanup: `ConfigurationPropertyReader` owns Java properties decoding for the three Core file/resource sources. Conflicting case-insensitive keys fail explicitly; identical values remain accepted. Bootstrap file comments no longer hardcode version 4.0.0; the bootstrap loader obtains its version directly from API application identity. Application property lookup uses the same key normalisation.

Filesystem cleanup: API `PluginDirectoryProperty` owns the existing `input.directory`, `working.directory` and `archive.directory` keys. The Octopus configurations no longer declare duplicate constants; Ofgem shares the archive key while retaining its existing download-specific working directory key. Common `FileArchives.moveAll` replaces duplicate Octopus post-commit archive loops, retains replacement and stop-on-failure behaviour, and rejects filenames that can escape the archive directory. No persisted property names or retry settings have changed.


## Phase 6.0 review supplement (10 December 2026)
Baseline 367e96019035017e22206ef9fd1c966d3b4e3561. Prior implementation history retained above; not a new acceptance result.

| ID | Evidence | Ownership / next step |
|---|---|---|
| P6-003 | SourceFileMetadata and ExtractedOctopusAdjustment use identical SHA-256 regex | API pure validation candidate; preserve per-caller semantics |
| P6-006 | InitialisationRequest SQL_IDENTIFIER regex and existing API SqlNames | Compare accepted grammars before reuse; security-sensitive, not approved |
| P6-007 | ApplicationIdentity and ApplicationInfo expose current/version; ADR documents delegation | Retain facade; verify actual metadata in IDE and packaged runs |
| P6-008 | HttpTimeoutProperty, HttpRetryPolicy, PluginDirectoryProperty already exist | Retain canonical keys and provider overrides; audit remaining literals and persisted aliases before proposing changes |
| P6-009 | PaymentMethod, TariffType, WmoWeatherCode in API; OfgemPaymentMethod in provider | Compare mappings and business semantics; no automatic enum replacement |
| P6-010 | Parent and module POM files | Review dependency/plugin management; no version upgrades proposed without evidence |

Full literal/SQL/resource audit remains outstanding. No database key migration, timeout change or global Constants class is proposed.


## Revised Phase 6.1 implementation
API DataValues replaces ValidationRules and PropertyParsers; the checked conversion contract is nested as DataValues.Parser<T>. Generic DataValues.parse translates errors using a caller-supplied exception factory. Core/Common property conversion and Octopus/Ofgem numeric parsing delegate to it. SqlNames remains responsible for SQL quoting. DateTimeParsers remains responsible for ordered multi-format dataset parsing. No default or persisted key changes; P6-008 deferred. Source tests added; Maven and generated documentation verification pending.


## Phase 6.1h consolidation (4.5.0)
Common FileOperations replaces FileArchives and PathDigestSupport; API HttpRequests.applyHeaders replaces Common HttpRequestHeaders; PluginPropertyType owns conversion functions for declared configuration types. SqlNames shares bounded SQL identifier validation while setup preserves its stricter leading-letter policy. No defaults or module edges changed. Verification and generated Javadoc refresh pending.


## Batch 6.6a — Remaining configuration defaults (P6-008)

Maintainer explicitly reopened P6-008 before final acceptance. Reviewed API HttpTimeoutProperty, HttpRetryPolicy, PluginDirectoryProperty; Core HttpDownloadOptions, runtime/bootstrap/pool configuration, ConfigurationCatalogue and ConfigurationEditPolicy; Common PluginPropertyValues; provider configurations and packaged network property definitions. The existing canonical timeout/directory keys are reused by the edit allowlist; retry keys now have a single Java owner in HttpRetryPolicy and are reused by Common parsing and Core editing. The allowlist remains explicit; no new editable or displayable fields. HttpDownloadOptions delegates positive duration validation to DataValues, preserving null-check order and messages. Runtime defaults and bootstrap pool defaults already share their owners; no new global constants class. Packaged plugin definitions remain explicit release catalogue data rather than filtered or dynamically rewritten values. Added regression assertions comparing packaged connect/request/retry defaults to current fallback values and checking runtime logging/execution defaults.

Effective settings unchanged: Core generic download 20/180 seconds, Ofgem 30/120, OpenMeteo 30/60, Electric Demand/Supply 30/180; retry six total attempts, one-second nominal initial delay, ten retries maximum, 30-second delay cap; pool 8/8/1 with 30-second wait; parallel plugins 4 and shutdown 30 seconds; logs directory, 10 MiB limit, ten files, append true. Ofgem download.working-directory remains distinct from Octopus working.directory; required Octopus paths remain required. No persisted key renames, database writes, default changes or new module dependencies. Existing ADR-0070 synchronisation and masking policies unchanged. This is a targeted source/resource audit, not an exhaustive literal scan; full Maven, Javadoc and integration verification pending.
