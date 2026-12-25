# ADR-0078: Semantic constant consolidation and shared resource ownership

- **Status:** Proposed — implementation deferred pending owner approval
- **Date:** 24 December 2026
- **Target application version:** To be agreed; review baseline 4.6.0
- **Decision owners:** OpenData maintainers
- **Affected modules:** opendata-api, opendata-core, opendata-plugins, opendata-launcher; root build and documentation
- **Related decisions:** ADR-0049 (shared validation and JDBC), ADR-0050 (application metadata and utilities), ADR-0065 (generic functionality), ADR-0069 (metadata, defaults and constants), ADR-0070 (configuration), ADR-0071 (module simplification), ADR-0074 (dependency governance), ADR-0075 (foundation and formatting), ADR-0076 (distribution).
- **Implementation prerequisite:** Complete the current 4.6.0 release acceptance, agree scope and target version, and approve the inventory and individual consolidation proposals before changing production code. No implementation or version bump is authorised by recording this ADR.

## 1. Context and baseline

The owner supplied the consolidated Javadoc Constant Field Values report for
OpenData 4.6.0. It contains identical values, equivalent representations,
and closely related constants across configuration, GUI, logging, database
and plugin packages. The report is a useful seed inventory, not proof that
every equal value should have common ownership. Java compile-time constant
reporting excludes object-valued fields (including Duration, Path, Pattern,
BigDecimal and collections), enum values, and repeated literals in methods.

The source baseline reviewed when preparing this proposal is
`d0d3e47d1a0f51cebe8b087454532acadc2c90e7` on
`feature/4.6.0-adr-0075-foundation`. The supplied Javadoc reflects a local
build and may not exactly match that commit. All candidates require source,
call-site and dependency confirmation before implementation.

ADR-0069 already defines single ownership of identity, metadata, shared
defaults and canonical property keys. ADR-0071 fixes the current four-module
dependency architecture. ADR-0075 has implemented and received owner
acceptance for the duration and formatting facilities below. This ADR
extends those decisions by reviewing residual duplication; it does not
replace them or reopen accepted formatting, numeric, Unicode or logging policy.

### 1.1 Existing duration implementation — retained

Verified in the API foundation package and its module-owned tests:

| Existing component | Implemented contract |
|---|---|
| DurationConstants | ONE_SECOND, TWENTY_SECONDS, THIRTY_SECONDS, ONE_MINUTE, TWO_MINUTES, THREE_MINUTES; fixed immutable intervals, not application policy. |
| DurationFormat | ISO_8601, HH_MM_SS, HH_MM_SS_SSS, DD_HH_MM_SS, COMPACT, SHORT, LONG, TOTAL_SECONDS, TOTAL_MILLISECONDS. |
| DurationFormatter | Existing formatElapsed(Duration) and format(Duration, DurationFormat); established non-negative, null, precision, overflow and locale contracts retained. |
| HttpTimeoutProperty | Canonical connect/request timeout keys and legacy aliases; THIRTY_SECONDS and THREE_MINUTES defaults already reused. |
| DurationConstantsTest / DurationFormatterTest / HttpTimeoutPropertyTest | Existing regression coverage; retain and extend only for newly approved call sites. |

ADR-0075 sections 2.1 and 2.2 are implemented and owner accepted. No new
duration utility, competing formatter or custom pattern API is proposed.
The remaining review is limited to missed fixed-interval call sites,
duplicate presentation code and appropriate use of these APIs. Numeric
seconds used in persisted configuration or public contracts may be
intentional; do not change their representation, units or precedence.

## 2. Decision

- Consolidate by semantic identity, shared ownership and reasons to change,
  not by literal equality. Retain independently meaningful defaults even
  when their current values are identical.
- Prefer an existing domain class, enum, service or immutable value type.
  Introduce narrowly scoped resource/default owners only where justified.
  Do not create a global Constants class or generic numeric aliases.
- Review equivalent operations (including SQL, validation and parsing) as
  operations, not merely strings. Reuse existing services before adding
  new abstractions. Preserve behaviour, error contracts and transaction ownership.
- Minimise visibility: private by default, package-private for local sharing,
  and public only for a justified module contract. Avoid exposing implementation
  details solely to eliminate a duplicate.
- Keep API JDK-only; Core and Plugins depend on API, not on each other.
  Launcher assembles the application. No resurrection of Commons or new
  module/dependency is proposed.
