# ADR-0074 — Phase 2: Centralised Version Properties

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Validated; Phase 3 approved |
| Baseline commit | `2095ae3043dd6103116062198bcbd6b00ca0f986` |
| Maven coordinates | 4.5.0 |
| Compiler release | 24 |
| Complete Maven build | JDK 27 |
| Provisional minimum application runtime | Java 25 |

## 1. Scope and decision

The owner approved proceeding with Phase 2 after the Phase 1 baseline of
502 passing tests. Centralise literal third-party library and Maven plugin
version values without changing selected versions, dependency coordinates,
scopes, exclusions, classifiers, plugin executions, configurations, internal
module dependencies or project coordinates. Preserve Java 24 compiler
release, JDK 27 build floor and the JavaFX-derived provisional Java 25
runtime requirement.

## 2. Parent version catalogue

All 30 explicitly declared external library and build tool version
properties are now in the parent (including 13 newly introduced
properties). Existing property names used by the parent are preserved.
New property names follow the approved Phase 1 mapping. Related components
share versions only where they already had identical versions.

| Category | Property | Version |
|---|---|---|
| JavaFX | `javafx.version` | 27.0.1.1 |
| Apache Commons | `commons-cli.version` | 1.11.0 |
| Apache Commons | `commons-codec.version` | 1.23.0 |
| Apache Commons | `commons-csv.version` | 1.14.1 |
| Apache Commons | `commons-dbcp2.version` | 2.14.0 |
| Apache Commons | `commons-io.version` | 2.22.0 |
| Apache Commons | `commons-pool2.version` | 2.13.1 |
| Document, HTML and JSON processing | `jackson.version` | 2.23.0 |
| Document, HTML and JSON processing | `jackson-annotations.version` | 2.23 |
| Document, HTML and JSON processing | `jsoup.version` | 1.24.1 |
| Document, HTML and JSON processing | `pdfbox.version` | 3.0.8 |
| Document, HTML and JSON processing | `poi.version` | 6.0.0 |
| Database and logging | `mssql-jdbc.version` | 14.1.0.jre11-preview |
| Database and logging | `log4j.version` | 2.26.1 |
| Testing and code quality | `junit.version` | 6.1.3 |
| Testing and code quality | `mockito.version` | 5.25.0 |
| Testing and code quality | `spotbugs-annotations.version` | 4.10.5 |
| Testing and code quality | `checkstyle.version` | 10.26.1 |
| Maven build and reporting plugins | `maven.resources.plugin.version` | 3.5.0 |
| Maven build and reporting plugins | `maven.jar.plugin.version` | 3.5.1 |
| Maven build and reporting plugins | `maven.compiler.plugin.version` | 3.16.0 |
| Maven build and reporting plugins | `maven.surefire.plugin.version` | 3.6.1 |
| Maven build and reporting plugins | `maven.checkstyle.plugin.version` | 3.6.0 |
| Maven build and reporting plugins | `spotbugs.plugin.version` | 4.10.5.0 |
| Maven build and reporting plugins | `javadoc.plugin.version` | 3.12.0 |
| Maven build and reporting plugins | `maven.enforcer.plugin.version` | 3.7.0 |
| Maven build and reporting plugins | `jacoco.plugin.version` | 0.8.16 |
| Maven build and reporting plugins | `dependency.plugin.version` | 3.11.0 |
| Maven build and reporting plugins | `javafx-maven-plugin.version` | 0.0.8 |
| Maven build and reporting plugins | `exec-maven-plugin.version` | 3.8.0 |

Jackson annotations retain the distinct 2.23 version; Jackson Core and
Databind retain 2.23.0. The Checkstyle engine and its Maven plugin, and
SpotBugs annotations and its Maven plugin, keep separate version properties.

## 3. Module changes

- Parent: group version properties, replace literal managed library versions
  with references, retain all other settings.
- Core: remove six child version properties; replace five local version
  declarations with inherited property references. JavaFX controls and FXML
  already reference the inherited javafx.version property.
- Launcher: reference the inherited exec-maven-plugin.version.
- API and Plugins: unchanged.

