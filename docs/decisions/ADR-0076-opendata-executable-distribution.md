# ADR-0076: OpenData executable distribution

| Attribute | Value |
|---|---|
| Status | Proposed — future implementation |
| Date | 2026-12-07 |
| Target release | To be determined |
| Affected modules | opendata-core; proposed opendata-distribution |
| ADR number | To be allocated from the existing ADR register |

## Context

OpenData is a Maven multi-module Java application providing CLI and JavaFX GUI interfaces to an extensible ETL framework. Distribution as a conventional Windows application would simplify installation, scheduled execution and desktop use without requiring users to install a separate JDK or configure Java on PATH.

The existing separation between core, API, common and plugin modules must be preserved. Plugin registration, independent plugin deployment, database configuration, logging and the setup wizard must continue to work.

## Decision drivers

- Provide a Windows executable with a supported bundled Java runtime.
- Preserve CLI arguments, exit codes, console output and JavaFX operation.
- Retain dynamic plugin discovery and loading without rebuilding the executable.
- Preserve established module dependency rules and normal Maven/NetBeans development workflows.
- Provide reproducible, versioned release artifacts and straightforward upgrades.
- Avoid requiring administrator access for ordinary application execution.

## Options considered

| Option | Assessment |
|---|---|
| JDK jpackage | Preferred. Creates native launchers and installers with a bundled JVM while retaining Java execution semantics. |
| Launch4j | Alternative Windows launcher; runtime packaging and installation require additional arrangements. |
| GraalVM Native Image | Deferred. Dynamic plugin loading, reflection, JDBC, JavaFX and resource discovery introduce closed-world compilation challenges. |
| Executable JAR | Retain for development or existing distribution workflows; requires a compatible Java runtime. |

## Proposed decision

Use `jpackage` to package the existing `opendata-core` entry point and required runtime dependencies. The executable will launch Java rather than compile the core into native machine code. No change to the ETL pipeline or plugin contract is intended.

Provide two launchers sharing one application image:

- `OpenData.exe`: console launcher, forwarding arguments and exit codes.
- `OpenDataGUI.exe`: graphical launcher, supplying `--gui` by default and suppressing the console window.

Use `--add-launcher` and launcher properties to define the GUI launcher. Confirm the actual main class/module and argument handling against the source before implementation. Retain `OpenData.exe --gui` where supported by the existing CLI.

Use the existing OpenData icon assets, including `opendata-icon-24.ico` if suitable. Verify the ICO contains appropriate resolutions; create a multi-resolution Windows icon if required.

## Packaging architecture

```text
OpenData/
├── OpenData.exe
├── OpenDataGUI.exe
├── app/
│   ├── opendata-core-<version>.jar
│   ├── opendata-api-<version>.jar
│   ├── opendata-common-<version>.jar
│   └── required runtime libraries
└── runtime/
    └── bundled Java runtime
```

This is an illustrative application image, not a mandatory internal jpackage layout. All generated directories must accompany the launchers. External plugins must remain independently replaceable. Their location and dependency resolution must be explicitly supported by the existing plugin loader.

### Runtime and modules

Use a supported JDK compatible with the JavaFX version and all application modules. Preserve the established Java compilation baselines where possible. Inspect the module descriptors and dependency graph before selecting a modular or classpath packaging approach. Automatic modules may prevent direct jlink processing; if necessary, supply a separately constructed runtime image containing the required JDK modules and retain appropriate application dependencies outside it. Validate service providers, JDBC, JavaFX native libraries, TLS, reflection and dynamically loaded plugins. Do not assume static dependency analysis alone captures all runtime requirements.

### Writable application data

Separate immutable installed binaries from writable configuration, logs, downloaded datasets, plugin files and other runtime state. Evaluate `%LOCALAPPDATA%` for per-user installations and `%PROGRAMDATA%` for shared or scheduled execution, with suitable permissions. Portable deployments may retain a writable distribution-relative data directory.

