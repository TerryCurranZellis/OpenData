# ADR-0074 — Phase 5: Simplification of Module POMs

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Validated; Phase 6 approved |
| Starting commit | `2d6c45ff182dceed7c78551a75ee7f57a046a364` |
| Baseline | Phase 4 validated, 502 passing tests, 52 unique selected coordinates, zero dependency conflicts |
| Maven coordinates | 4.5.0 |
| Compiler target | Java 24 |
| Build JDK | 27 |
| Provisional minimum runtime | Java 25 |

## 1. Scope

Review all four child POMs and remove only redundant declarations.
Phases 2–4 already eliminated all local library and build plugin
version declarations. The parent remains the sole source of the 39
explicit version properties, 29 managed dependency coordinates and 20
managed build plugins. No parent POM changes are necessary in Phase 5.

## 2. Standard lifecycle simplification

The supplied Phase 4 effective POMs show the following lifecycle
bindings in all four JAR modules, including Launcher where Resources
and Surefire were already implicit:

| Plugin | Version | Lifecycle execution IDs |
|---|---|---|
| Resources | 3.5.0 | default-resources, default-testResources |
| Compiler | 3.16.0 | default-compile, default-testCompile |
| Surefire | 3.6.1 | default-test |

All three plugins have parent-managed configuration and are bound by
the standard Maven JAR lifecycle. Remove their empty explicit child
declarations where present. Do not remove any module-local plugin
configuration. Maven lifecycle binding and parent pluginManagement
supply the effective versions and settings; verify this with the new
effective POMs and build logs. A comment in each child POM records
the inheritance convention.

| Module | Explicit plugins before | Removed | Explicit plugins after |
|---|---:|---:|---:|
| opendata-api | 10 | 3 | 7 |
| opendata-core | 11 | 3 | 8 |
| opendata-plugins | 10 | 3 | 7 |
| opendata-launcher | 5 | 1 | 4 |
| Total | 36 | 10 | 26 |

The declaration counts are not counts of effective active plugins.
The standard lifecycle executions must remain active.

## 3. Retained configuration and dependency boundaries

- All 33 direct dependencies and their scopes, declaration order,
  coordinates and parent relationships remain unchanged.
- API retains resource filtering for application-metadata.properties
  and its test engine and dependency-analysis settings.
- Core retains JavaFX execution configuration, runtime dependency
  analysis exceptions, Mockito agent and output timestamp.
- Plugins retains the Core test-only dependency, POI test fixtures,
  Mockito agent and provider-specific analysis exceptions.
- Launcher retains only Core compile and Plugins runtime dependencies,
  Exec runtime configuration and its quality verification activation.
  No test code or JUnit dependency is introduced.
- Retain JAR manifest configuration in API, Core and Plugins.
- Retain explicit Enforcer, Checkstyle, SpotBugs, JaCoCo, dependency
  analysis and Javadoc activation wherever previously declared; they
  are not redundant standard JAR lifecycle bindings. JavaFX and Exec
  remain explicitly activated in their owning modules.
- Retain explicit parent coordinates, relativePath, JAR packaging and
  full group IDs for clarity. Do not change project metadata or
  consolidate dependencies merely to reduce XML line count.

## 4. Static verification

All four child POMs retain exactly one version element, the parent
coordinate 4.5.0. A guarded transformation removed exactly ten
unconfigured plugin blocks and added only explanatory comments.
The dependency and metadata sections were verified identical to the
Phase 4 source. All remaining plugin blocks and build resources are
unchanged. Parent POM and Java sources are untouched.

No build or runtime execution has been performed for this new
revision by the reviewer.

## 5. Local acceptance

Run in the same NetBeans Maven / JDK 27 environment:

```powershell
git pull --ff-only origin main
.\scripts\Export-DependencyAudit.ps1
```

Expect 502 tests passed, zero failures or quality findings, unchanged
52 selected dependency coordinates, identical dependency trees and
runtime lists, zero omitted-for-conflict paths. The effective POM
ordering may differ; compare plugin coordinates, versions, execution
IDs, phases, goals and configurations rather than raw XML ordering.
Ensure that Resources, Compiler and Surefire still execute with
their managed versions and that API metadata filtering, Mockito
startup agents and existing verification gates remain active.

## 6. Local validation — 20 December 2026

Owner-supplied dependency-audit(4).zip identifies commit
`0d2a760f48ad82ed279082f5ba0100de9a504bf1`, a clean working tree, Windows 11 AMD64,
NetBeans Maven 3.9.16, Oracle JDK 27.0.1.0.3 and SkipInstall=False.
The strict clean install reported BUILD SUCCESS in 2 minutes 2 seconds.
All 20 audit reports also succeeded.

API 83, Core 318 and Plugins 101 tests passed (502 total), with zero
failures, errors or skipped tests. All four modules reported zero
Checkstyle violations and SpotBugs findings. All three dependency
analysis checks found no problems. Direct archive comparison shows
all five dependency trees and runtime lists are byte-identical to
Phase 4, including zero omitted-for-conflict lines and the same 52
selected coordinates. Parsed XML comparison, keyed by plugin group
and artifact, confirms identical active build, reporting and
pluginManagement entries, including all configuration and executions.
The standard lifecycle is preserved. Owner authorised Phase 6.

## 7. Acceptance

- [x] Phase 4 audit validated.
- [x] No child dependency or build plugin version overrides.
- [x] All four child POMs reviewed and safely simplified at declaration level.
- [x] Module boundaries and local configuration preserved.
- [x] Strict build and effective POM comparison passed.
- [x] Owner approved proceeding with Phase 6 after successful validation.

Phase 6 will add Enforcer dependencyConvergence and
requireUpperBoundDeps rules and structural POM regression tests.
Java 25 runtime validation, SQL Server JDBC preview governance and
the Commons Math automatic-module warning remain open.
