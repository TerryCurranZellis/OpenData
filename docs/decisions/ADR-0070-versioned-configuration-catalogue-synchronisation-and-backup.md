# ADR-0070: Versioned configuration catalogue, synchronisation and backup

- Status: Proposed; design recorded, implementation pending
- Date: 2026-12-09
- Target: 4.5.0
- Related decisions: ADR-0047, ADR-0048, ADR-0063 and ADR-0069

## Context

Configuration evolves as properties are added, renamed and retyped. Existing registration replaces complete plugin property sets and refreshes application values, which can overwrite local customisations. The application must distinguish initial installation, synchronisation and deliberate replacement or restoration.

## Proposed decision

### Sources and ownership

- Packaged plugin definitions and shared application defaults form the version-controlled release catalogue. Generate exportable defaults from these sources; do not maintain an independent copy.
- Keep the minimal writable `config/application.properties` bootstrap file separate from operational properties because it provides the SQL Server connection and AES key location.
- SQL Server remains authoritative for existing operational values. Explicit supported invocation overrides take precedence at runtime; release defaults fill absent properties only. Preserve intentionally blank values where valid.
- Export the catalogue to `config/defaults/application.properties` and `config/defaults/plugins/<id>.properties`. Store installation-specific backup snapshots separately under `config/backups/<timestamp>/`, with a manifest.
- Do not commit installation-specific exports, credentials or key material. Keep the AES key separate from encrypted backups and use restrictive filesystem permissions.

### Synchronisation

Compare the installed configuration with the release catalogue without writing. Migrate renamed keys and changed types before filling missing defaults. Preserve stored operational values, including custom endpoints, timeouts, paths and enabled state. Apply validated changes to catalogue-owned metadata and configuration versions deliberately. Report unknown or obsolete entries; remove only through an explicit migration. Ask for administrator input when a new required setting lacks a valid default.

Track application configuration format independently of the running application version. Use the existing per-plugin configuration version in the definition and registry for ordered migrations. Refuse unsupported downgrades. Make migration and insertion idempotent, transactional per configuration set, and safe against concurrent administrative changes. Validate complete merged definitions before committing. Advance the version only after successful persistence. Provide a preview and create a verified backup before writes; abort if the backup fails.

Existing registrations and external file workflows require an explicit compatibility review. Synchronisation must not silently become full replacement. A deliberately destructive reset or restore requires a separate confirmation and a clear scope.

### Main-window Settings integration

Reuse both existing main-window entry points in `OpenDataMainView.fxml`:

- File > Settings (`settingsMenuItem`)
- Settings/Preferences toolbar icon (`preferencesButton`)

Both already invoke `OpenDataMainController.onSettings()`. Keep this single action and have it open one Configuration Management window/dialog. Do not add a competing menu item or toolbar button. Retain the existing Settings label and icon, with the tooltip/accessibility text identifying Configuration Management.

Replace the read-only application settings presentation in that action with a management view. Preserve the effective runtime settings display, including the distinction between configured and active settings. Keep the generic read-only property dialog for plugin detail and any other callers that still need it.

The management view has an Application section and a Plugins section for registered plugins. It presents property key, effective/stored value, release default, declared type where available, source, description and status. Show installed and available configuration versions and counts of missing, changed and obsolete entries. Mask sensitive data before it crosses the GUI boundary. Display pending changes separately; allow validated editing of supported non-secret operational values, with explicit Apply/Cancel. Sensitive changes use dedicated secure workflows, not ordinary table cells.

Actions include Check configuration, Export defaults, Backup configuration, Synchronise selected configuration, Import/Restore backup and an explicitly confirmed reset. Synchronise previews additions and migrations without overwriting customised values. Restore validates format, scope, versions and key availability before confirmation. Database operations use background JavaFX tasks; prevent overlapping writes and changes during plugin execution. Report errors and refresh only after a successful write. Indicate settings requiring restart or pool/logging reinitialisation. Reuse the existing main-window Save action only if its semantics can be made unambiguous; the management view owns its Apply/Cancel workflow.

Extend or replace the read-only `ApplicationSettingsGateway` with a configuration-management gateway delegating to Core services shared with CLI and setup. Keep SQL and migration logic out of JavaFX controllers. Do not expose passwords, ciphertext or full sensitive values in tables, logs or difference previews.

### Configuration Management command layout

