# Dependency Rules

**Document ID:** ARCH-005  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Compiler release:** 24; build JDK 27; provisional runtime minimum 25

---

## Mandatory production module boundaries

| Consumer | Permitted dependencies | Forbidden dependencies |
|---|---|---|
| `opendata-api` | JDK only in production | Every sibling OpenData module |
| `opendata-core` | API and external libraries | Plugins and Launcher |
| `opendata-plugins` | API and provider-specific external libraries | Core and Launcher |
| `opendata-launcher` | Core, API and Plugins | No reverse dependency into Launcher |

Runtime-scoped dependencies are **still dependencies**: they are not permitted
in Core merely because they are declared with `<scope>runtime</scope>`.
Only the launcher may assemble the provider implementation JAR for production.

For testing only, Plugins may declare Core with `<scope>test</scope>` to exercise
real shared services with providers. No other reverse dependency is permitted.
API and Core never depend on Plugins; Launcher owns no test sources.

The provider-neutral plugin factory loads the implementation class named in
metadata, but it does not import provider implementation types. Provider
registrars are discovered from their conventional class names and packaged
resources using interfaces defined in API.

## Additional code rules

- CLI and JavaFX presentation code delegate database access and execution to
  application services.
- Provider-to-provider implementation references are not permitted; shared family-specific packages may be reused within Plugins.
- Provider-specific SQL and transaction logic belongs in provider-owned load
  repositories; API supplies reusable JDK-only JDBC helpers. Core supplies library-backed shared services via API contracts.
- Dry-run execution must not write provider data, normal run-audit rows or
  final archives.
- Configuration and provider data models should prefer immutable records.
- JDBC resources, streams, workbooks and parsers must have bounded lifetimes.
- Secrets must not appear in logs, committed source or plugin definitions.

## Verification

`opendata-core` contains `ModuleBoundariesTest`, which checks POM
declarations, Java imports, the API and Core module descriptors, the exact four-module reactor,
unique production package and compilation-unit ownership, JDK-only API dependencies,
and shared foundation and selected provider-policy ownership. Test packages may
intentionally overlap under the classpath integration-test exception. Run the full
reactor with strict Checkstyle, SpotBugs and tests:

```powershell
mvn -Dquality.failOnViolation=true clean verify
```

For implementation history and remaining environment checks, see
[4.1.0 module-boundary review](031-module-boundaries-4.1-review.md).

![Principal Maven dependency boundaries](../diagrams/generated/package-dependencies.svg)
