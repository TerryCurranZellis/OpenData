# GUI screenshot placeholders

**These files are placeholders, not authentic OpenData screenshots.** They allow the generated user and administrator manuals to embed referenced images while actual Windows JavaFX captures are pending. Replace each PNG *in place* with the reviewed screen capture; keep filenames unchanged. See the [screenshot capture plan](../development/gui-screenshot-plan.md).

Before release, replace all mandatory placeholders; review every capture for credentials, keys, personal data and sensitive paths. Capture both Execute and Dry-run confirmations: their explanatory text differs. The four additional novice-guide states below are also required for the complete walkthrough.

- [gui-splash-screen.png](gui-splash-screen.png)
- [gui-init-database-server.png](gui-init-database-server.png)
- [gui-init-application-account.png](gui-init-application-account.png)
- [gui-init-aes-key-file-chooser.png](gui-init-aes-key-file-chooser.png)
- [gui-init-review.png](gui-init-review.png)
- [gui-init-progress.png](gui-init-progress.png)
- [gui-init-success.png](gui-init-success.png)
- [gui-init-failure.png](gui-init-failure.png)
- [gui-main-window.png](gui-main-window.png)
- [gui-register-discovered.png](gui-register-discovered.png)
- [gui-register-from-file.png](gui-register-from-file.png)
- [gui-plugin-administration-confirm.png](gui-plugin-administration-confirm.png)
- [gui-plugin-detail.png](gui-plugin-detail.png)
- [gui-settings.png](gui-settings.png)
- [gui-about-dialog.png](gui-about-dialog.png)
- [gui-execute-confirm.png](gui-execute-confirm.png)
- [gui-execution-log-running.png](gui-execution-log-running.png)
- [gui-execution-log-complete.png](gui-execution-log-complete.png)
- [gui-log-viewer.png](gui-log-viewer.png)
- [gui-help.png](gui-help.png)
- [gui-dry-run-confirm.png](gui-dry-run-confirm.png)

## Additional User Guide screenshots (4.5.0)

- [gui-main-window-first-run.png](gui-main-window-first-run.png)
- [gui-plugin-enabled.png](gui-plugin-enabled.png)
- [gui-main-window-after-execute.png](gui-main-window-after-execute.png)
- [gui-execution-log-failure.png](gui-execution-log-failure.png)

All 25 PNGs are placeholders until replaced with reviewed actual captures. Use the same public-data demonstration and approved 4.5.0 build throughout.

ADR-0070: refresh `gui-main-window.png` (no main-window Save button), `gui-settings.png` (Configuration Management with Check, Synchronise, Export and Backup) and `gui-plugin-detail.png` if changed. The [capture plan, section E](../development/gui-screenshot-plan.md#e-adr-0070-additional-configuration-management-captures) lists 15 additional reserved filenames, all 15 available after Phase 3F verification. Additional files are not yet linked as images in manuals and no fabricated captures are included. Supply reviewed real PNGs before adding image references.

Phase 3D: refresh the Settings and plugin configuration images with the Pending value column. Capture the two reserved editing screenshots after validating Apply/Discard and invalid-value handling locally.

Phase 3E: refresh Settings and Configuration menu screenshots with Restore and Reset enabled when idle; capture the two reserved recovery confirmation screenshots after local verification. The initial backup capture is available after Phase 3F verification.

Phase 3F: capture `gui-config-init-backup.png` showing verified initial backup before bootstrap completion. Refresh the wizard review/progress/success and fresh main-window captures. All 40 planned screenshots can now be captured after local acceptance; no fabricated images or new broken image references have been added.
