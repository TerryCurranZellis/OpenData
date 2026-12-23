# Layered Architecture

**Document ID:** ARCH-006  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

---

## Logical application layers

1. **Assembly:** `opendata-launcher` places Core, API and all provider
   JARs on the runtime classpath. Nothing in those modules depends on the launcher.
2. **Presentation:** JavaFX GUI, first-run wizard and CLI command processing,
   all owned by Core.
3. **Application services:** registration, configuration, plugin selection,
   execution coordination and SQL Server provisioning, owned by Core.
4. **Contracts and foundation:** API plugin, persistence, parsing, transport,
   exception and configuration types, plus reusable JDK-only helpers.
   This layer never depends on implementation modules.
5. **Provider execution:** six independent ETL implementations and family-specific
   support packages within Plugins. Production dependencies use API, not Core.
6. **Infrastructure:** Core implements SQL Server, HTTP, HTML, CSV, JSON,
   Excel and PDF services. API owns reusable JDBC and JDK-only foundation
   mechanics; provider-specific validation and SQL stay in Plugins.

A provider receives `PluginExecutionContext` and required configuration, not
the Core application instance. It must not call the CLI, JavaFX or setup
implementation. Mutable `Workbook`, `CSVParser`, `Connection` and
`ResultSet` objects stay inside short resource scopes.

Typed immutable records cross provider stage boundaries. Generic helpers are
used only where they make behaviour clearer and preserve type safety.
