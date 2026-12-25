# Java Quality Guide

**Document ID:** DEV-QUALITY-001  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Compiler target:** Java 24  
**Build JDK:** 27+  
**Provisional runtime minimum:** Java 25

---

## Purpose

OpenData uses Maven tests, static analysis, dependency analysis, coverage
reporting and Javadoc generation to detect defects and maintain a measurable
quality baseline.

## Configured verification

`mvn clean verify` currently executes:

| Control | Implementation | Default enforcement |
|---|---|---|
| Compilation | Maven Compiler Plugin, `release=24` | Fails build |
| Unit tests | Maven Surefire | Fails build |
| Checkstyle | `config/quality/checkstyle.xml` | Fails build on violation |
| SpotBugs | Maximum effort, medium threshold | Fails build on detected bugs |
| JaCoCo | Test coverage report | Report only; no threshold |
| Dependency analysis | Maven Dependency Plugin | Fails on unresolved warnings |
| Dependency convergence and upper bounds | Maven Enforcer | Fails on conflicting or too-low versions |
| POM ownership | Core MavenVersionManagementTest | Fails on unmanaged declarations and local version overrides |

The 4.6.0 candidate defaults `quality.failOnViolation=true` in Maven;
Checkstyle and SpotBugs findings and dependency-analysis warnings fail the
normal verification build. PMD rules exist in the repository, but a PMD
execution is not bound to the active `verify` lifecycle.

## Commands

Standard verification:

```powershell
mvn clean verify
```

Strict static-analysis enforcement:

```powershell
mvn clean verify -Dquality.failOnViolation=true
```

Install the verified reactor artifacts, then run the source audit and one
strict root aggregate Javadoc for the mixed JPMS reactor:

```powershell
mvn -Dquality.failOnViolation=true clean install
java .\scripts\JavaDocumentationAudit.java
mvn -DskipTests "-Dopendata.javadoc.doclint=all" "-Dopendata.javadoc.failOnWarnings=true" javadoc:aggregate
```

CI runs these documentation checks after Maven verification. Individual module
Javadoc generation is not required. The aggregate includes private production
declarations; the source audit also covers test declarations. Both must be
clean. JaCoCo, test and quality reports are written beneath `target`.

## Interpreting results

A successful strict verification build confirms that the configured Checkstyle
and SpotBugs gates, Maven dependency analysis and tests passed. Review generated
reports as additional evidence; coverage reporting has no enforced minimum.

The GitHub Actions build explicitly runs
`mvn --batch-mode --no-transfer-progress -Dquality.failOnViolation=true clean verify`. Tagged release automation is not a
substitute for reviewing the reports.

## Source-quality expectations

- All production packages, including templates, have `package-info.java`
  listing classes, records, interfaces and enums with links.
- Every Java source file has `@author Terry Curran` and a Javadoc `@version`;
  modified maintenance source files use `@version 4.6.0` and retain historical `@since`.
- `JavadocInventoryTest` and `ModuleBoundariesTest` prevent regression.
- Every named type, field, constant, method and constructor requires meaningful
  Javadoc and applicable tags. Default constructors are explicit where appropriate;
  generated record accessors are not redeclared solely for documentation.
- New warnings should not be introduced merely because the historical baseline
  is advisory.
- Suppressions must be narrow, justified and reviewed.
- Direct `System.out` or `System.err` use is acceptable only at a deliberate CLI
  boundary; application diagnostics use `java.util.logging`.
- Test names should describe behaviour, not implementation mechanics.

## Current limitations

The Maven Enforcer plugin is active and requires Maven 3.9 or later and JDK 27
or later for builds. JaCoCo creates a report but no minimum coverage rule is configured.
Javadoc generation is run as a separate CI step, but is not bound as a
mandatory local `verify` goal. Author/version/package coverage is checked by
`JavadocInventoryTest`.
JAcoCo reports do not enforce a minimum coverage percentage. These are explicit baseline limitations, not claims of strict quality
gating.
