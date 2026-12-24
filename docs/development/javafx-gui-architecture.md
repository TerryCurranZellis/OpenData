# JavaFX GUI Architecture

**Document ID:** DEV-GUI-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 GUI architecture; target acceptance pending  
**Baseline date:** 15 August 2026  
**Compiler target:** Java 24  
**Build JDK:** 27+  
**Provisional application runtime minimum:** Java 25

---

## Purpose

The OpenData graphical interface is a JavaFX presentation layer over the existing
configuration, registry, execution, logging and plugin services. It must not
reimplement SQL, plugin selection or ETL business logic in controllers.

## Runtime baseline

This document retains the original Version 3.0.0 GUI architecture for
historical context. The **current Maven reactor** requires JDK 27+
under Maven Enforcer, selects JavaFX 27 in Core, and compiles with `release=24`.
JavaFX 27.0.1.1 requires Java 25 or later. The complete application's Java 25
runtime acceptance remains a release gate. The development environment uses JDK 27 and Apache
NetBeans 31. Earlier 3.x GUI builds used JavaFX 26.x and a Java 24 baseline.

For current installation and release verification, follow
[local build instructions](local-build-test-run.md), not historical 3.x
minimum-runtime requirements.

## Startup and lifecycle

The supported GUI startup path is:

```text
OpenData.main
        |
        v
com.towermarsh.opendata.gui.GuiLauncher
        |
        v
Application.launch(OpenDataGuiApplication.class, ...)
        |
        v
OpenDataSplashScreen
        |
        v
OpenDataMainView.fxml / OpenDataMainController
```

`OpenData.main` starts the GUI when no command-line arguments are supplied or
when `--gui`/`-g` is requested. Logging is initialised before JavaFX starts.
`Application.launch(...)` returns only after the JavaFX application exits, so the
main application `finally` block retains ownership of final status logging and
logging shutdown.

`OpenDataSplashScreen` is JavaFX-only and keeps the splash visible for a minimum
of five seconds without sleeping on the JavaFX application thread. The main
stage is configured while the splash is visible and then shown maximised.

The obsolete Swing presentation package is not part of the merged Version 3.0.0
source tree.

![JavaFX application flow](../diagrams/generated/gui-application-flow.svg)

## Main presentation components

| Component | Responsibility |
|---|---|
| `OpenDataGuiApplication` | JavaFX lifecycle, FXML loading, main stage and application icon |
| `OpenDataMainView.fxml` | Declarative main-window menus, toolbar, plugin table and status bar |
| `ConfigurationManagementView.fxml` | Modal resizable settings window; menu, toolbar, navigation and comparison table |
| `ConfigurationManagementController` | Background Check, export, backup, synchronisation, editing and recovery; busy/dirty control |
| `ConfigurationManagementGateway` | Safe snapshots and delegation to Core configuration maintenance services |
| `OpenDataMainController` | Presentation event wiring, selection snapshots, task lifecycle and view updates |
| `PluginRow` | JavaFX table presentation model |
| `OpenDataDialogs` | Reusable confirmations/warnings used by main-window actions |
| `OpenDataInformationDialogs` | Read-only property/value, text, About and fallback Help presentation |
| `OpenDataExecutionWindow` | Modal live Execute/Dry-run log window |
| `JavaFxLogHandler` | Batches scoped JUL output onto the JavaFX application thread |
| `OpenDataHelpLauncher` | Starts compiled Windows CHM Help when available and falls back to JavaFX Help |

The FXML and CSS resources remain Scene Builder-editable and are kept under
`src/main/resources/com/towermarsh/opendata/gui`.

## Main-window action order and keyboard access (4.5.1)

The paired toolbar groups are Unregister/Register, Disable/Enable and
Dry-run/Execute. FXML keeps each button's own icon, accessible text, tooltip
and action binding. Related menu entries follow the same order.
The controller configures JavaFX MenuItem accelerators:
Alt+X (Exit), Alt+S (Settings), Alt+A (Select All), Alt+U, Alt+R, Alt+D,
Alt+E, Alt+Y, Alt+P and F1 (Help).
They share the existing menu handlers and menu disablement; no independent
keyboard processing or ETL code is introduced. Configuration-window shortcuts
are unchanged. Edit > Select All and the header checkbox share the controller's
bulk-selection method; the menu item binds its disabled state to the checkbox.
Alt+A always selects all rows, including disabled plugins, without toggling them
on repeated presses. The header checkbox retains select/clear behaviour.

