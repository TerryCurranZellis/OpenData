# ADR-0074 — Phase 6: Automated Dependency Enforcement

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Validated; Phase 7 approved and implementation closed |
| Starting commit | `0d2a760f48ad82ed279082f5ba0100de9a504bf1` |
| Baseline | Phase 5 validated: 502 tests, 52 selected coordinates, zero conflicts |
| Maven coordinates | 4.5.0 |
| Compiler target | Java 24 |
| Complete build | JDK 27 |
| Provisional minimum application runtime | Java 25 |

## 1. Scope

Add automated guards without changing dependency versions, scopes,
management entries, project coordinates, production Java or module
boundaries. Preserve the existing Maven and JDK environment checks
and the existing Checkstyle, SpotBugs and dependency-analysis gates.

## 2. Enforcer rules

Extend the existing parent-managed enforce-build-environment execution
of Maven Enforcer 3.7.0, already activated in all four children.

| Rule | Purpose |
|---|---|
| dependencyConvergence | Reject conflicting versions of the same artifact within the resolved dependency graph |
| requireUpperBoundDeps | Reject selected versions lower than a transitive request |

The standard rules normally exclude test and provided dependencies.
The project uses test-only provider integration dependencies and
provided annotations, so configure both rules to exclude only system
scope, absent from the baseline. No artifact exclusions, include
filters, warning-only rules or skip flags are introduced. Build-plugin
dependency realms are not covered by these application rules; they
are inventoried separately. Upstream rule reference:
[Dependency Convergence](https://maven.apache.org/enforcer/enforcer-rules/dependencyConvergence.html)
and [Require Upper Bound Dependencies 3.7.0](https://maven.apache.org/enforcer-archives/enforcer-3.7.0/enforcer-rules/requireUpperBoundDeps.html).

The audited Phase 5 graphs have no omitted-for-conflict lines.
Observed managed version differences are increases, not downgrades.
Actual Enforcer execution is still required; verbose Maven dependency
trees alone do not prove both rules pass. If a rule fails, record the
exact path and review before changing a version or granting an exception.

## 3. Structural regression checks

Add MavenVersionManagementTest to Core's architecture tests, using
only JDK XML parsing and existing JUnit. Four test methods check:

- Unique parent management keys and fixed, referenced version properties,
  including explicit build-plugin dependencies and parent reporting.
- Child POMs and their profile declarations do not override library or
  plugin versions, define local version properties or management, or
  introduce local build-plugin dependencies. Parent coordinates match.
- All direct child dependencies (including type/classifier keys) and
  explicitly declared build/reporting plugins have parent management.
- Both new Enforcer rules remain configured without artifact restrictions
  or test/provided exclusions, and all four children activate the existing
  Enforcer execution without local configuration/execution overrides.

Parse source POM XML with external entity and schema access disabled.
This checks source declarations rather than relying on effective POM
interpolation to detect overrides. Existing ModuleBoundariesTest remains
unchanged; no new test or production library is introduced and no
tests are moved into Launcher. This is a structural guard, not a
full Maven model builder or substitute for resolved graph checks.

## 4. Local validation

```powershell
git pull --ff-only origin main
.\scripts\Export-DependencyAudit.ps1
```

Use the same JDK 27 and NetBeans Maven environment. Expect 506 passing
tests (Core increases from 318 to 322), zero failures/errors/skips,
zero Checkstyle and SpotBugs findings, identical 52 selected dependency
coordinates and runtime lists, and no omitted-for-conflict paths.
Check both Enforcer rules report passed in each of the four child
modules (eight rule passes in total). The effective Enforcer
configuration is intentionally different; all other plugin versions,
configurations and executions should remain unchanged. The 39 version
properties, 29 managed dependencies and 20 managed build plugins remain
unchanged.

## 5. Local validation — 20 December 2026

The owner supplied dependency-audit(5).zip, collected at commit
`2950519843aaf5a3a0beec1308607b0455d8d65b` at 18:57 UTC with a clean working tree,
Windows 11 AMD64, NetBeans Maven 3.9.16, Oracle JDK 27.0.1.0.3 and
SkipInstall=False. The strict clean install reported BUILD SUCCESS
in 2 minutes 16 seconds. All 20 audit report invocations succeeded.

| Module | Tests passed | Selected dependency coordinates | Convergence | Upper bound |
|---|---:|---:|---|---|
| Parent | 0 | 0 | Not activated | Not activated |
| API | 83 | 7 | Passed | Passed |
| Core | 322 | 50 | Passed | Passed |
| Plugins | 101 | 48 | Passed | Passed |
| Launcher | 0 | 39 | Passed | Passed |
| Total | 506 | 52 unique | 4 passes | 4 passes |

All four MavenVersionManagementTest cases and all 17 existing
ModuleBoundariesTest cases passed. There were zero failures, errors
or skipped tests, zero Checkstyle violations and zero SpotBugs
BugInstances in all four modules. All three dependency analysis
checks reported no problems.

Direct archive comparison with Phase 5 confirms that all five
dependency trees and all five runtime dependency lists are byte-for-byte
identical. No omitted-for-conflict paths remain. The selected dependency
coordinates, versions, scopes and classifiers remain unchanged.
Comparison of the parsed effective POM plugin entries shows that
only the intended Maven Enforcer configuration changed: in parent
pluginManagement and the inherited active and managed entries in all
four children. All other active, managed and reporting plugin entries
are unchanged. Both rules passed in every child without artifact
exclusions; only the configured system scope exclusion remains.

This verifies the dependency-management implementation on the
owner's Windows development environment. It does not establish
Java 25 runtime compatibility, cross-platform behaviour or Windows
package acceptance. Those remain Phase 7 gates.

## 6. Acceptance

- [x] Phase 5 audit validated.
- [x] Both dependency rules added to the existing Enforcer execution.
- [x] Four structural regression tests added in Core.
- [x] Existing module boundary tests and all version selections preserved.
- [x] Strict JDK 27 build with both rules passing in every child.
- [x] New architecture tests and existing quality checks pass.
- [x] Resolved graph comparison against Phase 5: identical dependency trees and runtime lists.
- [x] Owner requested Phase 7 completion and ADR closure; see [closure record](adr-0074-phase-7-closure.md).

The owner-supplied audit establishes successful Maven validation; no
separate Maven execution was performed by the reviewer. Minimum Java 25 runtime verification,
JDBC preview governance, Commons Math automatic-module warning and
full documentation/packaging acceptance remain open for Phase 7.
