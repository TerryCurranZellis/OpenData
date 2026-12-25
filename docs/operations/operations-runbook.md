# Operations Runbook

> **OpenData 4.x:** For the current first-run workflow, read
> [First-run configuration wizard](../guides/first-run-initialisation.md)
> and [First-run architecture](../architecture/030-first-run-initialisation.md).
> With `init=true`, the GUI wizard runs before ordinary CLI commands; release-default export is independent of setup.


**Document ID:** OPS-RUNBOOK-001  
**Version:** 4.6.0  
**Status:** Current operational guidance; historical CLI examples retained  
**Baseline date:** 15 August 2026  

---

![OpenData operational lifecycle](../diagrams/generated/operational-lifecycle.svg)

## Preflight

1. record application/schema/documentation versions;
2. verify launcher working directory;
3. on new installations, complete the first-run wizard; on existing installations verify schema and grants before running migrations;
4. protect `config/application.properties`, the external AES key identified by `security.aes-key-file`, SQL credentials and server TLS trust;
5. verify log/input/work/archive permissions and capacity;
6. back up SQL Server and protected configuration.

## Register, inspect and administer

```text
opendata --plugin all --register
opendata --list-plugins
opendata --plugin octopus --detail
opendata --plugin octopus --disable
opendata --plugin octopus --enable
```

External definitions are accepted only as
`--plugin <id> --register --file <complete-file>`.

Use `--plugin <id> --detail` to confirm the configuration stored in SQL Server
for one registered plugin. The command requires exactly one named plugin and
does not use `--execute`.

Administration operations and `--detail` do not use `--execute`.

## Safe acceptance

1. verify the required registrations; fresh setup registers them disabled;
2. use `--detail` for each plugin to verify its stored configuration and enable only the approved test set;
3. dry-run each enabled plugin and then
   `opendata --plugin all --dry-run`;
4. perform one controlled write per plugin with `--execute`;
5. verify audit/provider rows, idempotent replay and archive behaviour;
6. test repeated plugin selection and bounded parallelism;
7. test lifecycle operations in a disposable environment.

Examples:

```text
opendata --plugin ofgem --detail
opendata --plugin ofgem --enable
opendata --plugin ofgem --dry-run
opendata --plugin ofgem --execute
opendata --plugin openmeteo --plugin ofgem --execute --parallelism 2
```

The explicit execution switch is a safety gate: `--plugin ofgem` by itself is
rejected and cannot start a data load. `--detail` is an inspection command and
does not execute the plugin.

## Stop conditions

Stop writes after transaction/permission failure, unexpected source-layout
change, unexplained hash/row-count change, persistent pool exhaustion, secret or
statement leakage, archive warning, or stale audit state.

The Java process does not currently propagate `ExecutionStatus.statusCode()` to
the operating system. Inspect final status and plugin summaries.

---

## Configuration synchronisation (ADR-0070)

Stop other OpenData instances and take a normal database backup. Run
`opendata --application --plugin all --sync-config --dry-run` and review the
key-only report. Resolve unsupported versions, conflicting timeout aliases
or missing account settings before applying. Run
`opendata --application --plugin all --sync-config` to create the verified
AES-encrypted pre-change snapshot and commit the validated changes. Retain the
backup and separate installation key; GUI/CLI restore supports compatible same-database scopes. Repeat
the preview to verify no changes remain and restart OpenData. On failure,
check the log and inspect the current configuration before retrying; do not
re-register a customised definition as a shortcut.

## Ordinary configuration changes

Stop other OpenData instances. In Settings, Check and select a scope, edit supported existing values and review the Pending value column. Apply validates the whole selected scope and writes a verified encrypted pre-change backup under `config/backups/opendata-edit-<timestamp>-<uuid>/`. On failure, retain pending values for correction or discard and Check again if the baseline is stale. Verify the stored values and restart for application settings. Keep a normal SQL Server backup independently of configuration recovery.

## Configuration recovery

Stop other OpenData instances and retain a normal database backup. Select the
original encrypted configuration snapshot and run the selected restore command
with `--dry-run`. Review affected keys and saved versions. If compatible,
repeat with `--confirm`. A new verified pre-change backup is mandatory; retain
it and the source. Use reset preview/confirmation only for supported installed
operational settings, not credentials or registration. Verify the result and
restart for application-level changes. On failure inspect the current
configuration before retrying. A stale preview requires recapture; do not
manually edit the encrypted container.

## Initialisation and new plugin registration

On fresh setup, verify the progress log contains `Verified initial configuration backup:` before Finish. Retain the initial encrypted backup and separate AES key. If backup or bootstrap publication fails after SQL commit, correct the issue and retry with the same connection and key; existing values are preserved. Stop other OpenData instances during maintenance. New plugin registration is insert-only; repeated registration of an existing matching implementation is a no-op. Use synchronisation for release changes. A pre-registration restore does not remove newly registered plugins.
