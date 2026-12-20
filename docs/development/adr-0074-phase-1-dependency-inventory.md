# ADR-0074 — Phase 1: Dependency and Build Plugin Inventory

| Attribute | Value |
|---|---|
| Date | 2026-12-20 |
| Baseline commit | `463f0cc9337828c89346d95a960c69d0ccb47ec6` |
| Status | Static inventory complete; Maven resolution pending |
| Maven coordinates | 4.5.0 |
| Java compiler release | 24 |
| Complete build | JDK 27 |
| Minimum runtime | Java 25, subject to full runtime acceptance |

Reviewed all five tracked reactor POMs, build/release workflows, Windows
packaging script and dependency policy/governance. This is a static declaration
inventory, not a resolved tree or security/licence certification. The review
environment has JDK 21 and no Maven or PowerShell; no Maven execution has
taken place. No POM versions, scopes, executions or production sources changed.

## 1. Totals

| Module | Direct declarations | Explicit child dependency versions | Explicit child plugin versions |
|---|---:|---:|---:|
| API | 2 | 0 | 0 |
| Core | 20 | 6 | 1 |
| Plugins | 9 | 0 | 0 |
| Launcher | 2 | 0 | 1 |
| Total | 33 | 6 | 2 |

Parent management contains 20 library coordinates (17 external, 3 internal),
10 build plugins, an explicit Checkstyle plugin dependency and root Javadoc
build/reporting configuration. The companion [CSV declaration inventory](adr-0074-phase-1-declared-versions.csv)
contains 102 declaration rows, including child plugin activations.
Lifecycle defaults and transitives are not presented as resolved facts.

## 2. Direct declarations

| Module | Artifact | Scope | Static version | Owner |
|---|---|---|---|---|
| api | `org.junit.jupiter:junit-jupiter-api` | test | 6.1.3 | parent management |
| api | `org.junit.jupiter:junit-jupiter-engine` | test | 6.1.3 | parent management |
| core | `org.apache.pdfbox:pdfbox` | compile | 3.0.8 | parent management |
| core | `org.apache.commons:commons-pool2` | compile | 2.13.1 | opendata-core POM |
| core | `com.fasterxml.jackson.core:jackson-core` | compile | 2.23.0 | parent management |
| core | `org.apache.poi:poi` | compile | 6.0.0 | parent management |
| core | `com.fasterxml.jackson.core:jackson-databind` | compile | 2.23.0 | parent management |
| core | `org.apache.poi:poi-ooxml` | compile | 6.0.0 | parent management |
| core | `org.openjfx:javafx-controls` | compile | 27.0.1.1 | opendata-core POM |
| core | `org.openjfx:javafx-fxml` | compile | 27.0.1.1 | opendata-core POM |
| core | `org.apache.commons:commons-csv` | compile | 1.14.1 | parent management |
| core | `commons-cli:commons-cli` | compile | 1.11.0 | opendata-core POM |
| core | `org.apache.commons:commons-dbcp2` | compile | 2.14.0 | opendata-core POM |
| core | `org.jsoup:jsoup` | compile | 1.24.1 | parent management |
| core | `org.apache.logging.log4j:log4j-to-jul` | compile | 2.26.1 | parent management |
| core | `com.microsoft.sqlserver:mssql-jdbc` | compile | 14.1.0.jre11-preview | opendata-core POM |
| core | `org.junit.jupiter:junit-jupiter-api` | test | 6.1.3 | parent management |
| core | `org.junit.jupiter:junit-jupiter-engine` | test | 6.1.3 | parent management |
| core | `org.mockito:mockito-core` | test | 5.25.0 | parent management |
| core | `org.mockito:mockito-junit-jupiter` | test | 5.25.0 | parent management |
| core | `com.github.spotbugs:spotbugs-annotations` | provided | 4.10.5 | parent management |
| core | `com.towermarsh:opendata-api` | compile | 4.5.0 | parent management |
| plugins | `com.towermarsh:opendata-core` | test | 4.5.0 | parent management |
| plugins | `org.apache.poi:poi` | test | 6.0.0 | parent management |
| plugins | `org.apache.poi:poi-ooxml` | test | 6.0.0 | parent management |
| plugins | `com.towermarsh:opendata-api` | compile | 4.5.0 | parent management |
| plugins | `org.junit.jupiter:junit-jupiter-api` | test | 6.1.3 | parent management |
| plugins | `org.junit.jupiter:junit-jupiter-engine` | test | 6.1.3 | parent management |
| plugins | `org.mockito:mockito-core` | test | 5.25.0 | parent management |
| plugins | `org.apache.logging.log4j:log4j-to-jul` | test | 2.26.1 | parent management |
| plugins | `com.fasterxml.jackson.core:jackson-annotations` | compile | 2.23 | parent management |
| launcher | `com.towermarsh:opendata-core` | compile | 4.5.0 | parent management |
| launcher | `com.towermarsh:opendata-plugins` | runtime | 4.5.0 | parent management |

