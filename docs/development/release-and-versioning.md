# Release and Versioning

**Document ID:** DEV-RELEASE-001
**Version:** 4.6.0  
**Status:** Current release process
**Baseline date:** 15 August 2026  

---

## Version source

The root Maven `revision` property is the single build version. Version 4.6.0
is the current release candidate on the ADR-0075 feature branch. Release notes
and the Git tag must use the same version; the previous release history is retained.

## Release gate

The Version 4.6.0 release candidate requires:

- clean `mvn clean verify` output on JDK 27 with compiler release 24;
- zero findings from the source documentation audit and zero warnings/errors
  from fresh strict aggregate Javadoc;
- separate API-only compilation of the two documentation examples;
- documentation validation and successful diagram rendering;
- clean/repeat SQL Server installation;
- successful first-run wizard on a disposable clean database, with six
  disabled registrations, verified encrypted initial backup and `init=false`;
- successful restart using the encrypted bootstrap password, followed by
  registration lifecycle and repeat-setup checks;
- least-privilege verification for the application principal;
- successful individual dry runs for all six providers and `all`;
- completed JavaFX GUI acceptance, Help verification and the 25 release screenshots listed in the [capture plan](gui-screenshot-plan.md);
- register/list/enable/disable/unregister lifecycle acceptance;
- representative write-mode, rollback and idempotency tests;
- duplicate and changed-file tests for Octopus statements;
- confirmation that private keys, plaintext credentials, customer PDFs and
  database backups are absent from Git history and release artefacts;
- AES key-file configuration and protected credential recovery verification; and
- resolved critical gaps or an explicit documented release waiver.

## Procedure

1. update the Maven version, changelog and release notes;
2. freeze ADR statuses and documentation baseline dates;
3. run the release gate from a clean checkout;
4. create the source and application artefacts and checksums;
5. tag the exact approved and verified release commit as `v4.6.0`;
6. publish artefacts and notices; and
7. retain test, dependency, database and documentation evidence.

## Compatibility

Patch releases preserve documented CLI and schema behaviour. Breaking CLI,
configuration, plugin-contract or database changes require migration notes and
an appropriate semantic-version increment. Historical Version 1.0.0 release
records remain unchanged.
