# OpenData

Documentation version: **4.5.0**.xml`).

OpenData is a modular Java application targeting Java 24 bytecode and currently requiring JDK 27 for full Maven builds for acquiring, validating, and loading
OpenData sources through a shared framework, a JavaFX desktop interface, and a
command-line entry point.

## Maven modules

| Module | Responsibility |
|---|---|
| `opendata-api` | Shared plugin contracts, immutable configuration records, database interfaces, exception hierarchy and JDK-only validation, formatting, filesystem and JDBC helpers, parsing and transport contracts |
| `opendata-core` | JavaFX/CLI, first-run setup, execution orchestration, SQL Server infrastructure; depends on API only |
| `opendata-plugins` | Single JAR containing all six independently executable plugins and provider-family support |
| `opendata-launcher` | Executable launcher JAR and runtime assembly only |

All six providers (Ofgem, OpenMeteo, Octopus, Octopus Adjustment, Electric Demand
and Electric Supply) share the `opendata-plugins` Maven project and a single
classpath catalogue, but remain independently selectable. Octopus and electricity
share family-specific packages. The four reactor modules are API, Core, Plugins and Launcher. The former Common module
was retired in ADR-0071 P7-C09B; reusable JDK-only helpers belong to API and shared
third-party service implementations belong to Core. Core and Plugins depend on API,
not on each other. Launcher assembles the runtime only. Plugins owns packaged-provider integration tests, with Core available in test scope only; Core owns framework and repository architecture tests.

## New in version 4: first-run configuration

Set `init=true` in `config/application.properties` or use the packaged
first-run defaults, and start OpenData with a graphical desktop. The JavaFX
wizard provisions SQL Server, registers all discovered plugins **disabled**,
and saves encrypted settings with `init=false` at completion. Administrator
SQL credentials are not stored. See the
[First-run guide](docs/guides/first-run-initialisation.md).

Existing version 3 users should migrate their bootstrap file rather than
reinitialize a live database. Runtime compatibility must be verified against the JavaFX dependencies for the selected release.

## Build

Prerequisites:

- JDK 27 or later for the full reactor build (as enforced by the root Maven POM; `maven.compiler.release` remains 24)
- Maven 3.9 or later

Run the full reactor build from the repository root:

```powershell
mvn -Dquality.failOnViolation=true clean verify
```

The reactor verifies the shared modules, application, provider plugins, and
provider-family support together. The consolidated provider project can also be selected with
its required dependencies, for example:

```powershell
mvn -pl opendata-plugins -am verify
```

Older JDKs may still be used for limited compilation checks of the non-JavaFX
modules, but the full reactor currently requires JDK 27 or later.

To launch a complete plugin-capable application from the repository root, install
the reactor artifacts and run the launcher:

```powershell
mvn clean install
mvn -pl opendata-launcher exec:java
```

Launch with a desktop JavaFX session when `init=true`. Running `opendata-core` alone
no longer bundles provider JARs; use the launcher for normal application execution.

## Documentation

Use the [documentation index](docs/DOCUMENTATION-INDEX.md) for the maintained
manual set and the [developer guide](docs/development/README.md) for build,
module, and contribution guidance.


## Historic electricity plugins (NESO)

Two independent plugins: `electric-demand` and `electric-supply`. See [electricity plugin guide](docs/electricity-plugins.md).

## Code quality and architectural review

The current reactor runs strict Checkstyle, SpotBugs and test verification:

```powershell
mvn -Dquality.failOnViolation=true clean verify
```

The earlier module-boundary migration is documented in the
[4.1.0 module-boundary review](docs/architecture/031-module-boundaries-4.1-review.md).
The current Maven reactor includes `opendata-launcher` and isolates Core from
provider implementations. The checked-in Core POM selects JavaFX 27; verify
runtime support and GUI acceptance with the actual release JDK before distribution.

For first-time users, see the [OpenData User Guide](docs/end-user-guide/README.md).

To generate all five maintained manuals, use
`./scripts/Build-Documentation.ps1 -Document All -Format All -RenderDiagrams`.
HTML and DOCX need Pandoc, PDF also needs the configured XeLaTeX/SVG tools,
and CHM needs Microsoft HTML Help Workshop on Windows.
