# OpenData 4.5.0 — 11 December 2026

Release baseline: ADR-0069 shared identity, timeout/retry defaults, DataValues, FileOperations, shared persistence results and SQL names; four-package provider layout and configuration catalogue workflows under ADR-0070. All five Maven modules and the parent use 4.5.0. JDK 27 build, compiler release 24. Strict build, live acceptance, generated manuals and Javadoc remain release gates. See [release record](docs/release/Release-4.5.0.md).

---

## 4.5.1 — ADR-0074 maintenance (20 December 2026)

- Centralised 39 library/build-tool version properties, 29 managed dependency coordinates and 20 managed Maven plugins in the parent POM without upgrading libraries.
- Aligned Commons Pool2 and Commons Logging to their previously selected versions; removed child version overrides and redundant lifecycle declarations.
- Added Maven Enforcer convergence and upper-bound checks and four Core POM ownership tests. Phase 6 Windows validation: 506 tests passed, zero conflicts or quality findings; Linux CI and Javadoc checks passed.
- Recorded Java 24 compiler, JDK 27 build and provisional Java 25 runtime requirements separately; updated packaging prerequisite and current guides. ADR-0074 implementation completed; final release acceptance remains outstanding. Maven coordinates remain 4.5.0.
- JDBC preview update considered separately; no dependency version changes.

## [4.0.0] - 2026-11-07

## 4.4.0 — provider consolidation

- Consolidated all six executable plugins into one JAR, preserving IDs and resources.
- Extracted shared generic CSV/JDBC/file processing and validation helpers.
- Aligned Java parameter/local-variable conventions and updated documentation (version 4.0.0).
- Retained the POM-only launcher and integration tests; full build and live acceptance pending.


### Added

- `init=true` deployment property invokes the first-run JavaFX database and plugin wizard.
- SQL Server database, login, core tables and provider schema provisioning.
- Automatic discovery/registration of all plugins in disabled state.
- AES key-file creation and `security.aes-key-file` loaded from application properties.
- JPMS descriptors for API and core, new setup services, tests and version 4 documentation.

### Changed

- Bootstrap settings now live in writable `<working-directory>/config/application.properties`.
- Startup detects the init flag before requiring SQL Server or encrypted credentials.
- `init=false` is written only after successful setup, through an atomic property-file replacement.
- All Maven module versions and application metadata updated to 4.0.0.

### Deprecated

- `opendata.config.key-file` JVM property and `OPENDATA_CONFIG_KEY_FILE`
  environment-variable AES-key fallbacks. Use `security.aes-key-file` in the
  deployment `config/application.properties` file instead.

### Verification

- Local JDK 21 API module compilation; full JDK 24+ Maven, JavaFX and live SQL
  Server verification is pending.

# Changelog

All notable OpenData changes are recorded here. The project follows semantic
versioning for published releases; an unreleased development baseline can still
contain release blockers.

## [3.1.0] - Release candidate, not yet tagged

### Added

- `electric-demand` and `electric-supply` plugins follow the initialise, extract, transform, load, finalise steps.
- `PluginRegistrar` (`opendata-api`) and a `RegisterPlugin` class in every plugin: registering a plugin creates its schema and tables from `sql/plugins/<id>.sql`. `sql/004`, `005`, `007`, `007a`, `011`, `01` and `02` are replaced by these scripts.
- Failed plugin runs record the failing step, the full cause chain with SQL state and error codes, and key stack frames in `core.PluginRun.ErrorMessage`; the stack trace is logged.
- Octopus extract logs the expected file pattern and the number of ignored files when nothing matches.
- Split the source tree into `opendata-api`, `opendata-common`, and `opendata-core` Maven modules while retaining one reactor build.
- Added module-local build verification to `opendata-api` and `opendata-common`, including Java/Maven enforcement, Surefire, Checkstyle, SpotBugs, JaCoCo, Javadoc, and dependency analysis.
- Added new package-level Javadocs for split API/common packages and ADRs covering module boundaries, module-local build verification, and test ownership.

### Changed

- The reactor is now `opendata-api`, `opendata-common` and `opendata-core` only. All plugins moved into `opendata-core` with a single `config/plugins/index.properties`; this fixes `octopus-adjustment`, `electric-demand` and `electric-supply` not being found or registrable.
- Fixed the Octopus adjustment extract log message (wrong format arguments).
- Corrected the reactor module list to build the `opendata-api` directory.
- Renamed the old `OpenDataPluginSupport` core dependency reference to `OpenData Common` (`opendata-common`).
- Moved shared JDBC, validation, and HTML link resolver tests into `opendata-common` so tests are owned by the module that compiles the production code.
- Updated repository, architecture, and developer documentation to describe the three-module layout.

## [3.0.0] - Release candidate, not yet tagged

### Added

