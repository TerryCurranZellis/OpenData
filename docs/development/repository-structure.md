# Repository Structure

**Document ID:** DEV-REPOSITORY-001  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026

---

![OpenData repository structure](../diagrams/generated/repository-structure.svg)

## Top-level layout

| Path | Purpose |
|---|---|
| `opendata-api` | Plugin contracts, common exceptions, validation/formatting primitives, immutable configuration records and database resource interfaces |
| `opendata-core` | GUI/CLI, first-run setup, orchestration and SQL Server infrastructure; depends on API, not providers |
| `opendata-plugins` | One JAR for six providers and shared NESO/Octopus packages; each plugin retains code, tests, definition and SQL scripts |
| `opendata-launcher` | Executable launcher JAR and runtime classpath assembly only |
| `sql` | Ordered SQL Server installation, schemas, permissions and verification |
| `docs` | Authoritative Markdown, PlantUML, manifests, examples and templates |
| `config` | Documentation and code-quality configuration |
| `scripts` | Build, documentation, certificate, quality and release automation |
| `.github/workflows` | Build, documentation and release workflows |
| `tools` | Local third-party tool placement guidance |

## Module layout

API, Core and Plugins use the standard layout (Launcher contains production startup source only):

```text
src/main/java
src/main/resources
src/test/java
```

JUnit-only API tests live in API; Core also owns Mockito-based regression tests for API JDBC helpers to avoid adding Mockito to API. `opendata-core` owns application and plugin-registry unit tests;
Plugins owns all provider implementation and packaged-catalogue integration tests (Core is test-scoped only). Core owns repository architecture/Javadoc tests; Launcher owns no tests.

## Java ownership

The split source tree keeps one logical package namespace below
`com.towermarsh.opendata`, but package ownership is now module-specific:

- `opendata-api`: `config.model`, `database`, `exception`, `foundation`, `domain.energy`, `domain.weather`, `parsing`, `transport`, `validation`, `plugin`
- `opendata-core`: root/app entry points, runtime `config`, `core.database`, `core.database.audit`, `discovery`, `download`, `etl`, `gui`, `core.logging`, `model`, `parser`, `setup` and `core.plugin`
- `opendata-plugins`: provider packages below `plugin.<plugin-id>`, each with a root containing the entry point, `RegisterPlugin`, configuration, initialisation and finalisation, plus `extract`, `transform` and `load` subpackages
- shared NESO/electricity and Octopus implementation helpers live in shared Java packages `plugin.electric` and `plugin.octopus.common` in `opendata-plugins`

Provider-specific code remains below:

```text
com.towermarsh.opendata.plugin.<plugin-id>
```

The provider plugin package structure remains:

![Provider plugin package structure](../diagrams/generated/plugin-package-structure.svg)

`docs/templates/plugin-java` is the structural template for new provider code.
`docs/examples/example-plugin` is a compact copyable API example including
registry and properties snippets. Neither tree is compiled by Maven, so example
changes require an explicit temporary compile check.
