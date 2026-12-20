# ADR-0074 — Phase 4: Centralised Maven Build Plugin Versions

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Implemented; local build and effective POM comparison pending |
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

## 6. Acceptance

- [x] Phase 3 resolved baseline validated.
- [x] All observed build and reporting plugin versions centrally controlled.
- [x] Child plugin version references removed.
- [x] Static version/activation/configuration comparison passed.
- [ ] Strict Maven build and resolved/effective POM comparison.
- [ ] Owner approval to proceed with Phase 5.

No Maven execution has been performed by the reviewer for this new
commit. Enforcer convergence and upper-bound rules remain Phase 6;
Java 25 runtime acceptance, JDBC preview governance and the Commons
Math automatic-module warning remain outstanding.