Removed Core properties: javafx.version (moved to parent),
commons.csv.version (redundant), commons.cli.version (replaced by parent
commons-cli.version), commons.dbcp.version (replaced by parent
commons-dbcp2.version), commons.dbcp2.version (duplicate), and
pmd.plugin.version (unused in tracked POMs; repository code search found
only its declaration and historical inventory documentation).
Preserve the Mockito agent settings and output timestamp.

At this phase explicit child version references are intentional for
dependencies and plugins not yet in parent management. Phases 3–5 will
complete dependencyManagement and pluginManagement and remove the child
references. Parent/project coordinates are not library version overrides.
Do not pin lifecycle defaults, additional transitives or import BOMs in
Phase 2; Phase 3/4 will evaluate these using the baseline.

## 4. Verification

A static comparison of all five POMs after removing the property blocks and
substituting inherited/local properties into every version element produced
identical remaining POM text before and after the change. Every grouped
version property has a reference; no child version property remains.
No Java source code, dependency graph declarations, scopes, project
version, compiler target, or build plugin executions were changed.

This is not a Maven resolution or execution test. On the same Windows /
NetBeans Maven / JDK 27 environment as Phase 1, run:

```powershell
git pull --ff-only origin main
.\scripts\Export-DependencyAudit.ps1
```

Compare the new effective POM versions and selected dependency coordinates,
scopes and classifiers against the [Phase 1 resolved baseline CSV](adr-0074-phase-1-resolved-baseline.csv).
Expect 502 passing tests, unchanged 52 selected coordinates across the four
modules, no Checkstyle or SpotBugs violations and unchanged selected
artifact versions. The two existing omitted conflict paths (Commons Pool2
and Commons Logging) are deliberately not fixed until Phase 3.
Preserve the previous audit outside target before rerunning if needed,
because clean install deletes target.

## 5. Local validation — 20 December 2026

The owner supplied the complete post-Phase-2 dependency audit archive.
Its environment report identifies commit `735bd232fa63afcabaa3ab5a52f34b32b164e375`, a clean working
tree, Maven 3.9.16 (NetBeans bundled), Oracle JDK 27.0.1.0.3, Windows 11
AMD64 and SkipInstall=False. The full strict clean install finished with
BUILD SUCCESS in 2 minutes 9 seconds. All 20 report invocations succeeded.

| Module | Tests | Failures/errors/skipped | Selected dependency coordinates | Runtime coordinates |
|---|---:|---:|---:|---:|
| Parent | 0 | 0 | 0 | 0 |
| API | 83 | 0 | 7 | 0 |
| Core | 318 | 0 | 50 | 37 |
| Plugins | 101 | 0 | 48 | 2 |
| Launcher | 0 | 0 | 39 | 39 |
| Total | 502 | 0 | 52 unique across modules | — |

All four Checkstyle checks and SpotBugs checks report zero findings;
all three dependency analysis checks report no dependency problems.
Direct comparison of both owner-provided audit archives confirms that
all five verbose dependency trees and all five runtime dependency lists
are identical. Effective POM build/pluginManagement/reporting plugin
coordinates and versions are unchanged in each project. The five
build-plugin resolution reports differ only in elapsed time and completion
timestamps. Thus there are no selected dependency additions, removals,
version, scope or classifier changes. The Phase 1 resolved baseline CSV
remains applicable.

The existing omitted conflict paths for Commons Pool2 (2.13.0 versus
2.13.1) and Commons Logging (1.3.5 versus 1.4.0) are unchanged in Core,
Plugins tests and Launcher. Phase 3 will manage the already-selected
versions, not upgrade them. The existing Commons Math filename-based
automatic-module warning and Mockito JVM class-sharing warnings remain.
These did not fail the build. The SQL Server JDBC preview governance
review and minimum Java 25 runtime acceptance remain outstanding.
No raw environment logs or personal filesystem paths are committed.

## 6. Acceptance

- [x] All explicit library/tool version values owned by root properties.
- [x] Redundant/unused child version properties reviewed and removed.
- [x] Static version and non-property POM equivalence verified.
- [x] Strict JDK 27 Maven build and dependency graph comparison passed; 502 tests, zero quality findings, identical resolved dependency and runtime graphs.
- [x] Owner approved proceeding with Phase 3 on 20 December 2026. See [Phase 3 record](adr-0074-phase-3-dependency-management.md).

No production Java change, library upgrade, new dependency, release
increment or runtime acceptance claim is made.
