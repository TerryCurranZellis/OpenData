# Local Build, Test and Run

**Document ID:** DEV-BUILD-001  
**Version:** 4.5.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Compiler target:** Java 24  
**Build JDK:** 27+  
**Provisional application runtime minimum:** Java 25

---

## Prerequisites

- JDK **27 or later** for the full reactor build; the Maven compiler uses `release=24`;
- current development environment: JDK 27;
- Maven 3.9 or later;
- Git;
- current development IDE: Apache NetBeans 31 (another Java IDE is optional);
- SQL Server for registration, runtime configuration and write-mode tests;
- Windows PowerShell 5.1 for maintained repository automation;
- Pandoc and PlantUML for documentation generation;
- XeLaTeX plus `rsvg-convert` or Inkscape for PDF generation; and
- Microsoft HTML Help Workshop when CHM output is required.

The Maven Enforcer plugin actively requires Maven 3.9+ and Java 27+ for the
full reactor because `opendata-core` depends on JavaFX. A later JDK can be used
for development, and an older JDK may still be used for limited compilation
checks of non-JavaFX modules outside the enforced Maven build. The generated
bytecode targets Java 24; JavaFX 27.0.1.1 sets the provisional runtime minimum
at Java 25, pending application acceptance.

## Build and quality

Run from the repository root so the full reactor validates all modules:

```powershell
mvn -Dquality.failOnViolation=true clean verify
```

Each module executes the same build-environment, Surefire, Checkstyle,
SpotBugs, JaCoCo, Javadoc, and dependency-analysis configuration. Checkstyle, SpotBugs and dependency analysis are strict on this branch;
review the reports and resolve every finding before merge.

Build the consolidated Plugins project together with its required reactor dependencies:

```powershell
mvn -pl opendata-plugins -am verify
```

## Run from an IDE

Run the executable `opendata-launcher` classpath with:

```text
Main class: com.towermarsh.opendata.OpenData
Project: opendata-launcher
Working directory: repository root
Classpath: launcher runtime dependencies (Core, API and providers)
```

From a Maven terminal, first install reactor modules, then run the
composed application:

```powershell
mvn clean install
mvn -pl opendata-launcher exec:java
```

No arguments starts the JavaFX GUI. Example explicit arguments are:

```text
--gui
--plugin ofgem --dry-run
--plugin ofgem --plugin openmeteo --execute --parallelism 2
```

## Minimum developer verification

1. run the complete reactor unit suite on the changed branch;
2. verify compilation/tests on JDK 27 (the currently enforced minimum) before release;
3. smoke-test the GUI from `opendata-launcher` on the current JDK 27 development environment;
4. list registered plugins and inspect at least one plugin detail;
5. run each of the six provider plugins in a controlled dry run;
6. run a controlled multi-plugin execution with bounded parallelism;
7. test GUI registration, state changes, details, settings, logs and Help;
8. test GUI Execute/Dry-run with the live-log completion gate;
9. test `init=true` first-run setup with disposable SQL Server credentials,
   confirm all six providers are registered disabled and review every wizard state;
10. validate documentation and render diagrams; and
11. run the SQL Server acceptance matrix for persistence/configuration changes.

## Java documentation completeness gate (ADR-0071)

Run from the repository root after updating the refactoring branch:

```powershell
java .\scripts\JavaDocumentationAudit.java
mvn -DskipTests -Dopendata.javadoc.doclint=all -Dopendata.javadoc.failOnWarnings=true javadoc:aggregate
```

The compiler-based audit examines named source types, all explicit methods and
constructors (including private, package-private, anonymous-class methods and tests),
module descriptors and all production package descriptors. It reports file/line and
exits nonzero for absent or empty comments or parse errors. Implicit constructors,
record accessors and generated methods are not explicit source declarations. The
strict Javadoc run additionally checks link/markup and documentation tags. Neither
check establishes semantic accuracy by itself: review the descriptions and examples.
Resolve every finding before closing Phase 7.11. Normal build defaults remain unchanged
until the historical documentation baseline has been made clean.

## Documentation build

```powershell
. .\scripts\Invoke-Documentation.ps1
Invoke-Documentation -ProjectRoot $PWD -Action Test -FailOnWarning
Invoke-Documentation -ProjectRoot $PWD -Action All -RenderDiagrams
```