- Preserve Java and Maven baseline, configuration keys/precedence, plugin IDs,
  resource names, database schemas, precision/scale, encoding, rounding,
  timeouts, retry bounds, security/redaction, dry-run and logging behaviour.
  Any intentional contract change requires separate owner approval.
- A physical asset should have one authoritative source where feasible.
  Generated documentation and packages may contain derived copies, but
  source copies must not drift.

## 3. Seed candidate register

These identifiers are stable proposal IDs, not approved implementation
instructions. Priority denotes review value, not authorisation.

| ID | Observed or proposed review | Candidate ownership and validation |
|---|---|---|
| CF-01 | ClasspathConfigurationPropertiesSource and ClasspathPluginRegistry both declare PLUGIN_RESOURCE_PATTERN = config/plugins/%s.properties. | Core configuration resource owner; verify existing helpers, classloader/module lookups and registration behaviour. |
| CF-02 | OpenDataInformationDialogs.SPLASH_IMAGE and OpenDataSplashScreen.SPLASH_RESOURCE identify the same image using relative/absolute paths. | Core GUI resource owner; verify resource lookup, splash, About and stylesheet behaviour. |
| CF-03 | BillingRecordValidation.AMOUNT_PRECISION and OfgemPriceCapLevel.AMOUNT_PRECISION both equal 19. | Compare domain semantics, existing API exact-decimal validation and SQL DDL before sharing a policy. |
| CF-04 | BillingRecordValidation.SCALE and OfgemPriceCapLevel.AMOUNT_SCALE both equal 6. | Confirm which amount, quantity and rate columns actually share a scale contract; keep independent policies if required. |
| CF-05 | Application resource, writable bootstrap path, plugin index filename and classpath index location are related. | Core configuration resource/path owner; preserve distinction between writable filesystem paths and packaged resources. |
| CF-06 | JdbcConfigurationPropertiesSource.DELETE_PLUGIN_SQL and JdbcPluginRegistry.DELETE_PROPERTIES_SQL are equivalent apart from whitespace. | Review shared Core repository operation; preserve caller-owned transactions, parameter binding, exception translation and affected-row semantics. |
| CF-07 | OctopusStatementParser.CHARGE_AMOUNT wraps the monetary token represented by GbpAmount.EXPLICIT_TOKEN. | API GbpAmount token/validation policy; preserve capture groups, boundaries, signs, Unicode, parsing and provider-specific rules; check whether source already composes the constant. |
| CF-08 | OpenDataDialogs.APPLICATION_TITLE and other hardcoded product references. | Reuse existing ApplicationIdentity where appropriate; keep presentation-specific titles, generated Maven metadata and historical release text distinct. |
| CF-09 | Numeric timeout defaults of 30 seconds and other duration literals. | Audit existing DurationConstants/DurationFormatter adoption only; keep distinct policy names, configured/dynamic values and wire formats. |
| CF-10 | Logging defaults, file size/count, directory and filename conventions across runtime configuration, startup and log viewer. | Reuse existing runtime/logging owners; verify actual usages, rotation, fallback, active directory, CLI/GUI parity and persisted defaults. |
| CF-11 | SQL Server product label, driver name and JDBC prefixes. | Review Core SQL Server/configuration ownership; distinguish actual driver/pool URI protocols from display labels; no credentials or full connection URLs in diagnostics. |
| CF-12 | Similar Octopus gas/electricity existence, insert and update statements. | Review existing shared JDBC/upsert mechanics; retain schema-specific SQL, meter identities, column order and binding where distinct; avoid unsafe SQL templating. |
| CF-13 | Duplicate source splash PNG in Core and root Javadoc resources. | Core resource is authoritative; build-derived offline Javadoc copy, no hand-maintained duplicate. See section 5. |
| CF-14 | Repeated resource keys, error strings, enum-like values, fixed intervals and object-valued fields not exposed in Constant Field Values. | Compiler-based inventory and targeted review; preserve protocol, security and domain distinctions. |

Potential existing owners must be inspected before introducing new
classes. Names such as ConfigurationResources or GuiResources are candidates
only, not prescribed designs. Monetary precision is a storage/domain contract,
not automatically a formatting constant in GbpAmount.

### 3.1 Intentional equality and exclusions

