# Developer Documentation

**Document ID:** DEV-INDEX-001  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Minimum Java version:** 24

---

## Development baseline

- Full Maven build JDK: **27 or later**, enforced by the checked-in root POM; bytecode compilation target is 24.
- Current development JDK: 27.
- Current development IDE: Apache NetBeans 31.
- Maven: 3.9 or later.
- OpenData is one Maven reactor with `opendata-api`,
  `opendata-core`, `opendata-plugins` and a separate executable
  `opendata-launcher` module. The launcher assembles the consolidated provider JAR
  without making Core depend on provider implementations. Common has been retired.

## Start here

- [Repository structure](repository-structure.md)
- [Local build, test and run](local-build-test-run.md)
- [JavaFX GUI architecture](javafx-gui-architecture.md)
- [Historical GUI 3.0 final acceptance checklist](gui-v3.0-final-acceptance-checklist.md)
- [4.1 module-boundary review](../architecture/031-module-boundaries-4.1-review.md)
- [GUI screenshot plan](gui-screenshot-plan.md)
- [Java quality guide](Java-Quality-Guide.md)
- [Dependency management](dependency-management.md)
- [Build, CI and release guide](Build-CI-and-Release-Guide.md)
- [Release and versioning](release-and-versioning.md)

## Extending OpenData

- [Adding a plugin](../guides/adding-a-plugin.md)
- [Shared validation and JDBC reference](../reference/shared-validation-and-jdbc-reference.md)
- [Shared validation and JDBC architecture](../architecture/028-shared-validation-and-jdbc-infrastructure.md)
- [Adding a CSV plugin](../guides/adding-a-csv-plugin.md)
- [Adding a JSON plugin](../guides/adding-a-json-plugin.md)
- [Adding an Excel plugin](../guides/adding-an-excel-plugin.md)
- [Adding HTML link discovery](../guides/adding-html-link-discovery.md)
- [Plugin API reference](../reference/plugin-api-reference.md)
- [Plugin properties reference](../reference/plugin-properties-reference.md)
- [Java plugin template](../templates/plugin-java/README.md)
- [Compact example plugin](../examples/example-plugin/README.md)

## Engineering rules

- [Project standards](../standards/README.md)
- [Architecture decisions](../decisions/README.md)
- [Architecture manual](../architecture/ARCHITECTURE.md)

OpenData remains a modular monolith and a single release train, but the source
is now distributed across module-specific Maven projects. A framework or plugin
change can span multiple modules, registration properties, SQL, tests,
documentation, and ADRs when it creates a durable architectural decision.

Every production package containing Java types must have `package-info.java` in
its owning module. Compile the example and template separately against API
only using the [local build instructions](local-build-test-run.md). Package pages must describe only the types actually compiled
from that module.

## Phase 7 completion

- [Final consolidation and acceptance evidence](phase-7-p7-c11-validation-and-closure.md)
- [Shared parser and transport contracts](../reference/plugin-api-reference.md)

## Mandatory local verification

Run `mvn clean verify` with JDK 27 or later. Checkstyle and SpotBugs are
configured to fail on detected violations; the CI equivalent explicitly sets
`-Dquality.failOnViolation=true`. Tests requiring all six providers in the Plugins JAR
run in `opendata-plugins` with a test-scoped Core dependency; Launcher has no tests.
Run the Java documentation audit and strict aggregate Javadoc described in the
local build guide for ADR-0075 acceptance.