- JavaFX startup splash with a five-second minimum display before the GUI main window.
- JavaFX main table backed by the persistent plugin registry and latest plugin-run audit.
- Asynchronous GUI plugin loading through a controller/service boundary so SQL Server I/O does not block the JavaFX application thread.
- JavaFX plugin administration for Register, Register from File, Enable, Disable and Unregister.
- JavaFX Plugin Detail dialog backed by the persistent plugin configuration store, with sensitive values masked.
- Read-only JavaFX Settings/Preferences dialog showing effective application configuration without exposing the database password.
- Scrollable JavaFX viewer for the current rotating OpenData JUL log.
- Built-in JavaFX fallback Help window and JavaFX About dialog, including the standalone `--about` command.
- JavaFX Execute and Dry-run actions with selection confirmation, background plugin execution and automatic main-table refresh.
- Modal live execution-log window with a completion-gated Close button and batched thread-safe JUL-to-JavaFX streaming.
- Configuration-folder discovery of unregistered plugin `.properties` definitions with validation and confirmation before registration.
- JavaFX `FileChooser` registration for plugin definitions outside the normal configuration folder.
- Supported JavaFX GUI launcher in `com.towermarsh.opendata.gui`.
- Persistent SQL Server plugin registry in `core.plugin_registry`.
- Command-line plugin administration: `--register`, `--unregister`/`--remove`,
  `--enable`, `--disable` and `--list-plugins`.
- Repeated `--plugin` selection and `--plugin all` support across runs and
  administration commands.
- External single-plugin registration with
  `--plugin <id> --register --file <filename>`.
- `--verbose` and bounded `--parallelism 1-64` validation for the expanded CLI.
- New `-n` short option for `--dry-run`; `-d` is reserved for `--disable`.
- Explicit `--execute` / `-x` execution authorisation required for normal plugin
  execution; `--dry-run` / `-n` independently authorises a non-writing run.
- Unix-style `opendata(1)` manual page source in `docs/reference/opendata.1`.
- SQL migration and grants for persistent plugin metadata/status.

### Changed

- The minimum supported Java runtime is now Java 24; GitHub build and release workflows verify on Java 24.
- The supported desktop interface is JavaFX; the obsolete Swing presentation package has been removed from the merged Version 3.0.0 baseline.
- The JavaFX GUI and standalone `--about` command use the JavaFX About presentation and no longer depend on legacy Swing UI helpers.
- `LoggingManager` exposes the active log directory and a non-destructive handler flush for GUI log viewing.
- Explicit plugin-id selection is shared between CLI and JavaFX through `PluginSelectionResolver`, preserving enabled-plugin validation.
- Selecting `--plugin <id|all>` no longer starts execution by itself. Normal
  execution requires `--execute`/`-x`; dry-run execution uses `--dry-run`/`-n`.
- `--execute` is rejected with register, unregister/remove, enable and disable
  administration operations.
- Normal execution now selects only plugins that are both registered and
  enabled in SQL Server.
- Packaged classpath plugin definitions are a registration catalogue rather than
  the authoritative runtime registry.
- `--file` is no longer a run-time override; it is accepted only for registering
  one named plugin.
- Octopus dry run no longer reads the processed-file ledger and is compatible
  with the framework's unavailable dry-run database resource.
- Obsolete override configuration classes and tests were removed.

### Planned or under evaluation

- Remove tracked deployment secrets/private keys and establish key rotation.
- Validate SQL Server certificate trust and least-privilege deployment.
- Replace or explicitly approve the preview SQL Server JDBC dependency.
- Produce and verify a self-contained executable distribution.
- Evaluate, separately, whether an Octopus API can support authorised statement
  acquisition; no such feature is implemented.

## [2.0.0] - Release candidate, not yet tagged

### Added

- Database-backed application and plugin configuration registration.
- RSA OAEP encryption/decryption of the bootstrap database password.
- Common `initialise`, `extract`, `transform`, `load`, `finalise` plugin flow.
- Bounded parallel plugin execution and contextual JUL logging.
- Local Octopus PDF discovery, filename/SHA-256 completion ledger,
  transactional load and post-commit archive.
- Manifest-driven Technical, Administrator, Developer and API manuals.
- Expanded architecture, operations, developer, governance and release evidence
  documentation.

### Known limitations

- Tracked development credential/private-key artifacts must not be used for
  production.
- The intended environment-variable keystore password route is defective.
- Development SQL Server configuration does not validate the server certificate.
- `mssql-jdbc` is currently a preview version.
- Executable JAR packaging has not been proven.

## [1.0.0] - 29 July 2026

Initial documented public baseline with the core framework, Ofgem and OpenMeteo
plugins, SQL Server persistence, dry-run support and documentation automation.
This release record is historical and does not describe the current 2.0.0 code.

[1.0.0]: https://github.com/TerryCurranZellis/OpenData/releases/tag/v1.0.0


## Electricity plugins (unreleased)

Added separate NESO historic electric-demand and electric-supply plugins, two database tables, Maven modules, tests, source attribution and documentation.
