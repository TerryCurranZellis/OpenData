# Graphical Interface User Guide

> **OpenData 4.6.0:** New installations run the
> [first-run GUI wizard](../guides/first-run-initialisation.md) before the
> normal JavaFX desktop opens. Existing installations with `init=false` use
> the ordinary GUI or CLI. See also the [complete screenshot plan](../development/gui-screenshot-plan.md).

**Illustration status:** Screenshots in this guide currently contain visibly labelled
placeholders, not actual application images. Replace them with approved GUI
captures before publishing the final manual.


**Document ID:** USER-GUI-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 interface guidance; local visual acceptance pending
**Baseline date:** 10 November 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

---

## 1. Overview

OpenData provides a JavaFX desktop interface for routine plugin operation
and administration. The command-line interface remains available for scripting,
automation and advanced use.

Running OpenData with no arguments starts the GUI. The same interface can be
requested explicitly with either:

```text
opendata --gui
opendata -g
```

The full reactor build requires JDK 27 or later; compiler release is 24.
Java 25 is the provisional minimum application runtime, subject to packaged
runtime acceptance. The development IDE is Apache NetBeans 31.

## 2. Starting OpenData

If `init=true`, the first-run wizard appears before ordinary application use.
It has a database-server page, application credentials/AES key page, confirmation
page, and asynchronous progress/completion view. It registers new plugins disabled, preserves existing registrations and verifies an encrypted initial backup
and sets `init=false` only on successful setup. Capture the eight base wizard states and the reserved initial-backup capture
listed in the [screenshot plan](../development/gui-screenshot-plan.md).

After setup, the normal GUI opens and shows the registered plugins.


The GUI startup sequence is:

```text
OpenData.main
    -> GuiLauncher
    -> OpenDataGuiApplication
    -> OpenDataSplashScreen
    -> OpenDataMainView.fxml / OpenDataMainController
```

A JavaFX splash screen appears first and remains visible for at least five
seconds. The main window is prepared while the splash is displayed and then
opens maximised.

![OpenData splash screen — screenshot placeholder](../screenshots/gui-splash-screen.png)

**Screenshot to replace:** `gui-splash-screen.png` — the complete startup splash,
centred on the desktop without cropping the OpenData artwork.

## 3. Main window

The main window contains:

1. a menu bar;
2. a toolbar with 24-pixel action icons;
3. the plugin table; and
4. a status bar.

The menus are:

| Menu | Commands |
|---|---|
| File | Settings, Exit |
| Edit | Select All |
| Register | Unregister, Register, Register from File |
| Enable | Disable, Enable |
| Execute | Dry-run, Execute |
| Details | Plugin Detail, Logs |
| Help | Help, About |

The toolbar provides quick access, left to right, to Exit, Settings/Preferences,
Unregister, Register, Disable, Enable, Dry-run, Execute (Process), Logfile,
About and Help. The Help icon is a blue circle with a white question mark.

| Action | Keyboard shortcut |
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

Menu, toolbar and keyboard actions invoke the same controller handler. The
shortcuts are displayed in the menus and toolbar tooltips. Selection checks,
confirmations and temporary disablement during active tasks still apply.
These accelerators apply to the main window; modal dialogs keep their own controls.
Alt+A or Edit > Select All checks all displayed plugins, including disabled
plugins; repeated presses leave all rows selected. Clear the selection using the
header checkbox. Select All is unavailable when the table is disabled or empty.

![OpenData main window — screenshot placeholder](../screenshots/gui-main-window.png)

**Screenshot to replace:** `gui-main-window.png` — full maximised window after the
plugin table has loaded, with the status showing `Ready`, several real plugin
rows visible, and at least one plugin selected if practical.

## 4. Plugin table and selection

The table displays persistent data from the OpenData plugin registry and latest
plugin-run audit:

| Column | Meaning |
|---|---|
| Selected | Checkbox indicating whether the plugin is included in the next action |
| Plugin ID | Registered plugin identifier |
| Plugin Description | Human-readable description |
| Enabled | Whether normal execution is permitted |
| Last Run Status | Most recent persisted execution status; blank if never run |
| Date of Last Run | Most recent persisted run date/time; blank if never run |

