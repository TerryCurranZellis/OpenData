# Local Build, Test and Run

**Document ID:** DEV-BUILD-001  
**Version:** 4.6.0  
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
SpotBugs, JaCoCo and dependency-analysis configuration. Javadoc is a separate root aggregate gate. Checkstyle, SpotBugs and dependency analysis are strict on this branch;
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

## Java documentation completeness gate (ADR-0075)

Run from the repository root after updating the refactoring branch:

```powershell
java .\scripts\JavaDocumentationAudit.java
mvn -DskipTests -Dopendata.javadoc.doclint=all -Dopendata.javadoc.failOnWarnings=true javadoc:aggregate
```

The compiler-based audit examines named source types, explicit fields and enum
constants, methods and constructors (including private, package-private,
anonymous-class methods and tests), module descriptors and production package
descriptors. It exits nonzero for absent or empty comments or parse errors.
Record components are documented on their record. The strict aggregate additionally
checks implicit constructors, tags, links and markup. Declare and document default
constructors where appropriate without changing accessibility. Both checks must
report zero findings/warnings/errors; review semantic accuracy separately.
Generate only the unified root production Javadoc, not individual module reports.
For final release evidence use a clean checkout/build so previous generated output
cannot mask the need for regeneration. The root POM reports up to 1000 warnings
without weakening DocLint.

## Verify the copyable Java examples

After a successful reactor build, compile each documentation example separately
against the API classes only. No Core, Common or provider classpath is needed.
This detects obsolete imports, missing API methods and source Javadoc defects
without registering either example or generating separate module Javadocs.

```powershell
$api = (Resolve-Path .\opendata-api\target\classes).Path
foreach ($name in 'examples/example-plugin', 'templates/plugin-java') {
    $src = @(Get-ChildItem "docs/$name/src/main/java" -Recurse -Filter '*.java' -File |
        ForEach-Object FullName)
    if ($src.Count -eq 0) { throw "No example sources: $name" }
    $out = Join-Path $PWD "target/documentation-examples/$name"
    New-Item -ItemType Directory -Force -Path $out | Out-Null
    javac --release 24 -encoding UTF-8 -Xlint:all "-Xdoclint:all/private" `
        -Werror -classpath $api -d $out @src
    if ($LASTEXITCODE -ne 0) { throw "Example compilation failed: $name" }
}
```

The two examples intentionally have overlapping class names, so never compile
them into one output directory. Compilation is a separate documentation gate,
not a substitute for provider integration tests. CI checks the same API-only
boundary.

## Documentation build

```powershell
. .\scripts\Invoke-Documentation.ps1
Invoke-Documentation -ProjectRoot $PWD -Action Clean
Invoke-Documentation -ProjectRoot $PWD -Action All -RenderDiagrams -FailOnWarning
.\scripts\Test-DocumentationOutputs.ps1
.\scripts\Test-DocumentationPresentation.ps1
```

All five manifests must generate HTML, DOCX, PDF and CHM (20 manuals).
The output test checks format signatures, DOCX XML parts and SHA-256 hashes;
it does not replace review in Word, a PDF viewer, a browser and Windows Help.
Keep build/validation logs. A clean build deliberately removes previous manual
outputs; retain required historical evidence elsewhere before cleaning.
