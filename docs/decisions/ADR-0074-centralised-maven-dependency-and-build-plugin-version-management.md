# ADR-0074: Centralised Maven Dependency and Build Plugin Version Management

| Attribute | Value |
|---|---|
| Status | Completed — implementation closed 20 December 2026; release acceptance tracked separately |
| Date | 2026-12-20 |
| Project | OpenData |
| Baseline | Maven coordinates 4.5.0; maintenance 4.5.1 |
| Decision owners | OpenData maintainers |

## 1. Context

The four-module reactor already inherits dependencyManagement and
pluginManagement from the parent POM, but several versions are declared in
child POMs. Duplicate properties and transitive mediation can cause drift,
as previously observed with Commons IO and Codec. Future plugins under
ADR-0072 and ADR-0073 reinforce the need for consistent dependency governance.

## 2. Decision

Use root pom.xml as the authoritative source of approved third-party library
and Maven build/reporting plugin versions. Centralise version properties
with consistent names; use one property per compatible family or independently
versioned artifact. Reference them in dependencyManagement, pluginManagement
and reporting declarations. Include approved transitive pins and tools invoked
by scripts and CI. Plugin dependencies have separate resolution graphs; manage
explicit overrides in the relevant parent plugin, not application
dependencyManagement.

Child POMs declare only required dependencies and activate relevant inherited
plugins. Preserve scopes, optionality, exclusions, classifiers, configuration
and reactor coordinates. Parent coordinates are not third-party version
overrides. Do not add all libraries to ordinary parent dependencies or
activate every build plugin in all modules.

Consider Jackson, JUnit, Mockito and Log4j BOMs only after comparing actual
baseline and candidate graphs. Independently versioned artifacts may require
different version strings (Jackson annotations versus core/databind). Preserve
JavaFX native/platform classifiers. Do not pin every transitive artifact
indiscriminately. No library upgrade, new dependency or BOM-induced resolved
version change is authorised by centralisation alone.

## 3. Java requirements

Retain the Java 24 source/bytecode baseline (maven.compiler.release=24)
and use JDK 27 for the actual complete Maven build, retaining the existing
Enforcer JDK 27 build floor. Compiler target, build JDK and runtime minimum
are distinct.

The minimum supported complete application runtime follows JavaFX or any
other production dependency requiring a higher Java version, with Java 24
as the lower bound. JavaFX 27.0.1.1 requires JDK 25 or newer, as JavaFX 27
is compiled with release 25. Therefore the current project runtime minimum
is Java 25, subject to confirming that no other production dependency
requires more. This is a requirement, not evidence of successful Java 25
runtime acceptance.

Verify CLI and GUI separately on the minimum runtime and JDK 27; shared
Core/JPMS resolution can require JavaFX even for CLI. Reassess the minimum
when JavaFX or another production library changes. Update runtime metadata,
installation guidance, packaging checks and current documentation in the
implementation phases, distinguishing historical Java 24 source statements
from current runtime requirements. Do not raise the compiler release or
change JavaFX version merely to express the runtime minimum.

