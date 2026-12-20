# ADR-0074 — Phase 4: Centralised Maven Build Plugin Versions

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Validated; Phase 5 approved |
| Starting commit | `f19fa7ba5298f94f04ecd42e08891570c7c7fe1e` |
| Baseline | Phase 3 validated; 502 tests passed, 52 unique selected coordinates, zero omitted-for-conflict paths |
| Maven coordinates | 4.5.0 |
| Compiler target | Java 24 |
| Build JDK | 27 |
| Provisional minimum runtime | Java 25 |

## 1. Scope

Complete parent pluginManagement using existing audited versions. Preserve
all build and reporting configurations, plugin activations, executions,
application dependency declarations and project coordinates. No tool
upgrade or new lifecycle execution is authorised.

## 2. Added plugin-management entries

| Group | Plugin | Parent property | Version | Purpose |
|---|---|---|---|---|
| org.openjfx | javafx-maven-plugin | `javafx-maven-plugin.version` | 0.0.8 | Core GUI tool |
| org.codehaus.mojo | exec-maven-plugin | `exec-maven-plugin.version` | 3.8.0 | Launcher execution |
| org.apache.maven.plugins | maven-clean-plugin | `maven.clean.plugin.version` | 3.2.0 | Clean lifecycle |
| org.apache.maven.plugins | maven-install-plugin | `maven.install.plugin.version` | 3.1.4 | Install lifecycle |
| org.apache.maven.plugins | maven-deploy-plugin | `maven.deploy.plugin.version` | 3.1.4 | Deploy lifecycle |
| org.apache.maven.plugins | maven-site-plugin | `maven.site.plugin.version` | 3.12.1 | Site lifecycle |
| org.apache.maven.plugins | maven-help-plugin | `maven.help.plugin.version` | 3.6.0 | Audit and release tooling |
| org.apache.maven.plugins | maven-antrun-plugin | `maven.antrun.plugin.version` | 3.1.0 | Existing inherited management only |
| org.apache.maven.plugins | maven-assembly-plugin | `maven.assembly.plugin.version` | 3.7.1 | Existing inherited management only |
| org.apache.maven.plugins | maven-release-plugin | `maven.release.plugin.version` | 3.0.1 | Existing inherited management only |

The ten additional entries bring explicit root management from 10 to 20
plugins. JavaFX and Exec already had parent properties, so eight new
properties increase the external library/tool property count from 31 to
39. Clean, Install, Deploy and Site versions come from the Phase 3
effective POM lifecycle bindings. Help 3.6.0 is confirmed by the actual
help:effective-pom invocation logs and is used by release tooling.
Antrun, Assembly and Release were already present in the inherited
effective pluginManagement at exactly these versions. The decision to
pin them explicitly preserves that existing management rather than
relying on a Maven installation's super POM. No new executions or
actual use of these three tools is implied.

## 3. Child module changes

Remove the JavaFX Maven plugin version reference in Core and the Exec
Maven plugin version reference in Launcher. Keep their activation and
configuration exactly as before. API and Plugins POMs are unchanged.
No ordinary root build plugin or reporting activation is added; Javadoc
reporting continues to reference javadoc.plugin.version, the same
property used for its build plugin.

There are now no explicit version declarations for direct dependencies
or build plugins in any child POM. Child parent coordinates retain 4.5.0;
module-local scopes and configuration remain authoritative. Phase 5 will
review all four child POMs for further simplification without removing
necessary activation or configuration.

## 4. Static verification

All ten existing parent managed plugin versions are unchanged. Each new
entry matches the Phase 3 audited plugin version. All child plugin
coordinates, counts, selected declaration-level versions and configuration
text were compared before/after; only the two version references were
removed. Root reporting and build activation sections and dependency
management are byte-for-byte unchanged. All 33 direct dependency
declarations are unchanged. No Java or test source modifications.

## 5. Local verification

From repository root on the same Windows / NetBeans Maven / JDK 27
environment:

```powershell
git pull --ff-only origin main
.\scripts\Export-DependencyAudit.ps1
```

Expected: 502 passing tests, no quality findings, all 52 selected
application coordinates with unchanged versions/scopes/classifiers, and
no omitted-for-conflict paths. Effective build and reporting plugin
versions and executions should remain unchanged. The effective
pluginManagement and resolve-plugins inventory may contain newly
explicitly managed tools in additional modules; this is not an active
execution or a changed application dependency graph. Compare active
plugin versions and configurations separately from management entries.
Check Help invocation uses 3.6.0. Run Javadoc/site and launcher/GUI
smoke checks as part of the later full acceptance gate.

## 6. Local validation — 20 December 2026

The owner supplied dependency-audit(3).zip, collected at commit
`2d6c45ff182dceed7c78551a75ee7f57a046a364` on Windows 11 AMD64 with
NetBeans Maven 3.9.16 and Oracle JDK 27.0.1.0.3. The environment records
SkipInstall=False and a clean Git working tree. Strict clean install
reported BUILD SUCCESS in 2 minutes 14 seconds; all 20 audit reports
also reported BUILD SUCCESS.

| Module | Tests passed | Effective active build plugins |
|---|---:|---:|
| Parent | 0 | 5 |
| API | 83 | 14 |
| Core | 318 | 15 |
| Plugins | 101 | 14 |
| Launcher | 0 | 12 |
| Total | 502 | — |

There were zero failures, errors or skipped tests, zero Checkstyle
violations in all four modules, zero SpotBugs BugInstances and no
dependency-analysis problems in the three checked modules.
All five verbose dependency trees and runtime lists are identical
to the Phase 3 audit, including zero omitted-for-conflict lines.
The selected 52 coordinates and their versions, scopes and classifiers
are therefore unchanged.

Comparison of parsed effective POMs confirms identical active build
plugin and reporting plugin coordinates, versions, configuration and
executions in all five projects. Effective pluginManagement increased
from 13 to 20 entries in each project (seven additional coordinates;
the other three were already inherited from the Maven super POM).
All previously managed versions are unchanged. Help invocations
use 3.6.0. No additional active build or reporting plugins appeared.
The owner authorised proceeding to Phase 5 following this audit.

## 7. Acceptance

- [x] Phase 3 resolved baseline validated.
- [x] All observed build and reporting plugin versions centrally controlled.
- [x] Child plugin version references removed.
- [x] Static version/activation/configuration comparison passed.
- [x] Strict Maven build and resolved/effective POM comparison passed.
- [x] Owner approved proceeding with Phase 5.

The validation above is based on the owner's supplied audit, not a
separate Maven execution by the reviewer. Enforcer convergence and upper-bound rules remain Phase 6;
Java 25 runtime acceptance, JDBC preview governance and the Commons
Math automatic-module warning remain outstanding.