## 3. Parent managed coordinates

| Module | Artifact | Scope | Static version | Owner |
|---|---|---|---|---|
| parent | `commons-io:commons-io` | — | 2.22.0 | parent POM |
| parent | `commons-codec:commons-codec` | — | 1.23.0 | parent POM |
| parent | `com.towermarsh:opendata-core` | — | 4.5.0 | parent POM |
| parent | `com.github.spotbugs:spotbugs-annotations` | — | 4.10.5 | parent POM |
| parent | `org.apache.logging.log4j:log4j-to-jul` | — | 2.26.1 | parent POM |
| parent | `com.towermarsh:opendata-api` | — | 4.5.0 | parent POM |
| parent | `com.towermarsh:opendata-plugins` | — | 4.5.0 | parent POM |
| parent | `org.jsoup:jsoup` | — | 1.24.1 | parent POM |
| parent | `org.apache.commons:commons-csv` | — | 1.14.1 | parent POM |
| parent | `com.fasterxml.jackson.core:jackson-databind` | — | 2.23.0 | parent POM |
| parent | `com.fasterxml.jackson.core:jackson-core` | — | 2.23.0 | parent POM |
| parent | `com.fasterxml.jackson.core:jackson-annotations` | — | 2.23 | parent POM |
| parent | `org.apache.poi:poi-ooxml` | — | 6.0.0 | parent POM |
| parent | `org.apache.poi:poi` | — | 6.0.0 | parent POM |
| parent | `org.apache.pdfbox:pdfbox` | — | 3.0.8 | parent POM |
| parent | `org.junit.jupiter:junit-jupiter` | — | 6.1.3 | parent POM |
| parent | `org.junit.jupiter:junit-jupiter-api` | — | 6.1.3 | parent POM |
| parent | `org.junit.jupiter:junit-jupiter-engine` | — | 6.1.3 | parent POM |
| parent | `org.mockito:mockito-core` | — | 5.25.0 | parent POM |
| parent | `org.mockito:mockito-junit-jupiter` | — | 5.25.0 | parent POM |

## 4. Build plugin versions and explicit tool dependency

| Module | Artifact | Scope | Static version | Owner |
|---|---|---|---|---|
| parent | `org.apache.maven.plugins:maven-enforcer-plugin` | — | 3.7.0 | parent POM |
| parent | `org.apache.maven.plugins:maven-resources-plugin` | — | 3.5.0 | parent POM |
| parent | `org.apache.maven.plugins:maven-jar-plugin` | — | 3.5.1 | parent POM |
| parent | `org.apache.maven.plugins:maven-compiler-plugin` | — | 3.16.0 | parent POM |
| parent | `org.apache.maven.plugins:maven-surefire-plugin` | — | 3.6.1 | parent POM |
| parent | `org.apache.maven.plugins:maven-checkstyle-plugin` | — | 3.6.0 | parent POM |
| parent | `com.puppycrawl.tools:checkstyle` | — | 10.26.1 | parent POM |
| parent | `com.github.spotbugs:spotbugs-maven-plugin` | — | 4.10.5.0 | parent POM |
| parent | `org.jacoco:jacoco-maven-plugin` | — | 0.8.16 | parent POM |
| parent | `org.apache.maven.plugins:maven-dependency-plugin` | — | 3.11.0 | parent POM |
| parent | `org.apache.maven.plugins:maven-javadoc-plugin` | — | 3.12.0 | parent POM |
| core | `org.openjfx:javafx-maven-plugin` | — | 0.0.8 | opendata-core POM |
| launcher | `org.codehaus.mojo:exec-maven-plugin` | — | 3.8.0 | opendata-launcher POM |

