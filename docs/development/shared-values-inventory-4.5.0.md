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

Phase 1: initial evidence recorded. Further inventory and tests remain necessary. Phase 2 onward: implementation in progress on the refactoring branch. Do not migrate database property names until a compatibility design and regression tests exist.