Select plugins using the **Selected** checkbox. Ordinary row highlighting is not
the action-selection mechanism. The **Selected** column header now includes a
bulk **Select all** checkbox; checking it selects every row currently shown in
the table and clearing it removes every check. The lower-right status label
reports the number of checked rows.

While plugin information is loading, the lower-left status reports
`Loading plugin details...`. After a successful load it reports `Ready`. When no
plugins are registered, the table displays `No plugins registered`.

If the registry/configuration read fails, the table reports that plugin details
could not be loaded, the status becomes `Unable to load plugin details`, and the
failure is also written to the normal OpenData log.

## 5. Registering plugins

### 5.1 Register discovered plugin definitions

Choose **Register > Register** or the Register toolbar button to scan the normal
OpenData plugin-configuration folders for complete `*.properties` definitions
that are not already registered. The GUI checks deployment-style
`config/plugins` first and, when running from a source checkout,
the consolidated `opendata-plugins/src/main/resources/config/plugins` directory. `index.properties` is
ignored because it is a catalogue rather than a complete plugin definition.

Discovered definitions are validated before they are offered. If one or more new
plugins are found, OpenData shows their plugin ids, names and source filenames in
an OK/Cancel confirmation. **OK** registers them; **Cancel** makes no changes.
Already registered plugin ids are not overwritten by this discovery action.

Duplicate definitions declaring the same `plugin.id` are treated as an error.

![OpenData register discovered — screenshot placeholder](../screenshots/gui-register-discovered.png)

**Screenshot to replace:** `gui-register-discovered.png` — confirmation containing
at least one discovered plugin id/name/source file and the OK/Cancel buttons.

### 5.2 Register from File

Choose **Register > Register from File** to open the JavaFX file chooser. Select
one complete plugin `.properties` file from an accessible folder. OpenData reads
and validates the definition before registration. This route can be used with a
file outside the normal configuration folders. An existing matching implementation is retained unchanged, including customised properties and enabled state; conflicting implementations are rejected. Use Settings to synchronise or edit existing properties. New registrations create verified configuration backups.

![OpenData register from file — screenshot placeholder](../screenshots/gui-register-from-file.png)

**Screenshot to replace:** `gui-register-from-file.png` — file chooser filtered to
plugin property files, with a representative `.properties` file selected but no
sensitive folder/account information exposed.

## 6. Enabling, disabling and unregistering plugins

Check one or more plugins, then choose **Enable**, **Disable** or **Unregister**.
If nothing is checked, OpenData displays **No plugin selected**.

Before changing registry state, OpenData shows an OK/Cancel confirmation listing
the selected plugin ids. **OK** performs the operation in a background JavaFX
task and refreshes the table when complete. **Cancel** makes no change. Relevant
administration controls are temporarily disabled while the operation is active.

![OpenData plugin administration confirm — screenshot placeholder](../screenshots/gui-plugin-administration-confirm.png)

**Screenshot to replace:** `gui-plugin-administration-confirm.png` — one
representative Enable, Disable or Unregister confirmation showing multiple
selected plugin ids.

## 7. Viewing plugin details

Check exactly one plugin and choose **Details > Plugin Detail**. OpenData loads
the registered descriptor and stored plugin properties in the background and
opens a read-only Property/Value table.

If no plugin is checked, the GUI displays **No plugin selected**. If more than
one is checked, it asks for exactly one selection.

Properties explicitly marked sensitive are masked. Common password, secret,
token and credential property names are also masked defensively.

![OpenData plugin detail — screenshot placeholder](../screenshots/gui-plugin-detail.png)

**Screenshot to replace:** `gui-plugin-detail.png` — a real plugin detail dialog
with enough rows to show the two-column layout and at least one masked value if
the selected definition naturally contains one.

## 8. Settings / Preferences

Choose **File > Settings** or the Settings toolbar icon to open the resizable
Configuration Management window. Its File, Edit and Configuration menus and
24-pixel toolbar share the existing OpenData theme. Select Application,
Effective runtime or a registered plugin from the navigation tree.

Check (F5) reloads installed properties and compares raw
keys with available release defaults. The table shows current and default
values, type, status and release description. Catalogue-only and installed-only
rows are observations, not migration instructions. Protected values and
connection URLs are masked. Disabled plugins remain visible. The effective
runtime view retains configured and active logging information.