Use the same desktop conventions as the main window: a JavaFX MenuBar at the top, then a ToolBar directly below it, with the configuration navigation and property table occupying the remaining area. Use a status strip at the bottom, not a second row of command buttons. Retain ordinary window close controls.

| Menu | Commands |
|---|---|
| File | Export defaults; Backup configuration; Restore/import configuration; separator; Close |
| Edit | Apply changes; Discard pending changes |
| Configuration | Check configuration; Synchronise selected configuration; separator; Reset selected configuration to defaults |

The toolbar exposes frequently used commands in this order: Check, Synchronise; separator; Export defaults, Backup, Restore; separator; Apply, Discard; separator; Close. Reset remains menu-only and requires explicit destructive-operation confirmation. Use shared command handlers and identical enabled/disabled state for corresponding menu items and toolbar buttons. Check is read-only; synchronise previews changes and requires confirmation; Apply commits pending validated edits; Discard clears uncommitted edits (confirm when dirty). Closing a dirty window offers Apply, Discard or Cancel close. No write commands while a conflicting task or plugin execution is active.

Use the existing main-window 24-pixel icon convention (with high-DPI assets where needed), accessible names, tooltips and appropriate keyboard shortcuts. Reuse existing `save.png` for Apply and `exit.png` for Close. Proposed additional icon references from [Lucide](https://lucide.dev/icons/):

| Command | Icon reference | Proposed resource |
|---|---|---|
| Check configuration | [list-checks](https://lucide.dev/icons/list-checks) | configuration-check.png |
| Synchronise | [refresh-cw](https://lucide.dev/icons/refresh-cw) | configuration-sync.png |
| Export defaults | [file-down](https://lucide.dev/icons/file-down) | configuration-export.png |
| Backup | [database-backup](https://lucide.dev/icons/database-backup) | configuration-backup.png |
| Restore/import | [archive-restore](https://lucide.dev/icons/archive-restore) | configuration-restore.png |
| Discard pending changes | [undo-2](https://lucide.dev/icons/undo-2) | configuration-discard.png |
| Apply | Existing save icon | save.png |
| Close | Existing exit icon | exit.png |

Review icon appearance against the existing colour palette, retain source artwork and include applicable [Lucide licence and attribution](https://lucide.dev/license/) in distributed notices when importing assets. Render local PNG resources suitable for JavaFX ImageView; do not fetch icons at runtime or introduce a new library dependency merely for icons. The icon selection is a design proposal, not an asset import.

### CLI and first-run setup

Proposed operations are `--export-defaults`, `--export-config`, `--import-config`, `--check-config`, `--sync-config` and an explicitly confirmed `--reset-config`. Integrate with existing plugin selection, file handling and dry-run semantics only after checking CLI compatibility. Check/dry-run must not modify database or local configuration.

First-run setup uses the same catalogue, validates installation-specific settings and registers selected plugins while preserving the existing disabled-by-default policy (ADR-0063). Create a secure initial snapshot before marking initialisation complete. Do not export plaintext credentials. Treat new installations and existing database upgrades separately.

### Backup format

Include manifest format version, application version, UTC creation time, configuration scope and per-plugin versions. Preserve property encryption status and encrypted values for restorable backups; never decrypt into an exported file. Protect snapshots containing secrets and record any required external key without including its contents. Verify backup completeness and integrity before synchronising or restoring. A backup is not a substitute for a database backup.

## Implementation sequence

1. Shared default catalogue, export format and pure merge/difference planner, with tests.
2. Versioned migrations, validated transactional synchronisation and backup/restore services.
3. Integrate first-run setup and existing registration without overwriting local settings.
4. CLI commands and help; dry-run and confirmation behaviour.
5. JavaFX Configuration Management through both existing Settings entry points.
6. Documentation, Javadoc, regression and SQL Server integration verification.

## Acceptance

Verify that existing database values win over new defaults, including valid blank values; old timeout aliases migrate before defaults; repeat synchronisation is a no-op; invalid migrations or failed backups cause no writes; encrypted values and enabled states are preserved; imports cannot silently overwrite an unrelated installation; both Settings actions open the same management view; no secrets appear in its rows or logs; cancellation changes nothing. Preserve established module dependency boundaries and the verified HTTP retry behaviour.

This ADR records the design only. No new commands, database migrations or management UI are implemented by this documentation change.