Preserve `config/application.properties` as the bootstrap configuration mechanism and keep AES key path configuration in application properties. Resolve relative paths against a deliberate application/data root, not an arbitrary process working directory. Do not package live credentials, encryption keys or personal data. Provide a migration strategy for existing configurations and logs. Ensure SQL Server initialisation and the GUI setup wizard function after installation.

## Maven build integration

Introduce a proposed `opendata-distribution` Maven module responsible only for staging, runtime generation and packaging. It may depend on the application artifacts needed for distribution; core, API, common and plugins must not depend on the distribution module. Maven reactor dependencies must determine build order.

Expose an opt-in `windows` Maven profile, using Maven dependency staging and a controlled invocation of `jpackage`. Derive versions from the reactor and validate installer-compatible version formats. The normal build must not require Windows installer tooling.

Illustrative release command:

```powershell
mvn clean verify -Pwindows
```

Build the portable application image first, then produce installers from the validated image. Use a compatible WiX version for Windows installer generation. Pin build tools and record JDK/runtime provenance. Build Windows artifacts on a Windows host or Windows CI runner.

## Proposed release artifacts

- `OpenData-<version>-windows-x64.zip` — complete portable application image.
- `OpenData-<version>-windows-x64.exe` — Windows installer.
- `OpenData-<version>-windows-x64.msi` — optional enterprise installer.
- `OpenData-<version>-plugins.zip` — independent plugin distribution.

Include licensing notices and checksums. Evaluate Authenticode signing for launchers and installers. Installer upgrade identity must remain stable across versions. Upgrades and uninstall must not silently delete user data or database contents.

## Implementation plan

1. Inspect existing POMs, module descriptors, entry points, plugin loader and ADR register.
2. Prototype a Windows application image and test the console launcher.
3. Add the GUI launcher and verify JavaFX startup, icons and setup wizard.
4. Validate external plugin discovery and configuration/data path resolution.
5. Implement the opt-in distribution module/profile and reproducible dependency staging.
6. Generate and test ZIP and Windows installer artifacts.
7. Add release checks, update installation/user guides and architecture diagrams, and record the final decision in the ADR register.

## Acceptance criteria

- [ ] A clean Windows x64 machine without Java installed runs both launchers.
- [ ] CLI help, plugin selection, detail, execution and dry-run behave as before; exit codes propagate.
- [ ] GUI startup, setup wizard, logging and SQL Server connectivity work.
- [ ] External plugin registration and execution work without rebuilding the launcher.
- [ ] Paths containing spaces and non-ASCII characters work, including launch from an unrelated working directory and Windows Task Scheduler.
- [ ] Normal users can write required application data without elevation.
- [ ] Existing data and configuration survive upgrades; uninstall has documented data-retention behaviour.
- [ ] Standard Maven builds and existing NetBeans workflows remain unaffected.
- [ ] Release artifacts include a compatible, licensed runtime and required third-party notices.
- [ ] Installation, upgrade, rollback and uninstall are tested on clean Windows environments.

## Consequences

### Positive

Simpler installation, no separately installed Java requirement, consistent runtime versions, conventional Windows integration and continued plugin extensibility.

### Negative and risks

Larger distributions, platform-specific builds, bundled runtime security maintenance, installer tooling requirements and potential module/native-library compatibility issues. Unsigned artifacts may trigger Windows reputation warnings. A portable image is not a single self-contained executable file.

## Deferred decisions

Final ADR number, release version, exact module/entry-point configuration, application data root, installer scope, signing arrangements, supported CPU architectures and CI integration remain subject to source inspection and prototype testing. Native compilation is not included in this proposal.

## References

- JDK jpackage reference: https://docs.oracle.com/en/java/javase/26/docs/specs/man/jpackage.html
- JDK packaging guide: https://docs.oracle.com/en/java/javase/26/jpackage/
- GraalVM Native Image: https://www.graalvm.org/latest/reference-manual/native-image/
- WiX Toolset: https://wixtoolset.org/

## Decision status

This ADR records a proposed future direction only. No source code, POM, installer or existing ADR has been modified. Implementation and approval are pending.
