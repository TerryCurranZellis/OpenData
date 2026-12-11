# ADR-0069: Centralised application metadata, configuration defaults and shared constants

- **Status:** Accepted; implementation complete, release acceptance pending
- **Date:** 8 December 2026
- **Target application version:** 4.5.0
- **Decision owners:** OpenData maintainers

## Context

HTTP requests currently advertise several obsolete OpenData versions and different repository URLs. Application metadata, pool defaults and configuration fallbacks are repeated across modules. Plugin timeout keys and types are inconsistent. These values can drift independently. ADR-0050 establishes application metadata; ADR-0065 addresses shared functionality. This decision extends both without changing the module dependency rules.

## Decision

- API owns immutable application identity accessible to Core, Common and Plugins. Maven supplies the running release version through filtered metadata, with manifest support and an explicit development fallback. Core retains its presentation-oriented ApplicationInfo facade.
- Generate the standard HTTP User-Agent from application identity. Apply it to all application-owned HTTP requests, including discovery and resource downloads. Replace obsolete registered User-Agent headers case-insensitively; preserve unrelated headers. Do not send credentials or host-specific data in the identity.
- Define each shared default at its owning boundary once. Distinguish framework defaults from intentional provider overrides. Keep operational settings configurable through existing configuration sources; do not add environment-variable or JVM-property configuration paths.
- Standardise equivalent plugin property keys and types (in particular HTTP timeouts as Duration). Before renaming persisted keys, define deterministic precedence and a tested migration preserving existing user values and units. Do not silently change operational behaviour.
- Keep provider-specific endpoints, dataset IDs, source formats, table names and business rules local. Use enums for finite classifications where meaningful; do not create a global Constants class or replace every literal mechanically.
- Preserve API/Common/Core/Plugins dependency boundaries and the shared electric and octopus.common package hierarchies. Do not add Core dependencies to Common or Plugins.
- Update Javadoc, package inventories, relevant documentation, templates and regression tests for each phase. New or materially changed APIs use version 4.5.0 metadata.

## Implementation plan

| Phase | Scope |
|---|---|
| 1 | Inventory confirmed duplicates and candidates; establish ownership |
| 2 | Maven-derived application identity and Core presentation delegation |
| 3 | Uniform HTTP User-Agent, request headers and defaults |
| 4 | Single ownership of runtime configuration and database pool defaults |
| 5 | Canonical plugin configuration keys and types, with migration |
| 6 | Review remaining literals, enums, logging, file/date utilities and build metadata |
| 7 | Migration, documentation, full build and regression acceptance |

See [shared values inventory](../development/shared-values-inventory-4.5.0.md) for evidence and progress. The project version is not independently bumped by individual implementation phases.

## Consequences and acceptance

All clients use one running application identity. Changes to registered configuration require explicit compatibility decisions. Tests must exercise IDE/classpath and packaged metadata, case-insensitive header replacement, preservation of other headers, bootstrap/runtime default parity and migration precedence. A clean Maven verification and documentation/Javadoc generation are required before merging. Historical release documentation remains historical.

## HTTP timeout implementation

Phase 3/5 uses API `HttpTimeoutProperty` and the canonical `http.connect-timeout` / `http.request-timeout` DURATION keys. Legacy keys are converted when read, with caller overrides taking precedence across aliases. New registrations persist canonical timeout groups; existing SQL rows are not rewritten. The existing provider and Core timeout values remain unchanged. See the [download reference](../reference/download-and-discovery-reference.md) for precedence and migration precautions.

## Network resilience implementation

Use shared JDK-only API `HttpRequests` and `HttpRetryPolicy` to retain module boundaries. Retry idempotent GET requests only, with configurable bounded attempts (five retries by default, maximum ten) and randomised exponential delay (equal jitter), respecting bounded Retry-After as a minimum. Classify nested DNS/proxy resolution, connection, timeout and TLS failures, preserving causes and interruption. Never retry provider parsing, database operations or local file writes. Streaming transfer failure is not resumed or retried after a successful response has been returned. Existing plugin registrations use defaults; no database migration is required. See the download reference for exact policy and limitations.

## Removal of superseded configuration path

The Phase-1 configuration service, loader, validator and associated records/enums have no active production callers. Remove the redundant stack, including its separate HTTP, working directory and batch defaults, and the obsolete Core module export. Retain external definition tests and active runtime, bootstrap, registration and provider validation. ADR-0021 remains historical evidence of the original design.

Core bootstrap, packaged and external properties sources share `ConfigurationPropertyReader`. Conflicting keys that normalise to the same name are rejected rather than resolved arbitrarily. Identical aliases remain valid; no configured value is echoed in conflict diagnostics. Existing valid values and storage formats are unchanged.

Use `PluginDirectoryProperty` for shared existing filesystem keys and Common `FileOperations` for post-commit source moves. Preserve the providers' separate archive policies: Octopus moves committed PDFs, while Ofgem copies a workbook into a date-specific archive. Dry-run and incomplete-load guards remain in the providers. Archive filenames must be single filename components.

## Follow-on configuration management

[ADR-0070](ADR-0070-versioned-configuration-catalogue-synchronisation-and-backup.md) records the proposed default catalogue, additive synchronisation, versioned migrations, backup/restore and replacement of the existing read-only Settings view. The follow-on design does not change the current runtime or registration behaviour until implemented.


## Batch 6.6a — Remaining configuration defaults (P6-008)

Maintainer explicitly reopened P6-008 before final acceptance. Reviewed API HttpTimeoutProperty, HttpRetryPolicy, PluginDirectoryProperty; Core HttpDownloadOptions, runtime/bootstrap/pool configuration, ConfigurationCatalogue and ConfigurationEditPolicy; Common PluginPropertyValues; provider configurations and packaged network property definitions. The existing canonical timeout/directory keys are reused by the edit allowlist; retry keys now have a single Java owner in HttpRetryPolicy and are reused by Common parsing and Core editing. The allowlist remains explicit; no new editable or displayable fields. HttpDownloadOptions delegates positive duration validation to DataValues, preserving null-check order and messages. Runtime defaults and bootstrap pool defaults already share their owners; no new global constants class. Packaged plugin definitions remain explicit release catalogue data rather than filtered or dynamically rewritten values. Added regression assertions comparing packaged connect/request/retry defaults to current fallback values and checking runtime logging/execution defaults.

Effective settings unchanged: Core generic download 20/180 seconds, Ofgem 30/120, OpenMeteo 30/60, Electric Demand/Supply 30/180; retry six total attempts, one-second nominal initial delay, ten retries maximum, 30-second delay cap; pool 8/8/1 with 30-second wait; parallel plugins 4 and shutdown 30 seconds; logs directory, 10 MiB limit, ten files, append true. Ofgem download.working-directory remains distinct from Octopus working.directory; required Octopus paths remain required. No persisted key renames, database writes, default changes or new module dependencies. Existing ADR-0070 synchronisation and masking policies unchanged. This is a targeted source/resource audit, not an exhaustive literal scan; full Maven, Javadoc and integration verification pending.

## Release 4.5.0
Phase 6 proposals addressed, including reopened P6-008. Version coordinates and documentation metadata aligned; release gate remains open until strict build, generated documentation and live verification evidence is retained.
