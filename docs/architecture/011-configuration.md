# Configuration Architecture

> **OpenData 4.6.0:** Current bootstrap and configuration management.
> For the current first-run workflow, read
> [First-run configuration wizard](../guides/first-run-initialisation.md)
> and [First-run architecture](../architecture/030-first-run-initialisation.md).
> With `init=true`, the GUI wizard runs before ordinary CLI commands. Explicit configuration-management commands bypass setup; release-default export is independent of the installed database.


**Document ID:** ARCH-011  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 10 November 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

---

## Bootstrap

`config/application.properties` is read before database access, including
its `init` switch. It holds the SQL Server JDBC URL and login, a `{aes}`
encrypted database password after setup, the runtime property-source setting,
and the external AES key path `security.aes-key-file`. These settings are
loaded by `ApplicationBootstrapPropertiesLoader`; no environment or JVM property
is required for the key location. Legacy `{enc}` values are not the default for
new Version 4.0.0 installations.

## First-run setup

With `init=true`, the JavaFX wizard validates SQL Server and application
credentials, selects or creates the AES key, provisions core and plugin tables,
seeds missing release defaults, registers new plugins disabled, verifies the encrypted initial backup and finally writes `init=false`.
Administrator credentials are temporary and must not be retained.
See the [initialisation guide](../guides/first-run-initialisation.md).

## Packaged catalogue

`config/plugins/index.properties` and `config/plugins/<id>.properties` describe
plugins available for registration. In the source tree they are packaged from
`opendata-plugins/src/main/resources/config/plugins`.
The consolidated index contains all six plugin IDs.
They are not the authoritative installed state.

## Persistent registry and configuration

- `core.plugin_registry`: id, display metadata, implementation class,
  configuration version and enabled status.
- `core.plugin_property`: complete flattened definition for each registered id.
- `core.application_property`: active runtime/application configuration.

Normal execution uses `JdbcPluginRegistry` for selection. Named disabled plugins
are rejected; `all` includes only enabled rows.

## Registration sources

```text
--plugin all --register
--plugin ofgem --plugin openmeteo --register
--plugin example --register --file C:\OpenData\example.properties
```

Without `--file`, selected definitions come from the packaged catalogue. With
`--file`, exactly one named complete definition comes from an external UTF-8
properties file. The external `plugin.id` must match the selected id. `--file`
is not an invocation override.

Registration is insert-only. Matching existing implementations retain all stored settings, metadata, version and enabled state; a conflict is rejected. New registration uses `plugin.enabled`, except during setup. Use synchronisation, editing or compatible restore for installed configuration.

## Configuration maintenance and encoding

CLI and Settings workflows share Core services for inspection, default export,
encrypted backup, synchronisation, validated edits, restore and operational
reset (ADR-0070). Preview operations do not write. Confirmed changes compare
captured state and publish a verified pre-change backup as required by their
workflow. Configuration files are read with strict UTF-8 decoding and written
as UTF-8. Preserve secrets and raw property values; do not apply general Unicode
normalisation or numeric display formatting to persisted configuration.

## Failure boundary

Missing application properties and new registry definitions commit in one guarded transaction. DDL, backup publication and bootstrap-file replacement are outside that transaction. Operators must inspect both SQL
Server and the bootstrap file after interrupted registration.