File > Export defaults (Ctrl+E) and its toolbar button now export the complete
release catalogue. Choose an existing parent folder; OpenData creates a new
timestamped child directory with the manifest and release property files.
No installed settings or bootstrap credentials are exported.

File > Backup configuration (Ctrl+B) and the Backup toolbar icon now capture
all installed application and registered plugin properties, including disabled
plugins. Choose an existing, access-restricted parent folder. A background task
creates a timestamped backup directory and verifies the encrypted backup before
reporting completion. Retain the existing AES key separately. Neither export
nor backup modifies database settings. Check, export and backup cannot overlap.

Configuration > Synchronise (Ctrl+Shift+S) and the toolbar Synchronise action
operate on the selected Application, Plugins folder or individual plugin.
A background task prepares a key-only preview of additions, migrated aliases
and version changes. Review the report and confirm with OK to create a verified
encrypted backup and commit the changes. Cancel leaves the configuration
unchanged. No-op previews require no backup. Stale or invalid plans fail
without a partial commit. Successful synchronisation reloads the table.
Restart OpenData for application-level changes, and stop other OpenData
processes during maintenance.

### Editing configuration properties

Select Application or an individual synchronised bundled plugin. Double-click
an eligible installed property or select Edit > Edit selected property (F2).
Enter a non-sensitive value of the indicated type. Use ISO dates and durations,
plain ungrouped decimals, and the actual Unicode text; do not paste formatted
currency or grouped counts into numeric properties. The Current column retains
the stored value; Pending value and Status show staged edits. Edit several
properties in the same scope if they must be changed together.

Use Edit > Apply changes (Ctrl+S) or the Apply toolbar icon to validate and
commit the selected changes. OpenData creates and verifies an encrypted
pre-change backup before performing a transaction. On success the table
refreshes; restart OpenData for application-level settings. On failure the
pending values remain available for correction. If another administrator
changed the configuration, discard and Check again rather than overwriting.

Use Discard to clear pending changes after confirmation. Closing with pending
changes offers Apply, Discard or Cancel. Other configuration commands and
scope selection are disabled until the pending edits have been resolved.

Protected values, credentials, account numbers, structural settings, missing
properties and Effective runtime remain read-only. Synchronise an older plugin
configuration before editing it. Stop other OpenData processes during
maintenance and retain ordinary database backups. Close (Ctrl+W) returns to the main
window. The obsolete main-window Save button has been removed.

![OpenData settings — screenshot placeholder](../screenshots/gui-settings.png)

**Screenshot to replace:** `gui-settings.png` — representative configuration
rows, including database/execution/logging entries, the new enabled Backup
command and masked sensitive values. Capture the additional configuration states
listed in the [GUI screenshot plan](../development/gui-screenshot-plan.md) using
an isolated test installation; pending features must not be depicted as working.

### Restoring configuration and resetting operational values

Select Application, the Plugins folder or one registered plugin. Choose File >
Restore configuration (Ctrl+O), or the Restore toolbar icon. Select the
directory containing `configuration-backup.properties`. OpenData authenticates
the backup and displays a key-only preview with its creation time, source
application version and proposed configuration-version changes. Review the
scope, then select Restore configuration to commit or Cancel to leave settings
unchanged. The original key and matching database identity are required.
Selected saved properties and registry state may be replaced or removed;
unregistered plugins are not recreated.

Configuration > Reset selected operational values to defaults previews replacement
of supported existing non-sensitive settings. It is deliberately menu-only.
Protected settings, account details and registry state remain unchanged.
Review paths, location and dates before confirming the reset. Synchronise
older plugin versions first. Apply or Discard pending edits before either
operation. A separate verified pre-change backup is created before each
non-empty write; successful recovery refreshes the display. Restart OpenData
for application-level changes.

## 9. Executing plugins

Check one or more enabled plugins and choose **Execute** from the Execute menu or
toolbar. OpenData snapshots the checked plugin ids before processing begins and
shows an OK/Cancel confirmation. Changing the table selection after that point
cannot alter the in-flight command.

A normal Execute run may insert or update provider data and writes the usual run
audit information. When several plugins are selected, OpenData uses the
configured `execution.max-parallel-plugins` limit.

