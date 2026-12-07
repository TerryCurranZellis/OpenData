# OpenData 4.5.0 GUI Screenshot Capture Plan

**Document ID:** DEV-GUI-SCREENSHOTS-001  
**Application baseline:** 4.5.0  
**Documentation version:** 4.0.0  
**Status:** Screenshots pending operator capture  
**Build JDK:** 27+ (compiler release 24)

## Purpose and storage

This supersedes the Version 3.0.0 screenshot checklist. Screenshots must depict **actual 4.5.0 application behaviour**, not mock-ups. The documentation includes **temporary, visibly labelled PNG placeholders** in `docs/screenshots/`. Replace each placeholder with a reviewed, real application screenshot in that same directory, retaining the filename. Keep original captures in a secure working area outside the repository until approved; do not mix screenshot assets with PlantUML sources. The document-generation pipeline supplies captions and figure numbers.

A first-run SQL Server test environment is required to capture the initialisation wizard. Use a disposable database, isolated test credentials and a non-production AES key; never display usable passwords, tokens or sensitive customer data. Record the application build or commit alongside the screenshots.

## A. Startup and first-run initialisation (8 images)

| Filename | Required content | Suggested documentation placement |
|---|---|---|
| [`gui-splash-screen.png`](../screenshots/gui-splash-screen.png) | Complete OpenData 4.5.0 JavaFX splash screen | User Guide: startup |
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
| [`gui-main-window.png`](../screenshots/gui-main-window.png) | Full main window, menu, toolbar, populated plugin table, status bar and selected rows | GUI user guide: overview |
| [`gui-register-discovered.png`](../screenshots/gui-register-discovered.png) | Register-discovered-plugins confirmation containing plugin IDs and definitions | GUI user guide: discovery |
| [`gui-register-from-file.png`](../screenshots/gui-register-from-file.png) | FileChooser selecting a representative `.properties` plugin definition | GUI user guide: registration |
| [`gui-plugin-administration-confirm.png`](../screenshots/gui-plugin-administration-confirm.png) | Enable/Disable/Unregister confirmation for selected plugin rows | GUI user guide: administration |
| [`gui-plugin-detail.png`](../screenshots/gui-plugin-detail.png) | Read-only plugin details, with any sensitive values masked by the actual application | GUI user guide: plugin details |
| [`gui-settings.png`](../screenshots/gui-settings.png) | Application configuration display without decrypted secrets | Administrator guide: settings |
| [`gui-about-dialog.png`](../screenshots/gui-about-dialog.png) | About dialogue with 4.5.0 version, runtime and project information | GUI user guide: About |

## C. Execution, logs and help (6 images)

| Filename | Required content | Suggested documentation placement |
|---|---|---|
| [`gui-execute-confirm.png`](../screenshots/gui-execute-confirm.png) | Confirmation for running selected enabled plugins | GUI user guide: execution |
| [`gui-execution-log-running.png`](../screenshots/gui-execution-log-running.png) | Live log scrolling during execution, with Close disabled | GUI user guide: live execution |
| [`gui-execution-log-complete.png`](../screenshots/gui-execution-log-complete.png) | Final execution result and enabled Close control | GUI user guide: completion |
| [`gui-log-viewer.png`](../screenshots/gui-log-viewer.png) | Existing formatted application logfile in the scrollable viewer | GUI user guide: logs |
| [`gui-help.png`](../screenshots/gui-help.png) | Installed CHM help opened from GUI, or the implemented fallback when CHM is not packaged | GUI user guide: Help |
| [`gui-dry-run-confirm.png`](../screenshots/gui-dry-run-confirm.png) | Dry-run confirmation with its distinct non-writing explanation | User Guide: first Dry-run |

## D. Additional first-time User Guide states (4 images)

| Filename | Required content | Suggested capture point |
|---|---|---|
| [`gui-main-window-first-run.png`](../screenshots/gui-main-window-first-run.png) | Six supplied registrations, all disabled, no prior run history in a new database | Immediately after Finish — Open OpenData |
| [`gui-plugin-enabled.png`](../screenshots/gui-plugin-enabled.png) | Only the demonstration Ofgem plugin enabled, visible selected checkbox and status | After confirming Enable |
| [`gui-main-window-after-execute.png`](../screenshots/gui-main-window-after-execute.png) | Successful public-data run with updated Last Run Status and Date of Last Run | After closing the successful execution window |
| [`gui-execution-log-failure.png`](../screenshots/gui-execution-log-failure.png) | Representative failed public-data run, diagnostic message and Close enabled | Separate disposable test with a controlled safe failure |

**Total: 25 PNGs.** The previous 21 are reused, including both distinct confirmation dialogs, plus four new novice-guide states. All are required for the complete illustrated guide.

## Capture checklist

1. Use the same approved 4.5.0 build for all images; note its Git commit in the release evidence.
2. Capture at native Windows scale where possible; keep captions outside the image.
3. Remove personal paths, account numbers, passwords, SQL administrator credentials, AES key material and statement content. Do not retouch a genuinely unmasked secret: treat it as a defect.
4. Use real application states and a disposable SQL Server database for initialisation. Do not claim completion when setup fails.
5. Verify plugin status after setup, including that newly registered plugins are disabled.
6. Review image legibility at 100%. Replace all 25 placeholders before a release build; the placeholder files are only for interim documentation previews.
7. Keep historical screenshots only in historical release evidence; do not silently reuse a 3.x image for current 4.5.0 behaviour.

## Screenshots and diagrams are different assets

PlantUML diagrams are maintainable architecture illustrations; GUI screenshots must be captured from the running JavaFX application. Update `docs/diagrams/source/*.puml` whenever the corresponding architecture changes, and regenerate the SVGs using the existing documentation build.

**Placeholder policy:** The 25 PNG paths exist so that local and CI documentation
builds can resolve images while captures are being prepared. They contain
*no fabricated OpenData UI*. A passing documentation build does not mean
screenshot acceptance is complete. Use the [placeholder inventory](../screenshots/README.md)
to check replacements.

## Suggested capture order for the novice walkthrough

Use a disposable database and the public Ofgem plugin, not customer billing files. Capture wizard steps and first-run disabled table first, then selection/detail, Enable confirmation and enabled table, Dry-run confirmation, running/completed execution, normal Execute confirmation and post-run table. Capture settings, logs, About, Help and startup separately as needed. Registration discovery may report no new plugins after initialisation; capture an actual discovery confirmation in an isolated test environment with an approved unregistered definition, not by altering a working production database. Capture initialisation failure and execution failure in separate controlled tests. Use a non-personal weather location and redact sensitive file paths, account information and other identifiers. The current InitialisationWizard source still has a hard-coded 4.0.0 title; correct or explicitly resolve this version-label discrepancy before final capture.
