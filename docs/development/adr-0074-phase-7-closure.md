# ADR-0074 — Phase 7: Final Review and Implementation Closure

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Completed — implementation closed at owner request; release gates remain open |
| Validated Phase 6 commit | 2950519843aaf5a3a0beec1308607b0455d8d65b |
| Phase 7 metadata and packaging commit | 0e8ebc405562ba8ef4f7cede3a6775d702bbdf72 |
| Maven coordinates | 4.5.0 |
| Maintenance documentation | 4.5.1 |

## 1. Evidence and outcome

The owner supplied dependency-audit(5).zip for the Phase 6 commit. The
Windows JDK 27 / NetBeans Maven 3.9.16 clean install passed all 506 tests
(API 83, Core 322, Plugins 101, Launcher 0) with zero Checkstyle or
SpotBugs findings, zero failures/errors/skips and all 20 audit operations
successful. Both Enforcer dependency rules passed in all four modules.
The Phase 1–6 selected graph remained unchanged: 52 selected coordinates,
no omitted-for-conflict paths after Phase 3, no library upgrades.

The GitHub Actions Build and quality run 50665818861 for that same
Phase 6 commit completed successfully on Ubuntu using JDK 27.
The Maven verification, module Javadoc generation, aggregate Javadoc
generation, coverage-page check and report-upload steps all passed.
Documentation validation run 50665818854 also completed successfully.
This is Linux build and documentation evidence, not a GUI/runtime or
Windows package smoke test.

- [Build and quality evidence](https://github.com/TerryCurranZellis/OpenData/actions/runs/50665818861)
- [Documentation evidence](https://github.com/TerryCurranZellis/OpenData/actions/runs/50665818854)
- [Phase 6 validation](adr-0074-phase-6-dependency-enforcement.md)
- [Resolved baseline CSV](adr-0074-phase-1-resolved-baseline.csv)

## 2. Final architecture

39 explicitly managed external library/build-tool version properties;
29 managed dependency coordinates; 20 explicitly managed build plugins;
33 direct module dependency declarations; zero child library or
build-plugin version overrides. The parent remains the version authority.
Four Core structural tests and the existing module-boundary tests protect
the policy. No production Java classes or methods are changed in Phase 7;
no new Javadoc is required. Existing Java source inventory and generation
checks remain enabled. The successful Phase 6 CI Javadoc evidence is not
an independent manual inspection of every generated page or every Java
method. Historical release records retain their original requirements.

## 3. Java requirements and packaging

| Requirement | Value |
|---|---|
| Compiler target | Java 24 |
| Build and packaging JDK | 27+ |
| JavaFX | 27.0.1.1 |
| Provisional minimum complete runtime | Java 25 |

The parent declares opendata.java.build.minimum and
opendata.java.runtime.minimum; the existing compiler release remains 24.
Enforcer reads the build property, and the filtered API metadata records
all three. Runtime metadata is descriptive, not a new startup guard.
Windows packaging now checks jpackage --version against the build floor.
The existing CI build/release workflows already select JDK 27 and use the
centrally managed Maven tools; no workflow changes were required.

README, contribution, current build/quality, GUI, architecture,
installation and dependency guides, notices, changelog and release
checklist are aligned. The Phase 7 metadata and packaging changes have
not been execution-tested by the reviewer. Repeat the build on Windows
and check the final revision's CI. A JDK 27 packaged application does
not demonstrate Java 25 support. Test an already-built classpath on
Java 25 separately (do not run the Maven build using JDK 25).

## 4. JDBC preview and Commons Math review

The audited driver remains 14.1.0.jre11-preview. As checked on
20 December 2026, Microsoft publishes 14.1.1.jre11-preview (9 December)
and 13.6.3.jre11 (stable, 27 November). Neither is adopted by this ADR:
changing the version would invalidate the exact baseline. Evaluate
either in a separate dependency update with connection/TLS,
registration, transaction, provider and audit tests. The existing
preview release approval or replacement gate remains outstanding;
owner closure of ADR-0074 is not a preview-release waiver.

Sources:
- https://github.com/microsoft/mssql-jdbc/releases
- https://central.sonatype.com/artifact/com.microsoft.sqlserver/mssql-jdbc
- https://learn.microsoft.com/en-gb/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server?view=sql-server-ver17

Commons Math 3.6.1 remains a transitive dependency in the audited
runtime (not a direct OpenData dependency). Its filename-derived
automatic-module warning is a JPMS portability consideration, not
a dependency convergence failure. Keep the upstream artifact and
warning visible; do not rename JARs, add a direct dependency, suppress
the warning or introduce an untested upgrade merely to clear it.
Review again if the module-path distribution or upstream dependency
changes. Test the actual release classpath and packaging.

## 5. Closure and release handover

At the owner's request the architecture implementation is marked
Completed. The following are explicitly transferred to the existing
[final release checklist](../release/Final-Release-Checklist.md), not
marked as passed or waived.

| Release evidence | State |
|---|---|
| Final Phase 7 revision clean install and resolved audit | Pending local/CI verification |
| Java 25 complete CLI/GUI runtime and dependency compatibility | Pending |
| Windows app-image, Help and installer acceptance | Pending |
| Live SQL Server first-run, provider dry-run/write and end-to-end acceptance | Pending |
| Final manual generation, screenshots, artifact licence/security review | Pending |
| JDBC preview approval or tested replacement | Pending |

Run with the existing JDK 27 and NetBeans Maven environment:

```powershell
git pull --ff-only origin main
.\scripts\Export-DependencyAudit.ps1
mvn -DskipTests install javadoc:javadoc
mvn -DskipTests javadoc:aggregate
.\scripts\Build-Windows-Package.ps1 -Type app-image
```

Use a disposable SQL Server and intended working directory for runtime
acceptance. Preserve the audit outside target before running a clean
build; confirm 506 tests and the unchanged dependency baseline.
Capture package/runtime evidence separately. No release tag, dependency
upgrade, project version bump or release approval is made here.
