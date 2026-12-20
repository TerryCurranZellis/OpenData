# ADR-0067 — Use an executable Java launcher module

**Documentation version:** 4.0.0  
**Application version:** 4.4.0  
**Status:** Accepted; launcher startup validated by maintainer; full acceptance pending  
**Date:** 6 December 2026  
**Decision owners:** OpenData maintainers

## Context

ADR-0064 consolidated the six provider implementations into the `opendata-plugins` JAR and introduced a POM-only `opendata-launcher` assembly. Core retains its API-only internal dependency.

Launching `opendata-core` directly from NetBeans omitted `opendata-common` and `opendata-plugins` from the runtime classpath. Plugin registration succeeded, but execution of OpenMeteo failed with `ClassNotFoundException` for `com.towermarsh.opendata.plugin.openmeteo.OpenMeteoPlugin`. The diagnostic output showed no module path and no provider JAR on the application classpath.

The existing `ReflectionPluginFactory` already uses the thread context class loader. The provider implementation and its configured class name were confirmed in the source. The POM-only launcher declares the required runtime dependencies but NetBeans does not expose its normal Java Run action.

## Decision

Convert `opendata-launcher` from POM packaging to JAR packaging and provide the Java application entry point `com.towermarsh.opendata.launcher.OpenDataLauncher`, delegating to `com.towermarsh.opendata.OpenData.main(String[])` and forwarding all arguments unchanged.

Use the launcher for normal CLI and GUI execution and as the main project in NetBeans. Keep application lifecycle, configuration, logging, plugin registration and execution in Core; the launcher is responsible only for runtime assembly and startup.

Retain the following internal Maven dependencies:

| Module | Internal dependencies | Scope |
|---|---|---|
| `opendata-api` | None | — |
| `opendata-core` | API | Compile |
| `opendata-common` | API | Compile |
| `opendata-plugins` | API, Common | Compile |
| `opendata-launcher` | Core | Compile |
| `opendata-launcher` | Common, Plugins | Runtime |

Do not introduce a Core dependency on Common, Plugins or Launcher. Retain the existing reflection-based factory and thread context class loader. No separate plugin class loader is required for the consolidated runtime.

This decision supersedes only the POM-only launcher provision of [ADR-0064](ADR-0064-consolidated-plugin-module.md). Provider consolidation and stable plugin IDs remain unchanged.

## Consequences

### Positive

- The complete runtime includes the consolidated provider JAR and its dependencies.
- NetBeans recognises the launcher as a Java application project, enabling normal execution and supporting standard debugging workflows.
- Core remains independent of provider implementations.
- CLI and GUI use a common entry point without duplicating application logic.
- **Superseded by the 4.5.1 test-ownership amendment to ADR-0071:** Launcher owns no tests; provider integration tests are owned by Plugins, and architecture checks by Core.

### Negative or limiting

- Direct execution of Core alone does not provide a complete plugin runtime.
- The launcher introduces a small additional JAR and requires updated execution and distribution instructions.
- A launcher JAR is not automatically a self-contained executable distribution; dependencies must remain available at runtime.
- External plugin installation without changing the runtime classpath is not provided by this decision.

## Alternatives considered

### Retain the POM-only launcher and use custom Maven actions

This preserves the existing assembly but requires custom IDE actions and does not provide the ordinary Java project execution experience. Rejected in favour of a Java entry point.

### Add provider runtime dependencies directly to Core

This would make direct Core execution possible but couple Core's runtime assembly to the provider implementation module. Rejected to preserve the established dependency boundary.

### Introduce a dedicated dynamic plugin class loader

This would support a more flexible external plugin directory but introduces class-loader lifecycle, dependency visibility and isolation concerns. It is unnecessary for the current consolidated provider runtime and is deferred unless external plugin installation becomes a separate requirement.

## Implementation notes

- Change launcher packaging to `jar` and configure `exec-maven-plugin` to use `com.towermarsh.opendata.launcher.OpenDataLauncher` with runtime classpath scope.
- Review explicit test compilation and Surefire execution bindings to avoid duplicate execution under the standard JAR lifecycle.
- Preserve the OpenData root as the application working directory so relative configuration, logs and data paths resolve consistently.
- Use `opendata-launcher` as the NetBeans main project. Update README, architecture diagrams, build and execution guides, and distribution scripts that still assume a POM-only launcher or direct Core startup.
- Remove temporary classpath diagnostics from `ReflectionPluginFactory` after troubleshooting.
- Retain application version 4.4.0 and documentation version 4.0.0 in accordance with ADR-0064.

From the repository root, following a successful reactor installation:

```powershell
mvn clean install
mvn -pl opendata-launcher exec:java "-Dexec.args=--gui"
mvn -pl opendata-launcher exec:java "-Dexec.args=--plugin openmeteo --execute --dry-run"
```

### Acceptance and validation

- [x] Maintainer reports that the executable launcher project works in NetBeans.
- [ ] Confirm a clean reactor build and provider integration tests in Plugins, including provider class resolution and construction.
- [ ] Verify CLI and GUI execution, argument forwarding and root-relative configuration paths.
- [ ] Verify OpenMeteo dry-run and execution of all six registered plugins, individually and concurrently.
- [ ] Verify debugging across Core, Common and Plugins.
- [ ] Verify live SQL Server operation and Windows distribution startup.
- [ ] Update the ADR register and affected documentation and packaging instructions.

The original branch POMs and factory were inspected; the maintainer's local launcher changes have not been independently inspected or executed. Full build and runtime acceptance remain pending.