Root Javadoc reporting and aggregate build share the parent version. Windows
packaging uses dependency:copy-dependencies; release CI uses help:evaluate.
Inspect clean, install, deploy, site and help lifecycle/tool defaults in the
effective POM/actual execution before adding pins; do not guess versions.

## 5. Proposed centralisation mapping (no upgrades)

| Existing artifact | Current version | Candidate parent property |
|---|---|---|
| JavaFX controls/FXML | 27.0.1.1 | javafx.version |
| Commons Pool2 | 2.13.1 | commons-pool2.version |
| Commons CLI | 1.11.0 | commons-cli.version |
| Commons DBCP2 | 2.14.0 | commons-dbcp2.version |
| SQL Server JDBC | 14.1.0.jre11-preview | mssql-jdbc.version |
| JavaFX Maven plugin | 0.0.8 | javafx-maven-plugin.version |
| Exec Maven plugin | 3.8.0 | exec-maven-plugin.version |
| Commons CSV | 1.14.1 | commons-csv.version |
| Jackson core/databind | 2.23.0 | jackson.version |
| Jackson annotations | 2.23 | jackson-annotations.version |
| POI and POI OOXML | 6.0.0 | poi.version |
| PDFBox | 3.0.8 | pdfbox.version |
| SpotBugs annotations | 4.10.5 | spotbugs-annotations.version |

Preserve existing centrally managed Commons IO 2.22.0, Codec 1.23.0, Jsoup
1.24.1, JUnit 6.1.3, Mockito 5.25.0, Log4j 2.26.1 and all build tool
versions. Core commons.csv.version is redundant with parent's literal;
commons.dbcp2.version duplicates the used commons.dbcp.version. Core
pmd.plugin.version 3.28.0 has no matching plugin activation in the five
POMs; review script/profile/IDE use before removing it. Keep Mockito agent
configuration, output timestamp and local activation settings intact.
The JDBC preview release remains a separately reviewed governance item.

## 6. Resolved graph review still required

Check Commons IO/Codec/Compress/Collections/Pool/Logging and Math, POI
OOXML/XMLBeans, PDFBox/FontBox, Jackson, Log4j bridge/API, JavaFX native
classifiers, JUnit Platform and Mockito/Byte Buddy/Objenesis as candidate
families, not claims of observed transitive conflicts. Check all actual
resolved artifacts, including plugin graphs. Compare across modules and
scopes; record requested and selected versions, dependency paths and
whether a pin changes the runtime. Review Java class-file and upstream
runtime requirements. JavaFX 27.0.1.1 requires Java 25, while the application
compiler target stays at 24 and the build uses JDK 27.

## 7. Collect the local baseline

From repository root in PowerShell with Maven and JDK 27:

```powershell
.\scripts\Export-DependencyAudit.ps1
```

The script first performs a strict reactor clean install, then captures
the effective POM, verbose dependency tree, runtime list and build-plugin
resolution output for each project under target/dependency-audit. It records
the Git revision, dirty state, Maven/JDK and platform details. If the build
fails, retain the build output and fix or record the blocker before
claiming a reproducible baseline. Use -SkipInstall only if matching
reactor artifacts are already installed; the script records the choice.

Review reports for sensitive local paths or interpolated private values
before sharing. Do not commit raw environment-specific evidence or secrets.
Repeat after migration on the same platform and compare coordinates,
scopes/classifiers and tool versions. Repeat on CI for platform differences.

## 8. Phase 1 acceptance

- [x] All five tracked POMs audited.
- [x] Explicit direct, managed and build plugin versions inventoried.
- [x] Candidate property mappings and duplicate properties recorded.
- [x] Java compiler, build and runtime requirements separated.
- [x] Evidence-collection script added (not executed here).
- [ ] Clean JDK 27 baseline build and resolved evidence collected.
- [ ] Review all resolved conflicts, runtime requirements and lifecycle tools.
- [ ] Approve Phase 2 mappings; no unintended dependency upgrades.
