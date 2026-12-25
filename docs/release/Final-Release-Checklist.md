# Final Release Checklist

**Target:** OpenData `v4.6.0`  
**Documentation baseline:** 24 December 2026

Every checked item must reference retained evidence in
[Release-Evidence-Index.md](Release-Evidence-Index.md). Do not check an item based
only on expectation or documentation review.

## Source, version and secrets

- [ ] Release commit identified and working tree clean.
- [ ] Root Maven `revision`, filtered application identity, documentation metadata,
      changelog, release notes and intended tag agree on `4.6.0`.
- [ ] No live passwords, customer PDFs/data, backups or private deployment keys
      are present in the release archive or repository history being published.
- [ ] Release certificate/private-key handling has been reviewed and deployment
      secrets are not included in distributable output.
- [ ] Configured AES key-file and encrypted bootstrap password handling is tested
      for the supported deployment path.

## Build and quality

- [ ] `mvn -Dquality.failOnViolation=true clean install` succeeds on JDK 27+ with compiler release 24.
- [ ] The same release is smoke-tested with the packaged release runtime JDK 27.
- [ ] The already-built CLI and GUI are separately smoke-tested on Java 25; confirm the minimum runtime of all production dependencies.
- [ ] Dependency convergence and upper-bound checks pass in all four modules; compare the resolved graph to the ADR-0074 baseline.
- [ ] Windows app-image and any intended installer are validated using the build JDK.
- [ ] Checkstyle, SpotBugs, JaCoCo and dependency analysis results are
      reviewed according to the active POM configuration.
- [ ] Direct/transitive dependency and licence inventory is retained and agrees
      with `THIRD-PARTY-NOTICES.md`.
- [ ] Preview SQL Server JDBC dependency is replaced or explicitly approved.
- [ ] Packaged application launch method is tested and documented accurately.

## JavaFX GUI acceptance

- [ ] No-argument startup and `--gui` both open the JavaFX application.
- [ ] Splash screen, main window, plugin selection and menu/toolbar actions work.
- [ ] Registration, register-from-file, enable, disable and unregister workflows
      are accepted against the release database.
- [ ] Plugin detail and application log viewers show the expected information.
- [ ] Execute and Dry-run confirmations launch the correct operation.
- [ ] Live execution logging streams safely to JavaFX and Close remains disabled
      until the operation completes.
- [ ] Windows compiled Help opens when installed; built-in JavaFX Help is a
      working fallback.
- [ ] About dialog reports the final release version.
- [ ] [GUI 3.0 final acceptance checklist](../development/gui-v3.0-final-acceptance-checklist.md)
      is complete.
- [ ] All 25 release screenshots listed in the
      [GUI screenshot plan](../development/gui-screenshot-plan.md) are captured,
      reviewed and present in `docs/screenshots`, replacing the labelled placeholders.

## Documentation

- [ ] Documentation validation completes without errors.
- [ ] All PlantUML sources render and generated SVG files are inspected.
- [ ] User, Technical User, Administrator, Developer and API manuals build in required
      formats.
- [ ] README, release notes, GUI guide, migration/operations material, notices
      and security policy agree with the tested release.
- [ ] Source audit reports zero findings on the final candidate.
- [ ] Fresh strict root aggregate Javadoc reports zero warnings/errors and includes all four modules, private declarations and package links.
- [ ] Both maintained Java examples compile separately against API only; no Core/Common imports.
- [ ] No machine-specific or private paths/data appear unintentionally.

## Database and registration

- [ ] SQL scripts install into a clean database in numeric order.
- [ ] Idempotent scripts can be rerun safely where documented.
- [ ] Required configuration, audit and plugin objects exist.
- [ ] Least-privilege application login/role is verified.
- [ ] SQL Server uses validated certificate trust with
      `trustServerCertificate=false` for the release environment.
- [ ] First-run wizard provisions a disposable database, registers all six
      providers disabled, publishes the verified encrypted initial backup and
      clears `init` only on success; encrypted restart loads database properties.
- [ ] Registry list, named/repeated/all selection and enable/disable/unregister/
      re-register are accepted against SQL Server.
- [ ] External one-plugin registration file rules are accepted and invalid
      combinations rejected.
- [ ] Wrong/unavailable private key fails closed.

## CLI and plugin acceptance

- [ ] Normal runs require `--execute`/`-x`; `--dry-run`/`-n` is accepted as its
      own non-writing execution authorisation.
- [ ] All six provider dry-runs succeed without provider writes,
      audit rows or archive moves prohibited by dry-run semantics.
- [ ] `--plugin all --dry-run` succeeds with the expected enabled set and bounded
      parallelism.
- [ ] Ofgem representative write run and rollback/reconciliation are verified.
- [ ] OpenMeteo representative write run and period replacement are verified.
- [ ] Octopus electricity-only, gas-only and dual-fuel write runs are verified.
- [ ] Completed Octopus filename/hash pairs are skipped.
- [ ] Changed content under the same Octopus filename is processed as a new hash.
- [ ] Octopus source files archive only after successful commit.

## Distribution and release

- [ ] Source/binary/documentation archive contents are reviewed.
- [ ] Required licences, notices and provider attributions are included.
- [ ] SHA-256 checksums are generated after final packaging and independently
      checked.
- [ ] Release evidence index is complete; blockers are closed or approved
      waivers signed.
- [ ] Annotated tag `v4.6.0` is created only after release approval.

## Carried-forward and ADR-0075 gates

- [ ] Review class-level JaCoCo coverage and justify appropriate test exemptions against [test ownership inventory](../development/test-ownership-4.5.0.md).
- [ ] Verify ADR-0070 catalogue export, additive synchronisation, editing, backup and recovery on disposable SQL Server.
- [ ] Verify all four reactor modules resolve the root revision, filtered API metadata, launcher artifact and About/User-Agent identity.
- [ ] Verify all six providers in the packaged runtime, including Octopus Adjustment and both independent NESO pipelines; confirm no Common JAR.
- [ ] Fresh database retains `Latin1_General_CI_AS`; verify actual JDBC national bindings, supplementary characters, legacy encoded capacity and exact decimal storage using disposable fixtures.
- [ ] Confirm Unicode log readback, JUL bridge routing, numeric/currency presentation and Ofgem displayed-value policy.
- [ ] Verify normal and failed transaction/session cleanup; confirm cancellation and repeat-load behaviour.
- [ ] Retain owner approval of end-to-end acceptance and the exact release commit.
