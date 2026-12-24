# OpenData 4.6.0 GUI Screenshot Capture Plan

**Document ID:** DEV-GUI-SCREENSHOTS-001  
**Application baseline:** 4.6.0  
**Documentation version:** 4.6.0  
**Status:** Screenshots pending operator capture  
**Build JDK:** 27+ (compiler release 24)

## Purpose and storage

This supersedes the Version 3.0.0 screenshot checklist. Screenshots must depict **actual approved 4.6.0 application behaviour**, not mock-ups. The documentation includes **temporary, visibly labelled PNG placeholders** in `docs/screenshots/`. Replace each placeholder with a reviewed, real application screenshot in that same directory, retaining the filename. Keep original captures in a secure working area outside the repository until approved; do not mix screenshot assets with PlantUML sources. The document-generation pipeline supplies captions and figure numbers.

A first-run SQL Server test environment is required to capture the initialisation wizard. Use a disposable database, isolated test credentials and a non-production AES key; never display usable passwords, tokens or sensitive customer data. Record the application build or commit alongside the screenshots.

## A. Startup and first-run initialisation (8 images)

| Filename | Required content | Suggested documentation placement |
|---|---|---|
| [`gui-splash-screen.png`](../screenshots/gui-splash-screen.png) | Complete OpenData 4.6.0 JavaFX splash screen | User Guide: startup |
| [`gui-init-database-server.png`](../screenshots/gui-init-database-server.png) | Wizard **Step 1 of 3 — Database server**: hostname, TCP port, database name, administrator login, masked administrator password, and the self-signed certificate option | First-run guide: SQL Server connection |
| [`gui-init-application-account.png`](../screenshots/gui-init-application-account.png) | Wizard **Step 2 of 3 — Application account and encryption**: application login, masked password and confirmation, AES key path, Browse control | First-run guide: application credentials |
| [`gui-init-aes-key-file-chooser.png`](../screenshots/gui-init-aes-key-file-chooser.png) | JavaFX chooser for an existing or new AES key file, displaying a safe demonstration directory | First-run guide: encryption key |
| [`gui-init-review.png`](../screenshots/gui-init-review.png) | Wizard **Step 3 of 3 — Confirm installation**: non-secret server/database/account/key summary and Initialise button | First-run guide: confirmation |
| [`gui-init-progress.png`](../screenshots/gui-init-progress.png) | Configuring OpenData page, scrollable progress output while schema and plugin registration run; no exposed credentials | First-run guide: progress |
| [`gui-init-success.png`](../screenshots/gui-init-success.png) | Completed progress page with **Finish — Open OpenData** action; plugin registrations remain disabled | First-run guide: completion |
| [`gui-init-failure.png`](../screenshots/gui-init-failure.png) | Safe, representative failed setup showing the error and recovery context (for example, a disposable installation with a deliberately unavailable SQL connection); no production data | First-run guide: troubleshooting |

The first-run wizard has **three input/review steps and an additional progress state** (`InitialisationWizard`); do not describe it as a four-step form. The failure capture may require a separate test run and must not disturb a working installation.

## B. Main interface, registration and administration (7 images)

| Filename | Required content | Suggested documentation placement |
|---|---|---|
| [`gui-main-window.png`](../screenshots/gui-main-window.png) | Full main window, menu, revised paired toolbar order and blue question-mark Help, populated plugin table, status bar and selected rows | GUI user guide: overview |
| [`gui-register-discovered.png`](../screenshots/gui-register-discovered.png) | Register-discovered-plugins confirmation containing plugin IDs and definitions | GUI user guide: discovery |
| [`gui-register-from-file.png`](../screenshots/gui-register-from-file.png) | FileChooser selecting a representative `.properties` plugin definition | GUI user guide: registration |
| [`gui-plugin-administration-confirm.png`](../screenshots/gui-plugin-administration-confirm.png) | Enable/Disable/Unregister confirmation for selected plugin rows | GUI user guide: administration |
| [`gui-plugin-detail.png`](../screenshots/gui-plugin-detail.png) | Read-only plugin details, with any sensitive values masked by the actual application | GUI user guide: plugin details |
| [`gui-settings.png`](../screenshots/gui-settings.png) | Full Configuration Management window, Application selected, menu/toolbar with Check, Synchronise, Export and Backup enabled, comparison columns, status bar, secrets masked | GUI and administrator guides: settings |
| [`gui-about-dialog.png`](../screenshots/gui-about-dialog.png) | About dialogue with 4.6.0 version, runtime and project information | GUI user guide: About |

## C. Execution, logs and help (6 images)

