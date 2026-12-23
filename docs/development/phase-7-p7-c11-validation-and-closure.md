# ADR-0071 — P7-C11: Validation consolidation and Phase 7.11 closure evidence

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Changed Java source version | 4.5.1 |
| Maven artifact baseline | 4.5.0 (unchanged) |
| Implementation | Validation changes committed; documentation reconciliation in progress |
| Acceptance | Local build, complete documentation verification and post-merge end-to-end test outstanding |

## 1. Validation ownership and changes

The owner approved P7-C11 after C10 validation. Review of DataValues,
PluginPropertyValues, PluginPropertyType, application and setup validation,
configuration loading/recovery and provider validators found that earlier
batches had already consolidated most primitives.

DataValues.requireNonBlank rejects null/Unicode-blank text without altering
significant whitespace. DataValues.nonBlankText exposes the original non-blank
value as an Optional. Existing requireTrimmedNonBlank delegates to the new
non-normalising validation. InitialisationRequest uses the same guard for
form labels (then strip) and passwords (no normalisation).
ApplicationPropertyValues uses the same optional blank test while retaining
its own trim and fallback policy and ConfigurationException translation.
PluginDefinitionValidator uses DataValues.requireUnique and Locale.ROOT
for endpoint and credential names, consistent with property loading.
It keeps the plugin-id grammar, version, endpoint/credential cross-reference
and HTML selection rules. Validation order remains per endpoint.

Do not conflate Unicode blankness before trim with trim-then-empty,
strict canonical authenticated backup booleans with permissive configuration
aliases, or absent defaults with required fields. Retain configuration exception
adapters, provider-specific date order, ranges, billing semantics, source cell
and natural key uniqueness, array alignment, SQL identifier policy and
transaction-specific validation. No schema or provider business-rule changes.

New tests cover raw whitespace, Unicode blankness, default policy and
locale-independent endpoint/credential validation. Existing setup tests
exercise significant password whitespace and identifier rules.

## 2. Documentation reconciliation performed

- Source tree inventory: 360 production Java compilation units (including
  package/module descriptors), 134 test compilation units after the new validation and GUI resource tests. All 55 production packages have package-info.java.
  Each descriptor's summary and links were inspected; selected descriptions
  were corrected or expanded for the shared parsing/transport and Octopus
  service boundary. This is a source review, not generated-Javadoc link validation.
- Corrected selected missing constructor and anonymous implementation Javadocs,
  generic parameter descriptions and record component tags, and the property
  reader documentation. Do not infer that every member of every compilation
  unit has been reviewed from these targeted changes.
- Updated the current developer, CSV/Excel/JSON and HTML guides, plugin API
  reference, format references, validation reference, plugin/pipeline and
  Octopus architecture, current JDK prerequisites, attribution and an Octopus
  adjustment sequence diagram source. Historical 4.1 dependency review is
  explicitly marked historical. Preserve historical release records and ADRs.
- Added compiler-based source declaration audit and configurable strict doclint.
  The existing normal Javadoc build defaults are unchanged. Source audit is
  tested on synthetic passing and failing Java fixtures in a JDK 21 environment;
  the actual repository audit requires the local JDK 27 checkout.
- Integrated main's documentation-only ADR-0072 commit into the development
  branch and retained both register and Developer Guide manifest entries.
  No implementation of XML or HTML tables is authorised by this merge.

## 2a. Owner-requested GUI amendment (ADR-0051)

The main toolbar and related menus now place Unregister before Register,
Disable before Enable, and Dry-run before Execute. Main-window accelerators
are Alt+X/S/A/U/R/D/E/Y/P and F1. Alt+A uses the shared bulk-selection
helper via Edit > Select All, is idempotent and follows the header checkbox's
disabled state. They invoke existing menu actions, preserving
confirmation and disablement behaviour. An original blue/white Help icon
replaces the existing PNG. The user guide, GUI architecture, ADR-0051,
built-in help and screenshot plan have been updated. The headless resource
test checks button bindings, tooltips and the PNG; Windows JavaFX keyboard
dispatch and screenshot refresh remain local acceptance gates.

## 3. Pre-merge completion gates

Run in the local repository on the ADR-0071 development branch:

```powershell
git pull --ff-only
mvn -Dquality.failOnViolation=true clean install
java .\scripts\JavaDocumentationAudit.java
mvn -DskipTests -Dopendata.javadoc.doclint=all -Dopendata.javadoc.failOnWarnings=true javadoc:aggregate
. .\scripts\Invoke-Documentation.ps1
Invoke-Documentation -ProjectRoot $PWD -Action All -RenderDiagrams
Invoke-Documentation -ProjectRoot $PWD -Action Test -FailOnWarning
```