The Help resource is an original transparent 48-pixel PNG displaying a filled
blue circle and a white question mark at the existing 24-pixel toolbar size.
The headless resource tests verify toolbar ordering, button/action/icon
association and PNG decoding. Windows visual and keyboard acceptance is
still required. See [ADR-0051](../decisions/ADR-0051-javafx-graphical-interface.md)
and the [GUI user guide](../user-guide/12-graphical-interface.md).

## Controller/service boundary

The dependency direction is:

```text
JavaFX FXML / controls
        |
OpenDataMainController
        |
GUI gateways / loaders / presentation services
        |
existing OpenData application services
        |
configuration, registry, execution, logging, database and plugins
```

Blocking configuration and SQL Server work runs through JavaFX `Task` workers.
Only view/model changes execute on the JavaFX application thread.

## Plugin table loading

The main table is loaded through:

```text
OpenDataMainController
        |
        | JavaFX Task
        v
PluginTableDataLoader
        |
        +--> JdbcPluginRegistry
        |
        +--> PluginTableDataService --> latest core.PluginRun state
        |
        v
PluginTableEntry
        |
        v
PluginRow
```

`PluginTableDataLoader` owns the short-lived bootstrap/database resources needed
for the read. The controller receives plain `PluginTableEntry` records and maps
them to JavaFX properties only after the worker completes.

## Plugin administration

`PluginAdministrationGateway` owns the database resources used by Register,
Register from File, Enable, Disable and Unregister.

The normal Register action uses `PluginConfigurationDirectoryScanner` to inspect
`config/plugins` and the source-tree fallback
the consolidated `opendata-plugins/src/main/resources/config/plugins` directory. Candidate definitions are
validated before being shown to the user. Already registered ids are filtered
from the discovery result.

Register from File uses JavaFX `FileChooser`, validates the selected definition
and passes the registration through the same framework registration contracts.
State-changing operations use a selection snapshot and confirmation before the
worker starts.

## Information dialogs

`PluginDetailGateway` reads one registered plugin's stored configuration.
`ConfigurationManagementGateway` replaces the previous application Settings gateway. It reads installed application and registered plugin properties plus packaged defaults, and retains the effective runtime view.
Both return `ConfigurationDisplayEntry` values rather than exposing JDBC or raw
configuration structures to the controller.

`ConfigurationDisplayMasker` masks explicitly sensitive properties and common
credential-bearing names before presentation. The Configuration Management window does not
return a decrypted database password to the UI layer.

`LogViewerService` flushes the active JUL handlers and reads the current rotating
log without closing the logging subsystem.

## Execute and Dry-run boundary

The GUI execution path is:

```text
OpenDataMainController
        |
        | checked plugin-id snapshot + confirmation
        | JavaFX Task
        v
PluginExecutionGateway
        |
        +--> PluginSelectionResolver
        +--> PropertiesPluginDefinitionLoader
        +--> PluginExecutionCoordinator
        +--> normal database resource OR dry-run unavailable resource
```

Normal Execute and Dry-run are separate GUI actions. `PluginExecutionGateway`
uses the same registry/configuration and coordinator contracts as the CLI rather
than constructing a second execution engine.

During a run, `JavaFxLogHandler` is attached for the scoped execution window. It
formats and batches JUL text, then uses `Platform.runLater()` for safe UI
updates. Normal console/file handlers remain active. The handler is detached
when the scoped execution completes.

`OpenDataExecutionWindow` is modal. Its Close action and window-close request are
blocked while processing is active. Completion/failure updates the window and
enables Close. The main table is refreshed after the run so persisted status and
last-run date are visible.

![GUI execution and live logging](../diagrams/generated/gui-execution-sequence.svg)

## Help integration

`OpenDataHelpLauncher` checks supported locations for
`OpenData-User-Guide.chm`. On Windows it starts the file using
`hh.exe`. If the file is absent or cannot be started, the built-in JavaFX help
viewer is used instead. Help-launch failure is therefore non-fatal to the main
GUI.

A packaged image is expected to place the CHM below an `app/help` location near
the application JAR; source-tree execution also checks the generated User Guide Help output.

## Principal diagrams

The Version 3.0.0 diagram set includes:

- `component-architecture.puml` — application, GUI, registry/runtime and provider
  components;
- `package-dependencies.puml` — principal package dependency direction;
- `system-context.puml` — operator interaction through GUI or CLI;
- `gui-application-flow.puml` — GUI startup and action/service boundary; and
- `gui-execution-sequence.puml` — Execute/Dry-run confirmation, background
  execution, live logging and table refresh.

Render the PlantUML sources to `docs/diagrams/generated` before the final manual
build.

## Testing and release acceptance

The current release candidate should be tested on JDK 27 or newer, consistent
with the checked-in Maven Enforcer rule and JavaFX dependency. GUI acceptance covers:

- startup/no-argument routing;
- plugin-table loading and selection;
- registration and state changes;
- Plugin Detail and Settings masking;
- existing-log viewing;
- Execute and Dry-run background execution;
- live-log Close gating;
- CHM Help and JavaFX fallback; and
- clean JavaFX shutdown.

Use [GUI 3.0 final acceptance checklist](gui-v3.0-final-acceptance-checklist.md)
and the [GUI screenshot plan](gui-screenshot-plan.md) for release evidence.

## Configuration management implementation history (ADR-0070)

All Phase 3A–F operations described below are implemented in the current
candidate; statements about disabled commands refer to intermediate phases,
not the current Settings window. Current access depends on the selected scope,
validation, permissions and busy/dirty state. Preview actions remain non-writing.

ADR-0070 phase 2 uses local original SVGPath graphics for six toolbar actions and existing Save/Exit PNGs. No external icon dependency or attribution is required for the new original paths. Check is functional and read-only; all configuration mutation and export commands are disabled pending phase 3. Raw comparison is intentionally not a migration plan. The window is modal and is not opened during an active main-window task.

Phase 3A connects Export defaults (Ctrl+E) to the shared Core `ConfigurationDefaultsExporter`. The snapshot gateway uses `ConfigurationCatalogue` for release defaults. Export runs off the FX thread, prevents overlapping Check/export operations and blocks closing during publication. Editing and database mutation remain disabled.

Phase 3B enables File > Backup configuration and the Backup toolbar action (Ctrl+B). The gateway delegates to Core `ConfigurationBackupService`; the existing export task lifecycle is shared by both export modes. Snapshot/backup work runs off the FX thread; only the published directory or generic failure reaches the UI. Backup includes all installed scopes and does not update the database. Restore, synchronise and editing remain disabled.

Phase 3C adds the Synchronise menu/toolbar binding (Ctrl+Shift+S). The navigation selection defines scope. A background task obtains the opaque Core `ConfigurationSynchronisationPlan`; a scrollable confirmation dialog displays only its key-level report. Confirmed changes use the same plan, with automatic backup and locked revalidation. Closing is blocked during the operation, conflicting commands are disabled and success triggers a fresh snapshot. No raw configuration values are exposed by the plan's public interface.

Phase 3D adds ordinary property editing through F2/double-click, a separate Pending value column, a single-scope pending map, and shared Apply/Discard menu and toolbar actions. The gateway obtains an opaque `ConfigurationEditSession` from Core at Check; displayed values must match the captured baseline. The Core allowlist and complete typed validation are enforced again inside the guarded transaction. The controller separates busy and dirty state, disables conflicting commands, prompts on dirty close, and retains pending values after failure. No controller SQL or raw snapshot access is introduced.

Phase 3E adds Restore (Ctrl+O) and menu-only operational Reset. Both use the current navigation scope, shared busy/dirty restrictions, background preview and a scrollable key-only report. Cancel is the default confirmation. `ConfigurationRecoveryPlan` retains the authenticated source and destination inside Core. The gateway delegates to the shared recovery service; the confirmed operation creates a verified pre-change backup, revalidates the locked destination and commits atomically. Success reloads the table. The controller does not access plaintext backups or SQL directly.

Phase 3F: both registration actions and the first-run wizard delegate to the shared insert-only Core registration service. The wizard provisions new schemas through the administrator callback, seeds missing catalogue settings, publishes a verified initial backup and only then clears the bootstrap init flag. Existing registrations and application settings are retained. Register from File no longer replaces an existing definition. No SQL or backup decoding is performed by the controllers. The wizard title uses ApplicationIdentity rather than a hard-coded release number.