| Filename | Required content | Suggested documentation placement |
|---|---|---|
| [`gui-execute-confirm.png`](../screenshots/gui-execute-confirm.png) | Confirmation for running selected enabled plugins | GUI user guide: execution |
| [`gui-execution-log-running.png`](../screenshots/gui-execution-log-running.png) | Live log scrolling during execution, with Close disabled | GUI user guide: live execution |
| [`gui-execution-log-complete.png`](../screenshots/gui-execution-log-complete.png) | Final execution result and enabled Close control | GUI user guide: completion |
| [`gui-log-viewer.png`](../screenshots/gui-log-viewer.png) | Existing formatted application logfile in the scrollable viewer | GUI user guide: logs |
| [`gui-help.png`](../screenshots/gui-help.png) | Installed CHM Help opened with F1 (also test the menu and blue Help icon), or the JavaFX fallback when CHM is not packaged | GUI user guide: Help |
| [`gui-dry-run-confirm.png`](../screenshots/gui-dry-run-confirm.png) | Dry-run confirmation with its distinct non-writing explanation | User Guide: first Dry-run |

## D. Additional first-time User Guide states (4 images)

| Filename | Required content | Suggested capture point |
|---|---|---|
| [`gui-main-window-first-run.png`](../screenshots/gui-main-window-first-run.png) | Six supplied registrations, all disabled, no prior run history in a new database | Immediately after Finish — Open OpenData |
| [`gui-plugin-enabled.png`](../screenshots/gui-plugin-enabled.png) | Only the demonstration Ofgem plugin enabled, visible selected checkbox and status | After confirming Enable |
| [`gui-main-window-after-execute.png`](../screenshots/gui-main-window-after-execute.png) | Successful public-data run with updated Last Run Status and Date of Last Run | After closing the successful execution window |
| [`gui-execution-log-failure.png`](../screenshots/gui-execution-log-failure.png) | Representative failed public-data run, diagnostic message and Close enabled | Separate disposable test with a controlled safe failure |

**Total: 25 PNGs.** The previous 21 are reused, including both distinct confirmation dialogs, plus four new novice-guide states. All are required for the complete illustrated guide.

## E. ADR-0070 additional configuration management captures

Refresh the existing main-window, Settings and plugin-detail captures from the
current build. The previous main-window Save button is removed. The following
additional captures are planned; filenames are reserved until real PNGs are
provided. Do not add broken image references to generated manuals or fabricate
screenshots of unavailable actions.

| Proposed filename | Required content | Documentation placement | Capture availability |
|---|---|---|---|
| `gui-config-effective-runtime.png` | Effective runtime selected; active/configured logging and masked DB credentials | GUI guide; configuration reference | Now |
| `gui-config-plugin.png` | Registered plugin selected; installed/release versions, customised and catalogue-only rows, description | GUI guide; plugin properties reference | Now |
| `gui-config-menu.png` | Configuration menu open, Check, Synchronise and operational Reset enabled when idle | GUI guide; developer GUI architecture | Now |
| `gui-config-export-directory.png` | Export defaults folder chooser with demonstration directory | GUI guide; configuration guide | Now |
| `gui-config-export-complete.png` | Successful release defaults export confirmation | GUI guide; configuration guide | Now |
| `gui-config-backup-directory.png` | Backup folder chooser in an access-restricted test location | GUI guide; security guide | Phase 3B after local verification |
| `gui-config-backup-complete.png` | Successful verified encrypted backup confirmation and safe directory path | GUI guide; operations/security guide | Phase 3B after local verification |
| `gui-config-backup-failure.png` | Generic safe backup error in disposable installation (e.g. unwritable destination) | Troubleshooting/security guide | Phase 3B after local verification |
| `gui-config-sync-preview.png` | Proposed additions/migrations, customised values retained | Configuration and GUI guides | Phase 3C after local verification |
| `gui-config-sync-complete.png` | Successful synchronisation and refreshed status | Configuration and GUI guides | Phase 3C |
| `gui-config-edit-pending.png` | Editable nonsecret property and pending changes, Apply/Discard enabled | GUI guide | Phase 3D after local verification |
| `gui-config-edit-validation.png` | Safe invalid-value validation without a database change | GUI guide; troubleshooting | Phase 3D |
| `gui-config-restore-preview.png` | Backup scope/version confirmation, without raw secrets | GUI and security guides | Phase 3E after local verification |
| `gui-config-reset-confirm.png` | Explicit destructive reset confirmation | Administrator guide | Phase 3E |
| `gui-config-init-backup.png` | Successful initial snapshot during setup | First-run guide | Phase 3F after local verification |

