# ADR-0070: Versioned configuration catalogue, synchronisation and backup

- Status: Accepted; phased implementation in progress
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

1. **CLI:** argument contract, scope, command dispatch, help, validation and tests. Introduce a fail-closed boundary until the configuration services exist.
2. **GUI:** Configuration Management window and shared menu/toolbar command bindings, read-only previews and pending-edit interaction. Disable unavailable operations until the services exist.
3. **Java services:** shared catalogue, merge/difference planner, export, migrations, transactional synchronisation, backup/restore, registration and setup integration. Wire the CLI and GUI to these services; complete tests, Javadoc, SQL Server acceptance and documentation.

Phase 1 defines six commands: export-defaults, export-config, import-config, check-config, sync-config and reset-config. Require explicit scope (`--application`, `--plugin <id|all>`, or both). All selects packaged plugins for defaults export and registered plugins including disabled ones for installed configuration operations. `--config-dir` is optional for exports and required for import; `--file` remains registration-only. Import/reset require `--confirm` unless previewing with `--dry-run`. Synchronise/import/reset support dry-run previews; no configuration operation may start ETL or use parallelism. Phase 1 does not perform those operations or report success; it returns CONFIGURATION_ERROR before bootstrap/SQL access, including when init=true. Normal logging and existing internal status reporting remain unchanged.

## Acceptance

Verify that existing database values win over new defaults, including valid blank values; old timeout aliases migrate before defaults; repeat synchronisation is a no-op; invalid migrations or failed backups cause no writes; encrypted values and enabled states are preserved; imports cannot silently overwrite an unrelated installation; both Settings actions open the same management view; no secrets appear in its rows or logs; cancellation changes nothing. Preserve established module dependency boundaries and the verified HTTP retry behaviour.

Phase 1 CLI syntax, help, validation and safe dispatch are implemented and locally accepted by the maintainer. Phase 2 supplies the Settings window and read-only raw comparison, with actual writes, editing, exports and migrations disabled pending phase 3. Maven and SQL Server integration acceptance for phase 2 remain outstanding.

## Phase 2 implementation notes

Both existing Settings actions open the same modal Configuration Management view. The former application-only Settings gateway is replaced by a snapshot gateway. Check reloads asynchronously; navigation includes Application, Effective runtime and all registered plugins (including disabled plugins). Table values are masked before reaching JavaFX. Raw comparison is not a validated migration plan and legacy aliases may appear as installed-only/catalogue-only. Application defaults displayed in this phase are the operational Java defaults, not bootstrap credentials. Editing, Apply/Discard, synchronisation, backup, export, import and reset remain disabled until phase 3. The obsolete main-window Save button is removed; generic Plugin Detail remains unchanged. Six new toolbar graphics use original local SVGPath geometry rather than the proposed third-party PNG artwork; Save and Exit reuse existing PNGs. This avoids a third-party icon dependency and remains scalable.

## Phase 3A — Catalogue export and merge preview

Core ConfigurationCatalogue, ConfigurationDefaultsExporter, ConfigurationMergePlanner
and ConfigurationInspectionService are implemented. The catalogue derives operational
application defaults from the existing runtime default factory and validated packaged
plugin registrations, not the installation bootstrap or credentials.

The CLI now executes `--export-defaults`, `--check-config`, and
`--sync-config --dry-run`. Release export works before setup without SQL Server.
The default destination is a new `config/defaults/` directory; `--config-dir`
may specify a different new directory. The manifest distinguishes release defaults
from a restorable backup. Existing directories are never overwritten. Files are
staged before publication; nonblank protected release defaults are rejected.
GUI File > Export defaults and its toolbar command export the complete release
catalogue to a new timestamped child of a selected parent using the same service.

Check and preview inspect installed SQL Server scopes, including disabled plugins,
without triggering setup. Reports contain keys and action categories, not values.
Planning preserves installed values and valid blanks, migrates legacy HTTP timeout
groups before adding defaults, rejects conflicting aliases and property-level
downgrades, refreshes known type and description metadata, and retains unknown
entries. The existing structural validator checks the proposed plugin definition.
This is not yet a write-ready migration plan: ordered version migrations,
provider-specific validation, registry consistency, encrypted backups, concurrency
protection and transaction acceptance remain necessary. No version is advanced.