- Each Serializable class owns its own serialVersionUID, even when all equal 1L.
- Pool max idle and max total, failure-report depth and other independent
  limits must not be coupled merely because they equal 8.
- AES nonce/key/tag lengths, numeric precision and GUI sizes have unrelated
  responsibilities; no common numeric aliases.
- HTTP retry count and log file count may both be 10 without a shared policy.
- NESO and billing quantity precision may both be 18 but require separate
  contracts unless schema/domain evidence demonstrates common ownership.
- Plugin identifiers, endpoint names, SQL column names and provider rules
  remain local unless demonstrably shared.
- Tests may deliberately repeat independent expected values. Do not weaken
  regression tests by replacing their expectations with the production
  constant under test.
- Compile-time constants in public contracts may be inlined by Java consumers;
  review binary/source compatibility and require a clean reactor rebuild
  when changing their definitions.

## 4. Comprehensive source inventory and approval

Use a reproducible compiler/AST-based inventory (extend the existing
JavaDocumentationAudit approach if appropriate) rather than a text-only
duplicate search. Read all four modules, including test sources, plus
configuration, SQL DDL, resources, build scripts and Maven metadata where
they define overlapping contracts. Exclude generated output, vendored code
and archived snapshots from production duplicate counts; identify tests
separately. Do not emit secret values, credentials, raw connection strings
or sensitive sample payloads into inventory reports.

For each field/literal capture module, source path and line, declaring type,
name, visibility, declared type, expression, normalised value or redacted
fingerprint, callers, semantic role, current owner, potential owner, dependency
impact, persistence/compatibility concerns and test evidence. Classify exact
typed equality, equivalent representations, shared semantics, intentional
coincidence and uncertain findings separately. For SQL consider whitespace,
parameters, schema, operation, ordering, transaction and binding semantics;
for regex compare captures and flags as well as text. No automatic rewrite
based on matching text.

Proposed deliverables under docs/development (names indicative):

- adr-0078-constant-inventory.csv: declarations, object-valued constants,
  repeated literals and reference evidence.
- adr-0078-consolidation-proposals.md: numbered candidates, alternatives,
  preferred owner, before/after behaviour, affected modules/files and tests.
- adr-0078-approval-register.csv: candidate ID, decision (Pending/Approved/
  Rejected/Deferred/Retain), rationale, owner/date, implementation commit,
  verification and closure status.
- adr-0078-validation.md: build, test and end-to-end evidence, exceptions
  and residual inventory.

Present proposals to the owner before refactoring. Rejected, deferred and
intentional duplicates remain recorded; no unauthorised production change.
Approve batches independently and stop for validation between batches.

## 5. Single-source resource management

The Core resource
`opendata-core/src/main/resources/com/towermarsh/opendata/gui/opendata-splash.png`
is the authoritative splash image. The current Javadoc branding commit
introduced an identical source copy at
`src/main/javadoc/resources/opendata-splash.png`. Both reference the same
Git blob at the review baseline. Replace the second maintained copy with
an automated build-time copy into a generated Javadoc resource location.

Investigate both direct `javadoc:aggregate` invocation and Maven site
reporting; do not assume a lifecycle-bound copy runs when an individual
goal is invoked directly. Select and document a reliable mechanism using
existing Maven facilities where practical. Preserve offline/relocatable
HTML, the overview's simplified title and package groups, and all current
GUI/package resource paths. Do not use external image URLs or fragile
relative links into the source tree from generated output. Verify resource
presence and byte/hash equality for both aggregate routes, clean and repeat
builds, and after moving the generated documentation directory. Remove
the redundant tracked copy only after demonstrating replacement works.
Check other shared assets only where single ownership has real value.

## 6. Implementation plan