Upstream evidence (20 December 2026):
- [JavaFX 27 highlights](https://openjfx.io/highlights/27/)
- [OpenJFX getting started](https://openjfx.io/openjfx-docs/)

## 4. Boundaries and governance

API remains independent and JDK-only in production. Core depends on API,
not Plugins or Launcher. Plugins may use Core solely in test scope under
ADR-0071. Launcher owns runtime assembly and no tests. No production JPMS
dependency changes or Common module are authorised.

Capture baseline and candidate effective POMs, verbose dependency trees,
runtime artifact lists and build-plugin resolution evidence on the same
revision, Maven version, JDK and platform. Compare versions, scopes,
classifiers and omitted conflict paths, including Windows and CI differences.

Introduce Maven Enforcer dependencyConvergence and requireUpperBoundDeps
after analysing existing conflicts; neither alone guarantees cross-module
consistency or covers build-plugin graphs. Add a structural POM regression
test. Explicitly justify exceptions; do not disable existing quality gates.
Use exact approved versions, not dynamic dependency ranges or snapshots
(JDK/Maven compatibility ranges are distinct). The SQL Server JDBC preview
dependency requires release governance review; do not replace it silently.
Review security, upstream requirements, licences and notices before any
resolved dependency change. Keep ordinary upgrades separate.

## 5. Implementation phases

| Phase | Work | Acceptance gate |
|---|---|---|
| 1 | Inventory direct, managed and transitive dependencies and build tooling | Static inventory plus effective POMs, verbose trees, runtime lists, plugin resolution and conflict review |
| 2 | Consolidate root version properties | One owner per active version; duplicate/unused properties reviewed |
| 3 | Complete dependencyManagement; assess BOMs and transitive alignment | Compare resolved baseline/candidate graphs; preserve scopes and classifiers |
| 4 | Complete pluginManagement and reporting/tool pins | Preserve versions and executions |
| 5 | Simplify four child POMs | No local third-party version overrides; unchanged boundaries |
| 6 | Add Enforcer and structural regression checks | Convergence and upper-bound checks pass or justified exceptions approved |
| 7 | Full reactor, runtime, CI, packaging and docs validation | Strict build, CLI/GUI at minimum JDK and JDK 27, provider tests, Javadoc, Windows packaging and owner acceptance |

Phases 2–5 may be atomic where necessary to keep POMs resolvable. Review the
Phase 1 resolved baseline before proceeding. No release increment is selected
here; use the current 4.5.1 Java source documentation convention.

## 6. Alternatives and consequences

Module-local versions perpetuate drift; declaring all libraries as parent
dependencies changes classpaths; blindly importing BOMs or pinning all
transitives may change compatibility. Central management simplifies
maintenance but requires resolved evidence and runtime testing.

## 7. Closure and residual release gates

The owner requested completion and closure on 20 December 2026. Phases
1–6 are validated by the supplied Windows audits; Phase 7 repository
review, requirement metadata, packaging prerequisite and documentation
updates are complete. The dependency-management decision is implemented:
39 external version properties, 29 managed dependency coordinates,
20 managed Maven plugins, no child version overrides, 52 selected
coordinates and 506 passing tests in the validated Phase 6 Windows
baseline. Both dependency rules passed in all four modules. The Phase 6
Linux CI build and Javadoc generation and documentation validation also
passed.

Closure is an implementation decision, not an approval of a binary
release. Retain the exact audited dependency versions. The new Phase 7
metadata/packaging changes require a final local build and package check;
minimum Java 25 runtime acceptance, live SQL Server/provider and GUI
testing, Windows packaging/manual generation, and preview JDBC release
approval remain in the final release checklist. No release waiver is
granted by this closure. See the Phase 7 closure record for evidence and
commands.

## 8. Related records

- [ADR-0018 — Specialist libraries](ADR-0018-minimal-dependencies-standard-java-first.md)
- [ADR-0060 — Module-local verification](ADR-0060-module-local-build-verification.md)
- [ADR-0071 — Module simplification](ADR-0071-module-simplification-and-generic-framework-services.md)
- [Phase 1 inventory](../development/adr-0074-phase-1-dependency-inventory.md)
- [Phase 2 version properties](../development/adr-0074-phase-2-version-properties.md)
- [Phase 3 dependency management](../development/adr-0074-phase-3-dependency-management.md)
- [Phase 4 build plugin management](../development/adr-0074-phase-4-build-plugin-management.md)
- [Phase 5 module POM simplification](../development/adr-0074-phase-5-module-pom-simplification.md)
- [Phase 6 dependency enforcement](../development/adr-0074-phase-6-dependency-enforcement.md)
- [Phase 7 implementation closure](../development/adr-0074-phase-7-closure.md)
- [Final release checklist](../release/Final-Release-Checklist.md)
- [Dependency management](../development/dependency-management.md)
- [Dependency and attribution management](../governance/dependency-and-attribution-management.md)
