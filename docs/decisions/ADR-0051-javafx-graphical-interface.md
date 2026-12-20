# ADR-0051: Use JavaFX for the OpenData graphical interface

**Status:** Accepted  
**Date:** 12 August 2026

## Context

OpenData version 2 is primarily operated through Apache Commons CLI. Version
3.0.0 introduces a Windows desktop interface while retaining the existing CLI.
The GUI must reuse the existing application, configuration, plugin registry,
execution and logging services rather than duplicate processing behaviour.

The GUI specification requires an FXML-defined main window, toolbar and menus,
a selectable plugin table, confirmation dialogs, background execution with live
logging, plugin detail and log viewers, a JavaFX splash screen and an About
window.

## Decision

Use JavaFX for the version 3 graphical interface and keep JavaFX code in the
`com.towermarsh.opendata.gui` package tree.

The main window and reusable dialogs are defined primarily in FXML. Controllers
own presentation logic and delegate application operations to existing OpenData
services through explicit GUI-facing service boundaries introduced in later
implementation batches.

The CLI remains supported. A no-argument invocation and the `--gui`/`-g` option
select the graphical interface.

Long-running plugin operations must not run on the JavaFX application thread.
The execution integration will use JavaFX background tasks and will adapt the
existing `java.util.logging` output for live display rather than adding
GUI-specific logging throughout plugin code.

## Consequences

- Version 3 adds JavaFX controls and FXML as runtime dependencies.
- GUI controllers remain thin and do not implement ETL or database behaviour.
- Existing CLI services become the basis of reusable application services for
  both command-line and graphical operation.
- GUI execution requires explicit background-thread and JavaFX-thread
  boundaries.
- Existing Swing UI helpers are migrated or retired incrementally rather than
  being mixed into the completed JavaFX interface.
- GUI screenshots become maintained documentation assets.

## 4.5.1 amendment — main-window toolbar and keyboard access (20 December 2026)

The owner requested paired operations in the following left-to-right toolbar
order: Unregister, Register; Disable, Enable; Dry-run, Execute (Process).
Retain the existing separators, Exit, Settings, Logs, About and Help. Move
each whole FXML button, including its icon, handler, accessible text and
tooltip, rather than reassigning images to the wrong actions. The related
menu commands follow the same paired order; Register from File remains available.

| Action | Main-window accelerator |
|---|---|
| Exit | Alt+X |
| Settings / Configuration Management | Alt+S |
| Select All | Alt+A |
| Unregister | Alt+U |
| Register | Alt+R |
| Disable | Alt+D |
| Enable | Alt+E |
| Dry-run | Alt+Y |
| Execute (Process) | Alt+P |
| Help | F1 |

Use JavaFX MenuItem accelerators bound to existing FXML actions, not a second
execution path. Menu items and toolbar buttons retain the current task-state
disablement, selected-plugin checks and confirmations. Alt+Y avoids the
Disable/Dry-run collision; keep the established Execute command name.

Replace the Help PNG with an original blue filled circle and white question
mark, displayed at the existing 24-pixel size. No new library or external
icon licence is required. F1 opens the same Windows CHM or JavaFX fallback as
the Help menu and toolbar button. Shortcuts apply to the main window, not to
modal configuration or execution dialogs.

Alt+X and Alt+S reuse the Exit and Settings actions. Edit > Select All (Alt+A)
selects every displayed plugin through the same bulk-selection helper as the
header checkbox, including disabled plugins. Repeating Alt+A leaves all rows
selected; the header checkbox can clear them. The Select All menu item follows
the header checkbox's disabled state, including during loading and on an empty
table. Exit, Settings and the header checkbox expose the new shortcuts in their
tooltips.

Implementation and source-level resource regression tests are committed on the
ADR-0071 branch. Verify keyboard focus, disabled actions, confirmations and
both Help paths on the actual Windows JavaFX runtime before merge. Refresh
the main-window screenshots and generated manuals after local verification.

## Related documents

- [ADR register](ADR-REGISTER.md)
- [JavaFX GUI architecture](../development/javafx-gui-architecture.md)
- [GUI screenshot plan](../development/gui-screenshot-plan.md)
- [Graphical interface user guide](../user-guide/12-graphical-interface.md)
- [Version 3 GUI specification](../specifcations/OpenData%20Specifcation%20v3.md)
