# ADR-0074 — Phase 6: Automated Dependency Enforcement

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Implemented; local validation pending |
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

## 5. Acceptance

- [x] Phase 5 audit validated.
- [x] Both dependency rules added to the existing Enforcer execution.
- [x] Four structural regression tests added in Core.
- [x] Existing module boundary tests and all version selections preserved.
- [ ] Strict JDK 27 build with both rules passing in every child.
- [ ] New architecture tests and existing quality checks pass.
- [ ] Resolved graph comparison against the Phase 5 baseline.
- [ ] Owner approval for Phase 7.

The new revision has not been compiled or Maven-tested in the review
environment (JDK 21; no Maven). Minimum Java 25 runtime verification,
JDBC preview governance, Commons Math automatic-module warning and
full documentation/packaging acceptance remain open for Phase 7.
