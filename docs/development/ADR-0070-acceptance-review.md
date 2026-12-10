# ADR-0070 — Phase 3G acceptance review

**Target release:** 4.5.0  
**Review date:** 10 December 2026  
**Status:** Source review and corrections; local verification required

## Review scope and decisions

Reviewed the configuration catalogue, backup/recovery, synchronisation, ordinary
editing, setup and registration services, diagnostic display paths, Maven/JPMS
boundaries and build workflow. Changes are on the feature branch only.

| Area | Finding / correction |
|---|---|
| Duplicate maintenance code | Shared installed-bootstrap guard and unique automatic backup naming |
| Obsolete code | Removed test-only insertMissing persistence and its duplicate validation |
| Secret display | Common masking for CLI detail, GUI detail and comparison, including AES markers and recognised embedded credentials |
| Record diagnostics | Redacted setup request, bootstrap, pool and registration toString |
| External-only installation | Missing packaged index permitted for catalogue listing, not strict named resolution |
| Restore | Reject saved enabled property inconsistent with registry; validate decrypted saved application values |
| Build | Align CI with JDK 27 Enforcer rule, feature branch trigger and renamed Electric Javadoc path |

No new dependency or SQL schema migration is introduced. Maven coordinates
remain at 4.4.0 pending the owner's release versioning. The release must not be
tagged as 4.5.0 until coordinates, runtime identity and generated documentation
are aligned. Existing configuration versions are not application versions.

## Local acceptance gate

Run the following from the reactor root using the project's supported JDK 27
and Maven 3.9+:

```text
mvn clean install
mvn -DskipTests javadoc:javadoc
mvn -DskipTests javadoc:aggregate
```

Regenerate the manuals/PlantUML diagrams with the existing documentation build
scripts and verify links, tables and real screenshot placement. Inspect actual
Surefire, SpotBugs and other configured quality reports; do not suppress
violations solely to pass the release gate.

- [ ] Verify the fresh wizard against an isolated SQL database, including the
  verified initial backup before init=false and all six new plugins disabled.
- [ ] Induce a backup publication failure and retry with the original key,
  verifying previously committed settings are retained.
- [ ] Re-register matching packaged and external definitions, preserving
  custom values, enabled flags, metadata and versions.
- [ ] Preview and apply synchronisation from each supported older version;
  verify custom timeouts and unknown keys survive; repeat with no changes.
- [ ] Edit operational properties; verify validation, pending changes,
  rollback, stale-state rejection and restart semantics.
- [ ] Back up and restore an application and selected plugin scope; verify
  same-database identity, original key, versions and enabled state.
- [ ] Confirm reset preserves protected values and unknown keys; test Cancel.
- [ ] Verify CLI and GUI diagnostics do not disclose fixture credentials or
  ciphertext; no real secrets in logs or screenshots.
- [ ] Check external-only catalogue handling, defaults export and disabled
  plugin selection; verify no implicit installation.
- [ ] Run provider dry-run and representative normal execution, network retry
  and archive behaviour after configuration maintenance.
- [ ] Capture/refresh the 40 planned screenshots using the screenshot plan.
- [ ] Review release version, final Git diff, dependency tree and quality
  reports before merging to main.

DDL, configuration SQL transactions, encrypted filesystem publication and
bootstrap replacement are separate failure boundaries. Stop other OpenData
instances during maintenance. Use a disposable database for destructive
acceptance cases. An automatic pre-registration backup does not unregister
new plugins on restore.

## Verification boundary

This static review does not certify live SQL Server/JavaFX acceptance,
successful Maven or Javadoc generation, or complete repository-wide Javadoc
coverage. The feature branch must pass those checks before final sign-off.
