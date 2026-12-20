# ADR-0074 — Phase 3: Complete Dependency Management

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Status | Validated; Phase 4 approved |
| Starting commit | `d9f10a533ee7ed012980f6af4f8dc3d509d313f1` |
| Baseline | Phase 1 / Phase 2, 502 passing tests and 52 unique selected coordinates |
| Maven coordinates | 4.5.0 |
| Compiler target | Java 24 |
| Complete build | JDK 27 |
| Provisional minimum runtime | Java 25 |

## 1. Objective

The owner approved Phase 3 after successful Phase 2 validation. Complete
parent dependencyManagement for all direct dependencies, align the
remaining known application dependency conflicts and maintain the
existing resolved versions, scopes, classifiers and module boundaries.
This is not a library upgrade, new runtime dependency or release bump.

## 2. New managed coordinates

| Group | Artifact | Parent property | Existing selected version |
|---|---|---|---|
| commons-cli | commons-cli | `commons-cli.version` | 1.11.0 |
| org.apache.commons | commons-dbcp2 | `commons-dbcp2.version` | 2.14.0 |
| org.apache.commons | commons-pool2 | `commons-pool2.version` | 2.13.1 |
| commons-logging | commons-logging | `commons-logging.version` | 1.4.0 |
| com.microsoft.sqlserver | mssql-jdbc | `mssql-jdbc.version` | 14.1.0.jre11-preview |
| org.openjfx | javafx-base | `javafx.version` | 27.0.1.1 |
| org.openjfx | javafx-graphics | `javafx.version` | 27.0.1.1 |
| org.openjfx | javafx-controls | `javafx.version` | 27.0.1.1 |
| org.openjfx | javafx-fxml | `javafx.version` | 27.0.1.1 |

All nine managed versions match the selected version in the Phase 1
resolved baseline CSV. The parent now manages 29 coordinates (26 external,
3 internal), up from 20, and contains 31 external library/tool version
properties (one additional property, commons-logging.version).
Management entries specify version only: no scope, exclusions,
classifier, optional flag or direct dependency is added.

Remove six explicit version references from the Core dependency
declarations (Commons Pool2, CLI, DBCP2, SQL Server JDBC, JavaFX controls
and FXML). Core still declares exactly the same direct dependencies;
API, Plugins and Launcher POMs are unchanged. All 33 direct dependency
declarations across the reactor have parent-managed versions. The two
child build-plugin references remain for Phase 4.

## 3. Transitive alignment

| Artifact | Previous conflicting request | Existing selected / managed version |
|---|---|---|
| Commons Pool2 | DBCP2 requests 2.13.0 | 2.13.1 |
| Commons Logging | DBCP2 requests 1.3.5; PDFBox selects 1.4.0 | 1.4.0 |

Commons Pool2 remains a direct Core dependency. Commons Logging remains
transitive; do not add it as a direct dependency or introduce a second
logging implementation. The expected result is that Maven reports
managed version alignment instead of the two previously omitted conflict
paths. The actual graph and convergence must still be checked.
Existing Commons IO, Codec and JUnit management is retained.

## 4. Family alignment and BOM decision

JavaFX base, graphics, controls and FXML use the same property. No
classifier is specified in management or added to module declarations:
OpenJFX selects the platform-specific JARs transitively. The Windows
baseline has four unclassified and four win classifier coordinates at
27.0.1.1. Retain these on Windows and confirm equivalent platform
selection on CI. Do not force win on other platforms.

Jackson annotations remain 2.23 and core/databind remain 2.23.0.
POI and PDFBox components retain their existing upstream family versions.
JUnit, Mockito and Log4j retain their existing managed properties.
The Phase 1/2 graph has no other observed selected version disagreements.
Do not import a Jackson, JUnit, Mockito or Log4j BOM during this phase:
equivalence of each BOM's additional management has not been demonstrated
and the current explicit management is sufficient for the known conflicts.
Revisit BOM adoption only with a candidate graph comparison. Do not pin
all 52 baseline coordinates indiscriminately; leave conflict-free
transitive version selection to upstream declarations.

