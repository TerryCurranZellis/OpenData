# Working with plugins

**Document ID:** USER-END-004  
**Version:** 4.6.0 candidate  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

## Understand the main window

![OpenData main window — plugin list and controls](../screenshots/gui-main-window.png)

The main window contains four areas: the menu bar at the top, a toolbar with shortcut icons, the plugin table in the centre and a status bar at the bottom. Hover over a toolbar button to see its description.

| Menu | Available commands |
|---|---|
| File | Settings, Exit |
| Edit | Select All |
| Register | Unregister, Register, Register from File |
| Enable | Disable, Enable |
| Execute | Dry-run, Execute |
| Details | Plugin Detail, Logs |
| Help | Help, About |

The toolbar runs left to right: Exit, Settings, Unregister, Register, Disable, Enable, Dry-run, Execute (Process), Logfile, About and Help. The Help icon is a blue filled circle with a white question mark.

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

These shortcuts work in the main window and invoke the same actions as the menu and toolbar. Selection checks, confirmations and disabled states still apply. Hover over a toolbar icon to see its shortcut.

The table provides the following information:

| Column | Meaning |
|---|---|
| Selected | Tick the checkbox to include the plugin in the next action. |
| Plugin ID | The short identifier used to recognise a plugin, such as `ofgem`. |
| Plugin Description | A description of what it collects. |
| Enabled | Whether the plugin is permitted to run. |
| Last Run Status | The latest recorded normal execution outcome. |
| Date of Last Run | The date and time of the latest recorded normal run. |

New plugins may have blank last-run columns because they have not yet been executed. A highlighted row is not the same as a selected checkbox. The lower-right status label tells you how many items are selected.

## Select a plugin

1. Clear the **Selected** checkboxes for any plugins you do not intend to use.
2. Tick the checkbox next to the plugin you want.
3. Check the selection count before choosing an action.

Press **Alt+A** or choose **Edit > Select All** to check every displayed plugin. Repeating Alt+A keeps every row selected. The checkbox in the column heading selects or clears all rows currently displayed. It can include disabled plugins, so avoid selecting everything until you understand the enabled states and data sources.

## Check that the supplied plugins are registered

Registration tells OpenData that a plugin is available for use and stores its configuration in SQL Server. It is not the same as downloading data or enabling the plugin.

The first-run wizard automatically discovers and registers the supplied plugins. Normally no further registration is necessary. Compare the **Plugin ID** column with Appendix A. If the expected plugins are missing, do not reinitialise the database; ask the administrator to check the installed plugin components.

### Discover and register additional definitions

Use this procedure when the administrator has provided an approved new plugin definition and installed its corresponding implementation.

1. Place the complete `.properties` definition in the approved working directory's `config/plugins` folder.
2. Choose **Register > Register**.
3. OpenData scans the configuration folders for unregistered definitions.
4. Read the displayed plugin IDs, names and filenames.
5. Select **OK** to register the listed definitions, or **Cancel** to leave them unchanged.

![Confirm registration of discovered plugins](../screenshots/gui-register-discovered.png)

If **No new plugins found** appears, the definitions may already be registered or absent from the scanned folders. This is normal immediately after a successful setup. This discovery operation does not replace existing IDs. The catalogue file `index.properties` is not an individual plugin definition.

### Register a definition from a file

1. Obtain one complete approved plugin `.properties` file from your administrator.
2. Choose **Register > Register from File**.
3. Browse to its folder, select the file and accept the file chooser.
4. Wait for registration to complete and the table to refresh.
5. Inspect the new registration before enabling it.

![Registering a plugin from a properties file](../screenshots/gui-register-from-file.png)

This action registers a new definition. Existing matching registrations retain their settings and enabled state; different implementation identities are rejected. Use approved Settings operations instead of re-registering to change an installed plugin. It does not install missing Java plugin implementations. Check the resulting **Enabled** state because a definition may specify that a plugin is enabled.

## Review a plugin's settings

1. Clear all selections and tick exactly one plugin, for example `ofgem`.
2. Choose **Details > Plugin Detail**.
3. Inspect the stored property names and values. Check the source, date range, destination and any required directories as applicable.
4. Close the dialog and ask the administrator to correct anything unexpected before running the plugin.

![Read-only plugin detail dialog](../screenshots/gui-plugin-detail.png)

The dialog is read-only. Sensitive properties are masked. To change installed settings, use the approved Settings procedure: Check, synchronise if necessary, edit eligible values, review and Apply. OpenData creates a verified encrypted pre-change backup. Ask your administrator to handle protected or structural settings. Simply editing a file on disk does not update the already registered database settings. In particular, confirm the supplied weather location and date range before running OpenMeteo; do not assume the shipped location is your own.

## Enable a plugin

Enable the first public-data plugin only after inspecting its settings.

1. Tick the checkbox next to the plugin (for the first exercise, use `ofgem`).
2. Choose **Enable > Enable**.
3. Review the IDs in the confirmation dialog.
4. Select **OK**.
5. Wait for the table to refresh and verify that **Enabled** now indicates the plugin is enabled.

![Confirm a plugin administration action](../screenshots/gui-plugin-administration-confirm.png)

![Main window after enabling the first public-data plugin](../screenshots/gui-plugin-enabled.png)

Enabling a plugin does not run it or collect any data. You must choose a separate Execute or Dry-run operation.

## Disable or unregister a plugin

To prevent a plugin from running, tick its checkbox and choose **Enable > Disable**. Confirm the correct IDs and select **OK**. This keeps its registration and settings for future use.

To remove a registration, tick the plugin and choose **Register > Unregister**. Confirm only if you intend to remove its stored registration and plugin properties. Unregister is not an uninstall command or a method for erasing collected data. Ask an administrator before removing a registration that you may need again.

Prefer **Disable** for temporary changes. Leave plugins that process private files disabled unless their authorised operator specifically needs them.

## View application settings

1. Choose **File > Settings** (or the Settings / Preferences toolbar button).
2. Review the displayed settings for database connectivity, execution and logging.
3. Close the dialog.

![Read-only application settings](../screenshots/gui-settings.png)

Settings are read-only. The GUI does not currently offer a settings editor. The Save toolbar button therefore does not save edited configuration values. The database password is not displayed. Ask the administrator to change system-wide settings.