The original 25 screenshot paths remain mandatory; all 15 additional captures
are available after local Phase 3F acceptance (40 planned images total). Capture a command-line backup/check example as text in manuals
rather than a console screenshot. Do not capture decrypted backup contents,
AES material, real account details or actual sensitive paths. Do not alter a
working database merely to simulate an error.

## 4.5.1 toolbar amendment acceptance

Recapture the main-window, first-run and after-execute images using the revised
toolbar. Verify the left-to-right action pairs, the correct icons and tooltip
shortcuts, all nine Alt accelerators (including Alt+X, Alt+S and Alt+A; verify repeated Alt+A and disabled/empty-table behaviour), F1 and the normal Help button, and the
existing selection/confirmation/disablement rules. The existing screenshot
filenames are unchanged; do not replace placeholders with invented UI captures.

## Capture checklist

1. Use the same approved 4.6.0 build for all images; note its Git commit in the release evidence.
2. Capture at native Windows scale where possible; keep captions outside the image.
3. Remove personal paths, account numbers, passwords, SQL administrator credentials, AES key material and statement content. Do not retouch a genuinely unmasked secret: treat it as a defect.
4. Use real application states and a disposable SQL Server database for initialisation. Do not claim completion when setup fails.
5. Verify plugin status after setup, including that newly registered plugins are disabled.
6. Review image legibility at 100%. Replace all 25 placeholders before a release build; the placeholder files are only for interim documentation previews.
7. Keep historical screenshots only in historical release evidence; do not silently reuse a 3.x image for current 4.6.0 behaviour.

## Screenshots and diagrams are different assets

PlantUML diagrams are maintainable architecture illustrations; GUI screenshots must be captured from the running JavaFX application. Update `docs/diagrams/source/*.puml` whenever the corresponding architecture changes, and regenerate the SVGs using the existing documentation build.

**Placeholder policy:** The 25 PNG paths exist so that local and CI documentation
builds can resolve images while captures are being prepared. They contain
*no fabricated OpenData UI*. A passing documentation build does not mean
screenshot acceptance is complete. Use the [placeholder inventory](../screenshots/README.md)
to check replacements.

## Suggested capture order for the novice walkthrough

Use a disposable database and the public Ofgem plugin, not customer billing files. Capture wizard steps and first-run disabled table first, then selection/detail, Enable confirmation and enabled table, Dry-run confirmation, running/completed execution, normal Execute confirmation and post-run table. Capture settings, logs, About, Help and startup separately as needed. Registration discovery may report no new plugins after initialisation; capture an actual discovery confirmation in an isolated test environment with an approved unregistered definition, not by altering a working production database. Capture initialisation failure and execution failure in separate controlled tests. Use a non-personal weather location and redact sensitive file paths, account information and other identifiers. The InitialisationWizard title now uses the running application identity; verify it during final capture.

For the phase 3C captures, use a disposable database with a prior supported plugin configuration version, a customised legacy timeout and a missing retry setting. Capture the scrollable confirmation report before pressing OK, then the success dialog (safe backup path) and refreshed version/status. A repeat synchronisation should show no changes. Do not use a production database to manufacture a migration or failure.

For phase 3D, refresh `gui-settings.png` and `gui-config-plugin.png` to show the Pending value column. Capture `gui-config-edit-pending.png` with a staged non-sensitive value, the unchanged Current value, Pending status and enabled Apply/Discard. Capture `gui-config-edit-validation.png` after attempting an invalid value (for example logging.file-count=abc); include the safe error dialog and retained pending value. Use a disposable installation and discard the invalid edit. Optional supplementary captures: F2 edit dialog and dirty-close Apply/Discard/Cancel prompt. No extra mandatory filenames are introduced.

For Phase 3E capture `gui-config-restore-preview.png` with an authenticated backup's creation time, source release and key-only version/scope report, and `gui-config-reset-confirm.png` with proposed operational replacements and Cancel as the default. Refresh `gui-settings.png` and `gui-config-menu.png` for the enabled Restore and menu-only Reset. Use a disposable test database and non-sensitive examples; never expose the key or decrypted values. The initial backup capture is available after Phase 3F verification.

For Phase 3F, capture `gui-config-init-backup.png` showing the wizard progress log with `Verified initial configuration backup:` and the safe destination path before `init=false` completion. Refresh `gui-init-review.png`, `gui-init-progress.png`, `gui-init-success.png` and `gui-main-window-first-run.png` using a fresh disposable database. The successful progress screen should show the backup, final bootstrap completion and enabled Finish button; do not expose the key or real credentials. No extra mandatory paths are added.
