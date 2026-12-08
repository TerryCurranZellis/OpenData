# Package Structure

**Document ID:** ARCH-004  
**Version:** 4.0.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Minimum Java version:** 24

---

## Canonical ownership

| Module | Package / area | Responsibility |
|---|---|---|
| `opendata-api` | `config.model` | Immutable endpoint, property and configuration contracts |
| `opendata-api` | `database` | JDBC resource contract, database exceptions and `SqlBatchParser` |
| `opendata-api` | `exception` | Shared checked application, plugin and validation exceptions |
| `opendata-api` | `foundation` | Validation rules, duration formatting, cause messages and discovery normalisation |
| `opendata-api` | `plugin` | `OpenDataPlugin`, `PluginRegistrar`, descriptor, metrics, context and log scope |
| `opendata-common` | `common.database`, `common.database.jdbc`, `common.csv` | Reusable provider database helpers and compatibility adapters |
| `opendata-common` | `download.strategy`, `util`, `validation`, `common.logging` | Provider-oriented parsing, download, validation and compatibility helpers |
| `opendata-core` | `app`, `cli`, root entry point | Application entry and CLI policy |
| `opendata-core` | `config`, `core.database`, `core.plugin` | Runtime configuration, SQL Server and execution infrastructure |
| `opendata-core` | `setup`, `gui` | First-run provisioning and JavaFX presentation |
| `opendata-core` | `download`, `discovery`, `parser`, `etl`, `core.logging` | Provider-neutral processing and runtime logging |
| `opendata-plugins` | `plugin.<provider>` | Entry point, registration, configuration, initialisation, orchestration and finalisation |
| `opendata-plugins` | `plugin.<provider>.extract`, `.transform`, `.load` | Source acquisition, data manipulation (optional `transform.model` / `transform.validate`) and persistence |
| `opendata-plugins` | `plugin.neso` | Shared NESO CKAN/CSV helpers |
| `opendata-plugins` | `plugin.octopus.common` | Shared statement extraction, models and parsing |
| `opendata-launcher` | `launcher.OpenDataLauncher`, runtime dependencies and integration tests | Executable entry point and provider classpath assembly; no core implementation code duplication |

## Runtime assembly

![Executable launcher and runtime dependencies](../diagrams/generated/launcher-runtime.svg)

## Package documentation

Every Java production package, including provider implementation and sample
packages, has a `package-info.java` describing its compiled classes,
interfaces, enums and records with Javadoc `{@link Type}` references.
A Maven regression test checks author/version tags and package file coverage.

Do not relocate a class across a module boundary without updating its Javadoc,
POM and module descriptor, package inventory, and corresponding tests.
