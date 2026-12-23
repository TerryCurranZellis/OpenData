# High-Level Architecture

**Document ID:** ARCH-003  
**Version:** 4.6.0  
**Status:** Current four-module architecture (ADR-0071 and ADR-0075)  
**Baseline date:** 10 November 2026  
**Compiler target:** Java 24  
**Build JDK:** 27+  
**Provisional runtime minimum:** Java 25

---

OpenData is a modular monolith: one Maven reactor and one application JVM, with
one consolidated provider JAR and explicit compile-time dependency boundaries.

## Reactor modules

| Module | Responsibility | Internal dependencies |
|---|---|---|
| `opendata-api` | Plugin, configuration, database, parsing and transport contracts; JDK-only foundation and JDBC helpers | None |
| `opendata-core` | JavaFX/CLI, first-run setup, plugin registry, execution coordination, SQL Server resources, logging and library-backed parsing/transport services | API only |
| `opendata-plugins` | One JAR for six providers and electricity/Octopus support packages | API only |
| `opendata-launcher` | Executable launcher JAR and application classpath only | Core, provider implementations (API transitively) |

No Core compilation or Maven runtime dependency points to any provider plugin. The launcher owns assembly, so Core remains provider-neutral.

## Principal components

| Component | Responsibility |
|---|---|
| `OpenData` | Entry point, `init` switch, GUI/CLI selection and final logging |
| `InitialisationWizard` | SQL Server and AES key setup screens with background progress |
| `InitialisationService` / `SqlServerInitialiser` | Provision schema, login, plugin registration and bootstrap credentials |
| `CommandLineArgumentsProcessor` | Parses CLI operations, validation, help and aliases |
| `JdbcPluginRegistry` | Authoritative registered metadata and enablement |
| `PropertiesPluginDefinitionLoader` | Resolves typed plugin definitions |
| `PluginExecutionCoordinator` | Bounded concurrency, audit, run context and results |
| `ReflectionPluginFactory` | Instantiates plugins named in registered metadata |
| `SQLServerResource` | Database pooling and SQL Server access |
| `PluginExecutionContext` | Supplies API-typed parser, HTTP, HTML discovery, PDF, database and run services to providers |
| `opendata-launcher` | Assembles all six provider classes, SQL resources and catalogue entries at runtime |

## Deployment and testing

A single launcher classpath carries provider implementations and resources
while application Core depends only on API. Packaged-plugin integration tests
live in Plugins, using a test-scoped Core dependency; Launcher contains no tests. Normal `mvn clean verify` requires JDK 27 or
later (bytecode target Java 24). Checkstyle, SpotBugs and both dependency
convergence and upper-bound rules are strict verification gates.

![Component architecture](../diagrams/generated/component-architecture.svg)
