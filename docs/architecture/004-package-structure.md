# Package Structure

**Document ID:** ARCH-004  
**Version:** 4.6.0  
**Status:** Current 4.6.0 package ownership
**Baseline date:** 10 November 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

---

## Canonical ownership

| Module | Package / area | Responsibility |
|---|---|---|
| `opendata-api` | `config.model` | Immutable endpoint, property and configuration contracts |
| `opendata-api` | `database` | JDBC resource contract, database exceptions and `SqlBatchParser` |
| `opendata-api` | `exception` | Shared checked application, plugin and validation exceptions |
| `opendata-api` | `foundation` | Validation, date/time, duration, number and currency formatting, exact monetary precision, strict charset/BOM handling, Unicode validation, HTTP helpers, file operations and discovery normalisation |
| `opendata-api` | `domain.energy`, `domain.weather` | Shared energy classifications and WMO weather codes |
| `opendata-api` | `parsing`, `transport`, `validation` | Typed parser, HTTP/discovery and validation contracts |
| `opendata-api` | `plugin` | `OpenDataPlugin`, `PluginRegistrar`, descriptor, metrics, context and log scope |
| `opendata-core` | `app`, `cli`, root entry point | Application entry and CLI policy |
| `opendata-core` | `config`, `core.database`, `core.plugin` | Runtime configuration, SQL Server and execution infrastructure |
| `opendata-core` | `setup`, `gui` | First-run provisioning and JavaFX presentation |
| `opendata-core` | `download`, `discovery`, `parser`, `etl`, `core.logging` | Provider-neutral processing and runtime logging |
| `opendata-plugins` | `plugin.<provider>` | Entry point, registration, configuration, initialisation, orchestration and finalisation |
| `opendata-plugins` | `plugin.<provider>.extract`, `.transform`, `.load` | Source acquisition, data manipulation and persistence |
| `opendata-plugins` | `plugin.electric` | Shared NESO CKAN/CSV helpers |
| `opendata-plugins` | `plugin.octopus.common` | Shared statement extraction, models and parsing |
| `opendata-launcher` | `launcher.OpenDataLauncher` and runtime dependencies only | Executable entry point and provider classpath assembly; no core implementation code duplication |

## Runtime assembly

![Executable launcher and runtime dependencies](../diagrams/generated/launcher-runtime.svg)

## Package documentation

Every Java production package, including provider implementation and sample
packages, has a `package-info.java` describing its compiled classes,
interfaces, enums and records with Javadoc `{@link Type}` references.
Maven regression tests check author/version tags, package coverage, unique
production ownership and module boundaries. The standalone source audit
checks declarations, including fields and constructors. Strict aggregate
Javadoc checks tags, references and markup; see ARCH-018.

Do not relocate a class across a module boundary without updating its Javadoc,
POM and module descriptor, package inventory, and corresponding tests.