## 5. Static verification

- All five POMs inspected: 33 direct declarations retain the same
  coordinates, effective version values and declaration text apart
  from six removed version references.
- All 20 prior managed coordinates retain exactly their previous versions.
- All nine new managed coordinates match the recorded resolved baseline.
- All direct dependency declarations are covered by parent management.
- No child POM contains a direct dependency version.
- All build/pluginManagement/reporting configuration is unchanged.
- No new dependency, classifier, BOM, production Java code or test code
  is introduced. No Maven execution or runtime test was performed here.

## 6. Local verification

From the repository root in the same Windows / NetBeans Maven / JDK 27
environment as Phase 2:

```powershell
git pull --ff-only origin main
.\scripts\Export-DependencyAudit.ps1
```

Keep the preceding audit outside target before running the clean build.
Compare the new selected coordinate/version/scope/classifier sets against
the [Phase 1 resolved baseline](adr-0074-phase-1-resolved-baseline.csv),
not raw verbose tree text: managed conflict annotations are expected
to differ.

| Validation | Expected |
|---|---|
| Tests | 502 passed, zero failures/errors/skipped |
| Checkstyle / SpotBugs | zero findings |
| Selected coordinates | 52 unique across modules, unchanged |
| Runtime lists | unchanged |
| Selected artifact versions/scopes/classifiers | unchanged |
| Build and reporting plugin versions | unchanged |
| Pool2 and Commons Logging omitted-for-conflict paths | eliminated or replaced by managed-version annotations |

Investigate unexpected graph changes before proceeding. Phase 6 adds
formal Enforcer and POM structural checks; Phase 7 validates minimum
runtime and cross-platform behaviour. The SQL Server JDBC preview
governance review and Commons Math automatic-module warning remain open.

## 7. Local validation — 20 December 2026

The owner supplied dependency-audit(2).zip for commit
`f19fa7ba5298f94f04ecd42e08891570c7c7fe1e`. Environment: clean working tree,
Windows 11 AMD64, NetBeans Maven 3.9.16, Oracle JDK 27.0.1.0.3,
SkipInstall=False. Strict clean install reported BUILD SUCCESS in
2 minutes 43 seconds. All 20 audit report invocations succeeded.

| Module | Tests passed | Selected coordinates |
|---|---:|---:|
| Parent | 0 | 0 |
| API | 83 | 7 |
| Core | 318 | 50 |
| Plugins | 101 | 48 |
| Launcher | 0 | 39 |
| Total | 502 | 52 unique |

Zero failures, errors or skipped tests; all four Checkstyle and SpotBugs
checks had zero findings, and the three dependency analysis checks found
no problems. Comparing the Phase 2 and Phase 3 archives shows identical
selected dependency coordinate/version/scope/classifier sets for all five
projects, and identical runtime lists. Effective POM build, reporting
and pluginManagement plugin version sets are unchanged. The five
build-plugin resolution logs match after excluding completion timestamps
and elapsed times.

All six omitted-for-conflict tree lines (two distinct artifacts across
Core, Plugins tests and Launcher) are eliminated. DBCP2's requests for
Pool2 2.13.0 and Commons Logging 1.3.5 now show managed versions 2.13.1
and 1.4.0, respectively, and duplicate rather than conflict annotations.
No omitted-for-conflict lines remain in any application tree. This is
resolved audit evidence, not a substitute for Phase 6 Enforcer execution.
Phase 3 meets its acceptance gate. The owner requested Phase 4 in the
same message, conditional on successful audit review.

## 8. Acceptance

- [x] Parent manages every directly declared dependency.
- [x] Known conflict versions pinned to existing selected versions.
- [x] BOM alternatives assessed; no unverified BOM adopted.
- [x] Static declaration/version comparison passed.
- [x] Strict JDK 27 build and resolved audit comparison: 502 tests passed, graph unchanged.
- [x] Both version conflict paths aligned; no omitted-for-conflict lines remain.
- [x] Owner approved Phase 4 on successful validation.
