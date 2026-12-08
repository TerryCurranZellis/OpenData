# Repository Structure

**Document ID:** DEV-REPOSITORY-001  
**Version:** 4.0.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026

---

![OpenData repository structure](../diagrams/generated/repository-structure.svg)

## Top-level layout

| Path | Purpose |
|---|---|
| `opendata-api` | Plugin contracts, common exceptions, validation/formatting primitives, immutable configuration records and database resource interfaces |
| `opendata-common` | JDBC helpers and provider-oriented reusable support; legacy utility adapters remain for compatibility |
| `opendata-core` | GUI/CLI, first-run setup, orchestration and SQL Server infrastructure; depends on API, not Common or providers |
| `opendata-plugins` | One JAR for six providers and shared NESO/Octopus packages; each plugin retains code, tests, definition and SQL scripts |
| `opendata-launcher` | Executable launcher JAR, runtime classpath assembly and provider-resource integration tests |
| `sql` | Ordered SQL Server installation, schemas, permissions and verification |
| `docs` | Authoritative Markdown, PlantUML, manifests, examples and templates |
| `config` | Documentation and code-quality configuration |
| `scripts` | Build, documentation, certificate, quality and release automation |
| `.github/workflows` | Build, documentation and release workflows |
| `tools` | Local third-party tool placement guidance |

## Module layout

Each Maven module uses the standard layout:

```text
src/main/java
src/main/resources
src/test/java
```

Tests must live with the module that owns the production code they verify.
`opendata-common` owns the shared JDBC, validation, exception, and reusable
support tests; `opendata-core` owns application and plugin-registry unit tests;
`opendata-launcher` owns tests requiring the packaged plugin catalogue; Plugins owns all six provider implementation tests.

## Java ownership

The split source tree keeps one logical package namespace below
`com.towermarsh.opendata`, but package ownership is now module-specific:

- `opendata-api`: `config.model`, `database`, `exception`, `foundation`, `plugin`
- `opendata-common`: `common.database`, `common.database.jdbc`, `common.logging`, `download.strategy`, `util`, `validation` (legacy or provider-oriented)
- `opendata-core`: root/app entry points, runtime `config`, `database.audit`, `discovery`, `download`, `etl`, `gui`, `logging`, `model`, `parser`, and provider-neutral plugin-registry/orchestration classes
- `opendata-plugins`: provider packages below `plugin.<plugin-id>`, each with a root containing the entry point, `RegisterPlugin`, configuration, initialisation and finalisation, plus `extract`, `transform` and `load` subpackages (optional `transform.model` and `transform.validate`)
- shared NESO/electricity and Octopus implementation helpers live in shared Java packages `plugin.neso` and `plugin.octopus.common` in `opendata-plugins`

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
