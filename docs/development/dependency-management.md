# Dependency Management

**Document ID:** DEV-DEPENDENCY-001  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Java compiler target:** 24  
**Build JDK:** 27  
**Provisional minimum application runtime:** 25

---

## Policy

Prefer standard Java 24 APIs when they provide the required behaviour. Add a
library when it materially reduces protocol, parser, database, security or test
risk. Record a durable technology choice in an ADR and update third-party
notices when the dependency set changes.

## Module dependency rules

- `opendata-api` must have JDK-only production dependencies and no sibling OpenData module dependencies.
- Plugins depends on API and provider-specific libraries in production; Core is permitted only in test scope.
- `opendata-core` depends on `opendata-api` only; it may not declare a
  runtime or compile dependency on provider implementations or Launcher.
- `opendata-launcher` assembles Core, API and the consolidated Plugins runtime JAR.

Keep shared contracts and JDK-only utilities in `opendata-api`, provider code in its own package under `opendata-plugins`, and shared library-backed services, application/runtime orchestration, registry and execution infrastructure in `opendata-core`.

## Current runtime dependencies

| Dependency | Primary module | Purpose |
|---|---|---|
| Apache Commons CLI | `opendata-core` | Command-line parsing |
| Jackson Databind | `opendata-core` | Generic JSON parsing |
| Jackson Annotations | Core and Plugins | Required Core module-path dependency and provider response model mapping |
| Apache Commons CSV | `opendata-core` | Standards-compliant CSV parsing |
| Jsoup | `opendata-core` | Static HTML link discovery support |
| Apache POI OOXML | `opendata-core` | XLS and XLSX workbook parsing |
| Apache Commons DBCP | `opendata-core` | JDBC connection pooling |
| Microsoft JDBC Driver | `opendata-core` | SQL Server access |
| Apache PDFBox | `opendata-core` | Generic PDF text extraction via the API service |
| Log4j-to-JUL bridge | `opendata-core` | Route dependency Log4j API calls into JUL |

JUnit Jupiter and Mockito are test-scoped module dependencies where needed.

## Version ownership

The root `pom.xml` owns the reactor module list, shared dependency versions, and
shared plugin versions/configuration through `dependencyManagement` and
`pluginManagement`. Each module `pom.xml` owns only its module-specific
dependency list and the plugin declarations that activate the inherited
verification baseline for that module.

## ADR-0074 implementation

See [ADR-0074](../decisions/ADR-0074-centralised-maven-dependency-and-build-plugin-version-management.md) and the [Phase 1 inventory](adr-0074-phase-1-dependency-inventory.md).
The source/bytecode target remains Java 24; complete builds use JDK 27.
The application runtime minimum follows the most demanding production
library. JavaFX 27.0.1.1 sets the current minimum to Java 25, pending
full runtime verification. Version centralisation must preserve the
resolved graph and module-specific dependency scopes.

Phase 2 centralises all explicitly declared third-party and build-plugin
version values in grouped parent properties. Child declarations that are
not yet covered by parent management temporarily reference those inherited
properties. Phases 3–5 will move the remaining version references into
management and remove them from child declarations. See the
[Phase 2 record](adr-0074-phase-2-version-properties.md).

Phase 3 completes parent dependencyManagement for every direct dependency,
including the existing internal module coordinates. Version-only management
of Commons Pool2 and Commons Logging aligns the conflicting requests to
the already selected versions. JavaFX base, graphics, controls and FXML
share one property; the platform classifier remains selected by OpenJFX.
Module dependency scopes remain local. No child dependency declaration
contains a version; remaining child build-plugin references are handled in
Phase 4. BOM adoption and blanket transitive pinning are not required for
this baseline. See the [Phase 3 record](adr-0074-phase-3-dependency-management.md).

Phase 4 centralises JavaFX and Exec build plugin versions and pins the
observed Maven lifecycle, Help and inherited plugin-management defaults.
The parent manages 20 build plugins; child POMs retain module-specific
activation and configuration without any dependency or build-plugin
version declarations. Root Javadoc reporting continues to reference the
same central version. Management does not introduce new executions.
See the [Phase 4 record](adr-0074-phase-4-build-plugin-management.md).

Phase 5 removes redundant, unconfigured child declarations of the
standard JAR lifecycle Resources, Compiler and Surefire plugins.
Maven's JAR lifecycle activates them automatically and their versions
and settings remain in parent pluginManagement. Keep explicit activation
for Enforcer, Checkstyle, SpotBugs, JaCoCo, dependency analysis, Javadoc,
JavaFX and Exec where already present. Preserve local JAR manifest
configuration, resource filtering, test agents and dependency scopes.
See the [Phase 5 record](adr-0074-phase-5-module-pom-simplification.md).

Phase 6 extends the existing Enforcer execution with dependencyConvergence
and requireUpperBoundDeps. Both rules check compile, runtime, test and
provided dependencies; only system scope is excluded (none in the audited
graph). No artifact exclusions or warning-only rules are configured.
The Core MavenVersionManagementTest checks source POM ownership, parent
management coverage and enforcement activation; ModuleBoundariesTest
continues to protect module and package boundaries. Build-plugin realms
remain separate from application dependency resolution. See the
[Phase 6 record](adr-0074-phase-6-dependency-enforcement.md).

Phase 7 records completion of ADR-0074. The parent POM also owns the
build JDK minimum (27) and provisional application runtime minimum (25)
as separate requirement properties, not external dependency versions.
API build metadata exposes those requirements and the Java 24 compiler
release. The Windows packaging script checks jpackage against the
parent's build JDK minimum. The Phase 6 Windows audit and Linux CI
establish the validated implementation baseline; final local validation
of Phase 7 metadata and packaging and all release gates remain separate.
See [Phase 7 closure](adr-0074-phase-7-closure.md).

## Update procedure

1. read the library release notes and Java-version requirements;
2. review licence compatibility and known security advisories;
3. update one related dependency family at a time;
4. run strict `mvn -Dquality.failOnViolation=true clean verify` from the repository root;
5. run affected parser, plugin and SQL Server acceptance tests;
6. update the POMs, notices, documentation and ADRs together; and
7. record the change in `CHANGELOG.md`.