| Phase | Scope and deliverable | Gate |
|---|---|---|
| P1 — inventory | Establish accepted post-4.6.0 baseline; inventory Java constants and repeated literals, resources, defaults, SQL and existing helpers across modules. | Reproducible inventory with scope/exclusions and source evidence. |
| P2 — analysis | Classify duplicates, compare semantics, check dependency graph and schema/regex/SQL behaviour; identify existing owners and alternatives. | Numbered proposal register and retained-duplicate rationale. |
| P3 — approval | Owner approves, rejects or defers individual candidates and target release; agree branch and batch order. | Explicit authorisation; no production changes before this gate. |
| P4 — API and domain | Approved shared metadata, monetary/validation or portable contracts; reuse existing duration/numeric/text utilities. | API module tests, compatibility review and Javadoc. |
| P5 — Core | Approved configuration resources, GUI resources, logging defaults, SQL Server labels and repository operation reuse. | Core tests, CLI/GUI, bootstrap/registration and transaction regression checks. |
| P6 — Plugins | Approved provider-local and cross-provider validation, regex and JDBC reuse without schema/behaviour changes. | Plugin-owned tests, fixture comparison and exact-data validation. |
| P7 — Build resources and residual adoption | Single authoritative splash asset, both aggregate Javadoc routes, remaining approved duration/helper adoption and launcher/build metadata checks. | Clean/repeated build, offline docs and image hash checks; no new formatting implementation. |
| P8 — Governance | Introduce focused checks for specific approved invariants, document justified exceptions; avoid blanket duplicate-value bans. | No false positives from independent defaults, tests or generated files. |
| P9 — Finalisation | Full source/Javadoc/package-info/manual updates, residual inventory, release evidence and owner end-to-end acceptance. | All approved proposals verified, clean reactor and explicit merge approval. |

Each implementation batch uses the agreed target version for new/changed
Java metadata and retains historical since tags. No independent version bump
per batch. Work on a dedicated branch based on the accepted release; do not
merge automatically. Commit inventory, proposal, implementation and
validation evidence in reviewable increments.

## 7. Alternatives considered

### One global constants class

Rejected: couples unrelated domains, expands visibility and encourages
mechanical replacement of equal literals.

### Automatic replacement of duplicate values

Rejected: equal values can change independently; SQL, regex and resource
representations require semantic checks. Automated discovery is useful,
automatic refactoring without owner review is not.

### Reimplement duration and formatting utilities

Rejected: ADR-0075 has already delivered the relevant APIs and tests.
Reuse their existing contracts; review residual adoption only.

### Keep all existing definitions and duplicate assets

Valid for independent values and justified local ownership. Not preferred
for proven shared policy or duplicate source assets where drift creates risk.

## 8. Consequences and acceptance

### Positive

- Clear ownership, fewer conflicting definitions and reduced drift.
- Existing foundation utilities are reused rather than duplicated.
- Module dependency direction and domain ownership remain explicit.
- Reproducible offline documentation uses one authoritative branding asset.
- A recorded review/approval process makes intentional duplicates visible.

### Negative or limiting

- Source inventory and semantic review require effort; similar-looking
  SQL or numeric policies may remain separate.
- Cross-package sharing can widen API surface and introduce coupling;
  proposals must justify that trade-off.
- Build resource handling must work for direct Maven goals as well as
  lifecycle execution.
- Existing public constant inlining and configuration compatibility
  require careful clean-build testing.

### Acceptance criteria

- Every approved candidate has an owner, evidence, rationale, implementation
  commit and passing regression tests; rejected/deferred cases are recorded.
- No unapproved schema, stored data, configuration, precision/rounding,
  timeout, logging, encoding, security or behaviour changes.
- Existing four-module dependency graph, API JDK-only boundary, and
  module-owned tests remain intact; no new dependency without approval.
- Full reactor verification, Checkstyle, SpotBugs, dependency checks and
  strict aggregated Javadoc succeed with the approved build JDK.
- Update all affected class, field, method and package-info Javadoc,
  technical/developer/administrator/end-user documentation where relevant,
  resource instructions and architecture references. Historical evidence
  remains historical.
- Direct aggregate and site Javadoc show the logo offline, retain title,
  module descriptions and groups, and match the Core asset.
- Verify CLI, GUI About/splash, configuration registration/setup, logs,
  normal/dry-run ETL for affected providers and packaged Windows application.
  Compare results to the accepted baseline; obtain explicit owner acceptance
  before merge or release.

## 9. Current delivery state

Proposal recorded only. The Javadoc constant report and selected source
baseline were reviewed to seed the candidate register, not to complete P1.
ADR-0075 duration constants and formatting are implemented; remaining
release acceptance stays with ADR-0075. This record does not alter the
status of ADR-0069 or ADR-0075. No Java, SQL, runtime configuration,
generated documentation, branding asset or Maven version changes are made
by this proposal. Target version, implementation branch and candidate
approvals remain open until the current release testing is complete.