Phase 3B will introduce protected backup/restore format and transactional persistence
with conflict checks. Later batches connect synchronisation, registration/setup and
GUI editing. Installed backup, import, reset, write-mode synchronisation and Apply
remain unavailable. No database write path changed in this batch. The maintainer
verified phase 2 locally; phase 3A requires fresh Maven and integration verification.

## Phase 3B — Protected backup and transactional persistence foundation

The CLI `--export-config` command and GUI File > Backup configuration / toolbar
Backup (Ctrl+B) are operational. CLI supports application-only, named plugins,
all registered plugins (including disabled), or combined scope. The GUI backs
up the complete installation configuration. Neither performs ETL or changes
configuration rows. Setup must already be complete and the installation AES
key must be available.

`JdbcConfigurationSnapshotStore` reads selected SQL configuration in a single
transaction, locking registry and property ranges using UPDLOCK/HOLDLOCK.
The snapshot preserves database server/name, scope, registry identity, enabled
state, configuration version, all selected raw values and application encryption
flags. It excludes provider data, run history, bootstrap file and key material.
It is not a full SQL Server backup.

The phase 3B backup format uses a single `configuration-backup.properties` in a
new directory. Its public envelope contains a format identifier and one
AES-256-GCM ciphertext; the authenticated payload contains the application
version, UTC timestamp, database identity, scope and raw snapshot. All values,
including any existing ciphertext and unencrypted plugin secrets, are protected
before filesystem writes. No plaintext payload is written to staging. The
existing external installation AES key is reused, never exported. The backup is
read back, decrypted and compared with the captured snapshot before publication.
Wrong keys, tampering and mismatched snapshots fail verification. Store backups
in an administrator-controlled directory with restricted permissions (on Windows,
the chosen parent's NTFS ACLs apply); keep the original key securely and separately.
This format supersedes the proposed plaintext multi-file backup layout, not the
release-default catalogue layout. Restore/import and reset remain unavailable.

The new package-private additive persistence primitive re-reads the captured
scope under locks, compares exact state and verifies the corresponding backup
before any SQL INSERT. It permits only absent release defaults, preserves
existing encryption flags and registry metadata, and rejects plugin changes
requiring a full migration. A single transaction commits all requested additions
or rolls back on failure. It does not yet implement updates, key removals,
version advancement, provider-specific validation, restore or registration
integration. It is deliberately not exposed as write-mode synchronisation.
Phase 3C will implement those migration semantics on top of the transaction
boundary. Existing registration and execution paths are unchanged.

The added tests exercise encryption, verification, wrong keys, tampering,
existing-directory refusal, stale snapshots, backup-required writes, absent
application default insertion, replacement refusal and rollback using temporary
files and mocked JDBC. Live SQL Server lock/concurrency behaviour and Maven
acceptance remain to be verified locally. New or modified method and package
Javadoc is updated in the affected configuration-management classes, including
private helpers and JavaFX task callbacks. The screenshot plan distinguishes
implemented captures from later phase requirements.

## Phase 3C — Versioned synchronisation

Write-mode `--sync-config` and Configuration > Synchronise / toolbar
Synchronise (Ctrl+Shift+S) are implemented. CLI write mode is explicit;
`--dry-run` and `--check-config` use the same validated planner without
configuration writes or backup creation. In the GUI select Application,
the Plugins folder (all registered plugins including disabled), or one plugin;
Effective runtime is not a writable scope. The full key-only preview must
be confirmed before applying. No-op plans need no backup or writes.

The migration registry supports the following ordered transitions:

| Plugin | Installed baseline | Release configuration version |
|---|---:|---:|
| electric-demand | 2 | 3 |
| electric-supply | 2 | 3 |
| openmeteo | 2 | 3 |
| ofgem | 1 | 2 |
| octopus | 1 | 1 |
| octopus-adjustment | 1 | 1 |

Unsupported older versions, downgrades, registry/property-version mismatches
and changed implementation identities are rejected. Existing versions already
at the target may still need additive reconciliation. Unpackaged registered
plugins are reported and retained unchanged. Application configuration is
additive only and requires database-backed operation; application format-version
migration remains pending. No new schema is needed.

The planner canonicalises known timeout aliases before adding absent release
properties, rejects conflicting values and extension metadata, retains the
strongest sensitivity flag and preserves all unrelated installed values.
Known type/description metadata may change. Explicit blanks remain present.
Missing nonblank account-specific or protected defaults require administrator
input. The shared runtime loader validates the application settings, and the
six packaged providers expose a side-effect-free static
`validateConfiguration(PluginDefinition)` hook delegating to their typed
configuration factories. Core invokes the hook reflectively using the matching
packaged implementation, without constructing pipelines or downloading data.
This preserves the existing module dependency direction.

The immutable plan holds a private captured snapshot; only a key-level report
and change indicator are publicly available. The service publishes an encrypted
backup under `config/backups/opendata-sync-<timestamp>-<uuid>/`, then re-reads
and locks the selected scopes, rejects stale state, verifies the backup and
recalculates the plan before changing any rows. Missing application defaults
are inserted; plugin key-level inserts, updates and removal of migrated alias
keys are transactional. The registry and stored configuration version advance
together in the same transaction. Registry enabled status, existing encryption
flags and unrelated values are preserved. All selected changes commit together
or roll back. Backups are retained even if the transaction fails. Concurrent
configuration changes are detected; cross-process ETL coordination remains an
operational responsibility: stop other OpenData processes before maintenance.
The modal GUI prevents conflicting operations in its own main window.

The GUI runs preview, backup and commit off the FX thread, blocks conflicting
commands and closing during synchronisation, and refreshes after success.
Restart OpenData to ensure application-level settings are active. No editable
cells, manual restore, reset or initialisation/registration integration are
implemented in this batch. Restore still requires phase 3E, so retain ordinary
SQL Server backups as well. Maven, SpotBugs, Javadoc rendering and live database
migration acceptance remain pending local verification. Do not merge before
reviewing these results.

## Phase 3D — Ordinary configuration editing

The Configuration Management window now supports editing existing non-sensitive
operational values for one Application or individual bundled plugin scope at a
time. Double-click an eligible row or choose Edit > Edit selected property
(F2). Current remains the stored value; Pending value and Pending status show
uncommitted changes separately. Multiple edits within the selected scope can
be staged together, including coupled pool settings. Re-entering the original
value removes its pending edit.

The Core `ConfigurationEditSession` retains an opaque consistent baseline
captured during Check. The GUI only receives eligibility and type information,
and verifies the displayed stored value against the baseline before permitting
an edit. `ConfigurationEditPolicy` uses an explicit allowlist of installed
operational properties; database credentials, URLs, account numbers, endpoint
and registry metadata, arbitrary SQL identifiers, encrypted or sensitive
properties, missing properties, external plugins and Effective runtime are
not editable. Bundled plugins must have current matching configuration versions
and types; synchronise first if necessary. Supported examples include pool
sizes, execution and logging settings, timeout/retry settings, dates, weather
location, batch limits and provider directories. Account and credential changes
require a dedicated secure workflow. Common credential markers are rejected
before staging and again at Apply; this is not a general secret detection system.

Apply (Ctrl+S) validates the complete selected scope using the existing runtime
and provider validation paths, without running ETL. Changes are trimmed; ordinary
blank inputs are rejected except the optional plugin end date. No changes are
made to property metadata, registration state, encryption flags or configuration
versions. A verified encrypted backup of the selected pre-change scope is
created under `config/backups/opendata-edit-<timestamp>-<uuid>/` before any
writes. The transaction locks and compares the baseline, verifies the backup,
revalidates the proposed changes and updates only the existing selected property
values. Any mismatch or failure rolls back the transaction; the backup remains
available. No-op edits require no backup. There is no new SQL schema.

While pending values exist, navigation, Check, export, backup and Synchronise
are unavailable; the user must Apply or Discard first. Apply and Discard are
enabled only while dirty and idle. Discard requires confirmation and never
writes SQL. Closing a dirty window offers Apply, Discard or Cancel. The GUI
runs Apply off the application thread, prevents conflicting operations and
closing during persistence, reloads on success, and retains pending edits
on failure. For stale configuration, discard and Check again. Application-level
changes require restart. Other OpenData processes should be stopped during
configuration maintenance.

Restore, reset, secure credential editing and registration/setup integration
remain outside this batch. Backup restoration is still pending phase 3E.
Maven, SpotBugs, Javadoc generation and live SQL transaction/JavaFX acceptance
remain to be verified locally.

## Phase 3E — Authenticated import, restore and operational reset

`--import-config --config-dir <backup-directory>` and `--reset-config` are
implemented. Both require an explicit scope and either `--dry-run` for a
read-only preview or `--confirm` for writes. GUI File > Restore configuration
(Ctrl+O) and its toolbar icon restore the selected Application, Plugins folder
or individual registered plugin. Configuration > Reset selected operational
values to defaults remains menu-only. Both preview the exact selected scope;
Cancel is the default button and no write occurs without explicit confirmation.
Pending ordinary edits must be applied or discarded before recovery.

The format-one AES-GCM backup container remains unchanged. The new reader
authenticates the entire payload using the original installation key, checks
the format, creation timestamp, required scope and registry fields, and
reconstructs the raw snapshot including encryption flags. The canonical
snapshot representation must match the decoded fields. Ordinary release-default
exports are not importable backups. The preview shows source application
version and UTC creation time, affected keys, registry changes and plugin
version transitions without printing property values.

Restore is deliberately restricted to the same SQL Server identity and database,
with coverage of every selected scope. Extra source scopes are not applied.
Only already-registered plugins with matching implementation identities are
restored. Saved application values and encryption flags, plugin properties,
registry display metadata, enabled state and supported configuration versions
are restored exactly; keys absent in the saved selected scope are removed.
Application database routing and the database/classpath configuration-source
switch must be unchanged. The existing runtime and provider validators check
the proposed configuration; saved individually encrypted application values
must also be decryptable. Saved credentials may require a corresponding
database login at restart. A confirmed rollback to a supported earlier plugin
version is permitted, unlike ordinary synchronisation. Unsupported versions
and incompatible implementations fail closed. Changed external plugin
definitions require a provider-specific recovery workflow; restore does not
re-register plugins, create schemas, restore ETL data or modify bootstrap/key
files. The source application version is informational; compatibility depends
on the backup format, supported plugin configuration versions and validation.

Reset intentionally covers the same allowlisted existing non-sensitive
operational values as ordinary editing. It restores their packaged defaults,
not credentials, account details, arbitrary SQL identifiers, endpoint or
registry metadata, versions, encryption flags or unknown keys. Missing
properties remain the responsibility of synchronisation. Bundled plugins must
be at the current release configuration version. A selection containing an
external plugin is rejected rather than silently partially reset. Review
location, date and filesystem defaults carefully; they may differ from the
installation's operational needs.

Both operations create a new verified encrypted pre-change backup under
`config/backups/opendata-restore-<timestamp>-<uuid>/` or
`config/backups/opendata-reset-<timestamp>-<uuid>/`. The original source
backup is never overwritten. The immutable plan is revalidated against the
locked destination inside one transaction, after the pre-change backup has
been authenticated and matched to the captured state. Only property
differences are persisted. Registry metadata and versions are updated in the
same transaction when restoration requires them. Failures roll back;
stale state requires a fresh preview. No-op recovery writes nothing and
creates no backup. Stop other OpenData processes during maintenance and
restart for application-level changes.

Phase 3E introduces no database schema or Maven dependency changes.
The remaining work is initialisation/registration integration (3F) and
final review/acceptance (3G). Maven, SpotBugs, Javadoc generation and live
SQL Server/JavaFX acceptance remain to be verified locally.

## Phase 3F — First-run installation and insert-only registration

Setup, CLI Register and GUI Register/Register from File now share
`ConfigurationRegistrationService`, `ConfigurationRegistrationPlanner` and
the guarded snapshot store. Application seeding uses `ConfigurationCatalogue`;
packaged plugin definitions use the same validated resolver. Explicit deployed
definitions retain precedence for new registrations. Bootstrap-only init and
AES key-location settings are not seeded into SQL; legacy rows are retained.

Setup and transition to SQL-backed configuration insert missing values only.
Existing routing, login, configuration source and encrypted password must match
the installation using the original AES key. Ordinary SQL-backed registration
preserves existing application settings. Existing matching plugin implementations
are retained completely, including custom values, metadata, versions and enabled
state. Conflicting implementations are rejected. Use Synchronise, editing or
compatible restore for installed values; Register from File is no longer a
replacement operation. New wizard registrations are disabled; ordinary new
registrations use the supplied enabled flag. The destructive registry replacement
method has been removed.

The service captures the full installation, plans additions, verifies a
pre-change encrypted backup when recoverable configuration exists and changes
are proposed, and installs schemas only for new definitions. The locked SQL
transaction checks the captured state and backup and rejects any existing-row
replacement. Missing application values and new registry/property rows commit
together. DDL, login provisioning, backup publication and bootstrap file
replacement are outside that transaction. After commit a fresh snapshot must
match the proposal. Setup always publishes a verified initial backup (including
a no-change retry) before clearing init. If backup publication or bootstrap
completion fails after SQL commit, retry with the same connection and original
key; committed rows are retained. Ordinary registration publishes a verified
post-registration snapshot when changes occur; no-op SQL-backed registration
does not rewrite the bootstrap or create backups. A post-commit backup failure
is reported; inspect SQL and explicitly back up before proceeding. Restoring
a pre-registration backup does not unregister newly added plugins.

The backup directory is adjacent to the deployment bootstrap under backups/
(normally config/backups/). Unique names begin opendata-registration-before-,
opendata-registration- or opendata-initial-. The existing format-one encrypted
container is used; administrator credentials and key material are excluded.
The wizard progress log reports the initial backup path before Finish.
No ETL is executed. The wizard title uses the running application identity.

Regression tests cover catalogue seeding with an explicit key, retry
preservation, identity conflicts, mandatory backups, additive transactions and
initial backup publication/failure. Launcher tests exercise all six bundled
definitions. Live SQL Server setup, Maven, SpotBugs and Javadoc generation
require local acceptance. Phase 3G remains final review and acceptance.

## Phase 3G — Final review and acceptance gate

Static review of the configuration maintenance implementation identified
duplicate installation guards and automatic backup naming, a superseded
additive SQL primitive used only by early tests, and inconsistent diagnostic
masking. Shared maintenance and protection helpers now centralise these rules.
CLI detail and GUI detail/comparison mask declared sensitive values, recognised
credential names and embedded markers including AES ciphertext. Settings also
honours captured SQL encryption flags. Credential-bearing bootstrap, pool,
setup and registration records have redacted diagnostic representations.
These are defensive rules, not a general-purpose secret detector.

The packaged catalogue can be empty for external-only installations; malformed
indexes and explicit missing named definitions still fail. Restore validates
saved enabled status against registry metadata. The superseded insertMissing
transaction has been removed; regression tests exercise the real guarded
synchronisation, registration, editing and recovery paths instead.

The Maven reactor retains API/Core/Common/provider/launcher boundaries. The
parent already requires JDK 27; its diagnostic and CI build/release JDK selection
now match that requirement. The build workflow includes this feature branch
and checks the renamed Electric package and configuration service Javadocs.
Compiler release remains 24. Maven release coordinates remain unchanged until
the owner performs release versioning.

See [Phase 3G acceptance review](../development/ADR-0070-acceptance-review.md)
for remaining local verification. Source changes are implemented, not a claim
of successful live SQL Server, JavaFX, Maven or documentation acceptance.