![OpenData execute confirm — screenshot placeholder](../screenshots/gui-execute-confirm.png)

**Screenshot to replace:** `gui-execute-confirm.png` — confirmation listing the
selected plugin ids immediately before a normal Execute run.

## 10. Dry-run

Choose **Dry-run** for the same selected enabled plugins when you want extraction
and transformation without provider database writes or generic run-audit rows.
A dry-run therefore does not replace the Last Run Status or Date of Last Run
shown in the main table.

The confirmation identifies the selected plugins before the run starts.

## 11. Live execution log

After Execute or Dry-run confirmation, OpenData opens a modal execution window
and performs the work on a background task. JUL messages from all selected
plugins are appended to the scrollable text area as they are produced. Normal
file and console logging remain active at the same time.

The centred **Close** button is disabled while processing is active and the
window cannot be closed through the window decoration during the run. After all
selected plugins complete, or execution setup fails, the outcome is shown and
**Close** becomes available.

When the window is closed, the main plugin table is refreshed. A normal Execute
therefore displays the latest persisted run status/date after refresh.

Capture two states because they document different behaviour:

![OpenData execution log while running — screenshot placeholder](../screenshots/gui-execution-log-running.png)

- `gui-execution-log-running.png` — live log while work is active, with formatted
  plugin/run output visible and **Close** visibly disabled;
![OpenData execution log after completion — screenshot placeholder](../screenshots/gui-execution-log-complete.png)

- `gui-execution-log-complete.png` — completed outcome with **Close** enabled.

A multi-plugin run is preferred for the running capture if it naturally produces
clear contextual log output. Do not expose passwords, tokens, account numbers or
customer statement content in screenshots.

## 12. Viewing the application log

Choose **Details > Logs** or the Logfile toolbar button. OpenData flushes active
JUL handlers and reads the current rotating application log without shutting the
logger down. The source path is shown above a non-editable scrollable text area.

The active log is UTF-8. If characters are not displayed correctly, check the
source file encoding and viewer/runtime fonts before changing stored values.
This is different from the live execution window: the Log viewer displays the
existing current log file, while Execute/Dry-run streams new scoped log output.

![OpenData log viewer — screenshot placeholder](../screenshots/gui-log-viewer.png)

**Screenshot to replace:** `gui-log-viewer.png` — source log path plus enough
formatted lines to demonstrate the scrollable viewer without exposing sensitive
data.

## 13. Help

Press **F1** in the main window, choose **Help > Help**, or click the blue question-mark toolbar button. On Windows, OpenData looks for
`OpenData-User-Guide.chm` in the supported help locations and opens it
with Windows HTML Help when available. If compiled Help cannot be found or
started, OpenData opens its built-in JavaFX help viewer instead.

![OpenData help — screenshot placeholder](../screenshots/gui-help.png)

**Screenshot to replace:** `gui-help.png` — preferably the compiled Windows Help
window launched from OpenData. If the release distribution intentionally uses
only the fallback, capture the JavaFX help viewer instead and record that choice
in release evidence.

## 14. About OpenData

Choose **Help > About** or the About toolbar button. The JavaFX About dialog shows
the OpenData image and application metadata including version, description, Java
runtime, licence and copyright information. Press **OK** to close it.

The standalone command-line `--about` route uses the same JavaFX presentation.

![OpenData about dialog — screenshot placeholder](../screenshots/gui-about-dialog.png)

**Screenshot to replace:** `gui-about-dialog.png` — complete About dialog showing
OpenData version 4.6.0 and the current Java runtime.

## 15. Closing OpenData

Use **File > Exit**, the Exit toolbar button or the normal window close control.
JavaFX exits, control returns to `OpenData.main`, final application status and
duration are logged, and the logging system is shut down cleanly.

## 16. Screenshot publication

The authoritative capture filenames, content requirements and publication rules
are maintained in the
[GUI screenshot plan](../development/gui-screenshot-plan.md). Screenshots are
stored under `docs/screenshots`, separate from PlantUML sources and generated
SVGs. Replace the 25 existing placeholders with real reviewed captures. The
15 additional ADR-0070 capture filenames are reserved until real files exist;
do not add broken image links or fabricate screen images.