The Java audit parses all four main/test trees without dependency resolution,
reports missing or empty comments on explicit named types, methods and
constructors (all visibilities), package/module descriptors and parse errors.
It does not substitute for checking documentation tag completeness, references,
accuracy, field documentation or generated output. Strict aggregate Javadoc
checks production sources with doclint and private visibility; fix every
remaining finding. Review test documentation, code examples and remaining
active documentation sources independently. Regenerate all Javadoc rather than
editing generated files manually. Render all diagrams and inspect the Developer
Guide, Technical User Guide, PDF/HTML/CHM outputs where configured, including
links, figures, table borders, pagination and code examples. Commit only the
appropriate authoritative source and approved generated outputs. Record
commands, tool versions, counts and results in the final evidence record.

The editing environment has JDK 21, no Maven or Windows documentation toolchain
and cannot clone the repository. The GitHub connector allows source-level
review and commits but not a local reactor execution. The complete member audit,
all-document reconciliation, full strict Javadoc generation, visual output
acceptance and Maven checks are not complete. Do not mark these as passed.
Resolve findings before merge; the owner will determine readiness.

## 4. Post-merge end-to-end acceptance (owner)

Use a disposable test database and protected copies of local statement inputs.
Record the exact merged commit and installed artifacts. Back up existing
configuration, AES key and database before any destructive setup.

| Area | Required evidence |
|---|---|
| First-run setup | init=true creates the intended database, login, AES configuration and six disabled registrations; init=false only after success; rerun is safe |
| Registry / configuration | CLI and GUI list/detail/register/enable/disable; configuration edit, synchronise, backup and recovery preserve settings and redact secrets |
| Dry runs | All six providers read/transform; no provider persistence, normal audit writes or archive moves |
| Ofgem | Workbook discovery, cached/evaluated formula policies, price-cap keys, repeat load |
| OpenMeteo | JSON arrays, dates, staging/locks and session cleanup; repeat load |
| Electric Demand / Supply | CKAN discovery, HTTP retry and typed CSV mapping, date/timestamp conversion, repeat load |
| Octopus / Adjustment | Actual PDF record counts/values; separate ledgers and tables; only committed sources archived; repeat load and corrupt-file failure |
| Transactions | Rollback, generated keys, counts, staging cleanup; check actual SQL Server driver/DBCP eviction for unsafe connections |
| Parallel and failure isolation | Multi-plugin run, cancellation, one failed task does not cancel unrelated tasks |
| GUI and packaging | Splash, revised toolbar order and all shortcuts, settings, logs, About, live execution, F1/Help CHM and fallback, Windows distribution; no Common JAR |
| Documentation | Rebuilt manuals/Javadoc and diagrams match the merged architecture and generated outputs are visually accepted |

No release version or tag is changed by this batch. ADR-0071 remains Accepted
with implementation batches complete and documentation/acceptance open.
After all documentation gates pass, merge the approved branch into main,
run the owner's end-to-end acceptance, then record evidence and close ADR-0071.
ADR-0072 remains Proposed and is not commenced until that acceptance.

## Post-merge test ownership correction (4.5.1)

The maintainer requested that Launcher remain an executable startup project.
All sixteen former Launcher test classes were relocated: repository-wide
architecture/Javadoc and generic HTML/HTTP coverage to Core; packaged catalogue,
registration and provider integration coverage to Plugins. Mixed HTTP and JSON
classes were split by responsibility, retaining their test methods. Plugins has
an explicit test-scoped Core dependency and test-scoped POI fixture dependencies;
production dependencies and module descriptors remain unchanged. API retains
its existing unit tests without sibling dependencies. No tests were removed
without replacement. See ADR-0071 and the current dependency rules. Local Maven
verification and end-to-end acceptance remain outstanding.


## 5. ADR-0071 architecture follow-up — 23 December 2026

Owner accepted R71-01 through R71-04 and confirmed P10-U07 otherwise complete.
R71-01 documents the Core legacy DataParser and DataParserFactory compatibility
adapters rather than relocating them; typed provider contracts remain in API.
R71-02–04 extend ModuleBoundariesTest with named utility/adapter/provider
ownership, production package and compilation-unit uniqueness and JDK-only API
dependency checks. Source-level checks use declared POM dependencies and source
filenames; they are not a complete effective-POM or bytecode analysis.
Commits ea77f42, dacfc91 and 38201d20 implement the approved follow-up.
Repository inventory confirms all 20 named source owners, four modules, no
retired Common directory or split production package directories. New JUnit
checks have not been executed here. ARCH-005, ARCH-016, parser package Javadoc
and ADR register reconciled in 452b719, a6cc2b0, db396de and 4012633.
No dependency, schema, production behaviour or main changes.

Combine remaining Phase 7.11 documentation and acceptance with ADR-0075 rather
than duplicate the release review. The strict member audit, generated Javadoc,
manuals and diagrams, local reactor and effective dependency verification,
packaged runtime and post-merge live SQL Server acceptance remain open.
Do not record final completion until the evidence is available.
