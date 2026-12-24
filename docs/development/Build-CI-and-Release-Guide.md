# Build, CI and Release Guide

**Document ID:** DEV-CI-001  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Compiler target:** Java 24  
**Build JDK:** 27+  
**Provisional application runtime minimum:** Java 25

---

![Build, documentation and release pipeline](../diagrams/generated/ci-release-pipeline.svg)

## Build environment

The full reactor enforces Maven 3.9+ and JDK 27+. Maven compilation uses
release 24; the developer baseline is JDK 27 with Apache NetBeans 31.
JavaFX 27.0.1.1 requires Java 25 or later; that is the provisional runtime
minimum, not a claim of runtime acceptance. Use JDK 27+ for jpackage as well.
Parent properties own versions, and both dependency convergence and upper-bound
checks run in all four modules.

## Local build stages

```powershell
mvn -Dquality.failOnViolation=true clean verify
```

`verify` compiles, runs unit tests and executes the configured quality/reporting
plugins. The POM defaults to strict Checkstyle, SpotBugs and dependency analysis
verification; any new finding fails the build.

## Documentation checks

```powershell
java .\scripts\JavaDocumentationAudit.java
mvn -DskipTests "-Dopendata.javadoc.doclint=all" "-Dopendata.javadoc.failOnWarnings=true" javadoc:aggregate
```

Both checks must pass with zero findings and warnings. Generate a single root
aggregate rather than individual module Javadocs. Compile both maintained
Java examples separately using the [local build guide](local-build-test-run.md)
against API only. Then build the manuals:

```powershell
. .\scripts\Invoke-Documentation.ps1
Invoke-Documentation -ProjectRoot $PWD -Action Test -FailOnWarning
Invoke-Documentation -ProjectRoot $PWD -Action All -RenderDiagrams
```

The Windows Technical User Guide CHM additionally requires Microsoft HTML Help
Workshop.

## GitHub workflows

The repository build workflow must use a JDK matching the Maven Enforcer rule (27+) to verify the current branch. The
documentation workflow validates/generated maintained manuals and the release
workflow handles tagged or manually dispatched releases according to repository
configuration.

Hosted CI does not replace SQL Server/live-provider acceptance, GUI interaction
acceptance, Windows Help verification or final distribution inspection.

## Current release preparation

A release candidate must satisfy the
[final release checklist](../release/Final-Release-Checklist.md), including:

- clean strict `mvn -Dquality.failOnViolation=true clean verify` on JDK 27+;
- separate CLI and GUI acceptance on Java 25 and the JDK 27 package runtime;
- GUI acceptance and final screenshot capture;
- CHM Help plus JavaFX fallback verification;
- clean documentation validation and diagram rendering;
- clean/repeat SQL Server installation;
- provider-level dry-run/write, rollback and idempotency evidence for all six plugins;
- confirmation that the runnable launcher includes Core, API and plugin JAR resources;
- dependency and licence review, including JavaFX;
- proof that credentials, private keys, statements and database backups are not
  present in release artifacts; and
- packaging/checksum verification.

If using the repository packaging script, create/test the intended package from
the release candidate:

```powershell
.\scripts\Build-Windows-Package.ps1 -Type app-image
```

Record the actual package layout and launch commands in release evidence. Do not
describe an artifact as self-contained until it has been tested on a clean
machine.

## Evidence retention

Retain the verified commit, Java and Maven versions, dependency report, test and
quality reports, SQL Server version/scripts, GUI acceptance results, screenshot
set, documentation outputs, checksums and release approval. Redact or exclude
secrets and customer source data.


## Historic electricity plugins (NESO)

Electric Demand and Electric Supply remain independent runtime plugins inside
`opendata-plugins`; shared NESO code is in `plugin.electric`. Run
`mvn -pl opendata-plugins -am verify` to verify the consolidated provider module.
