# Configuration Reference

> **OpenData 4.x:** For new installations using the first-run workflow, read
> [First-run configuration wizard](../guides/first-run-initialisation.md)
> and [First-run architecture](../architecture/030-first-run-initialisation.md).
> With `init=true`, the GUI wizard runs before CLI commands.


**Document ID:** REF-CONFIG-001  
**Version:** 4.0.0  
**Status:** Updated bootstrap reference; original registration semantics retained  
**Baseline date:** 15 August 2026  

---

## Configuration sources

| Source | Purpose |
|---|---|
| Writable `config/application.properties` | First-run `init` gate, SQL Server connection and AES key-file location; packaged defaults apply when no writable file exists |
| Classpath `config/plugins/index.properties` | Packaged plugin catalogue used by `--plugin all --register` |
| Classpath `config/plugins/<id>.properties` | Packaged definition used when registering a named plugin without `--file` |
| External `--file <plugin.properties>` | Complete definition for one named plugin during CLI registration only |
| GUI `config/plugins/*.properties` | Filesystem definitions discovered by the JavaFX **Register** command |
| GUI **Register from File** selection | Complete definition selected from any accessible filesystem location |
| `core.application_property` | Runtime application settings after registration |
| `core.plugin_registry` | Registered plugin metadata and enabled/disabled status |
| `core.plugin_property` | Complete registered plugin definitions |

`--file` is no longer an invocation override. It is reserved for registering one
plugin and must contain the same unprefixed keys as a packaged plugin definition.

## Bootstrap configuration

On a new installation, the writable bootstrap starts with `init=true`.
After a successful first-run wizard, it contains values similar to:

```properties
init=false
application.version=4.0.0
application.use-database-properties=true
database.url=jdbc:sqlserver://localhost:1433;databaseName=OpenData;encrypt=true;trustServerCertificate=false
database.user=OpenData
database.password={aes}<encrypted-payload>
security.aes-key-file=C:/ProgramData/OpenData/security/database.key
```

The application version line above illustrates the version 4 documentation baseline; the actual artifact version is supplied by Maven metadata. The `{enc}`
RSA format is legacy and must not be used for a new installation.

Help and About do not need SQL Server. Plugin listing, administration and
execution require bootstrap database access because the persistent registry is
the system of record.

## Application configuration

After registration, `JdbcConfigurationPropertiesSource` loads
`core.application_property`. The registration command refreshes application
values and marks the encrypted database-password row with `is_encrypted=1`.

## Release defaults and encrypted installed backup (ADR-0070)

The release catalogue derives from shared application defaults and packaged
plugin definitions. `--export-defaults` produces ordinary release property files,
without reading SQL Server. `--export-config` reads selected installed scopes in
one transaction and writes `configuration-backup.properties` in a new backup
directory. Its envelope contains an AES-GCM encrypted payload preserving raw
values, application encryption flags, registry metadata, scope, database identity,
release version and UTC timestamp. A verified backup is not an editable import
file or a complete SQL database backup. The existing external key is required
and must be retained separately. Phase 3E exposes authenticated restore and operational reset. See the [command-line reference](command-line-reference.md).

## Versioned synchronisation

Use `--check-config` or `--sync-config --dry-run` to preview the same
validated plan that write-mode `--sync-config` applies. Installed values and
valid blanks take precedence. Known timeout aliases are migrated before
defaults are inserted, and obsolete alias rows alone are removed. The
configuration version advances with the registry version in one transaction.
For 4.5.0, electric-demand, electric-supply and openmeteo migrate 2 to 3,
and Ofgem migrates 1 to 2. Octopus definitions remain at 1. Unsupported
version transitions and conflicting aliases fail closed. Unpackaged plugins
are retained. An encrypted backup is mandatory before any writes; a no-op
creates no backup. See ADR-0070 for the full rules. Application synchronisation
is additive only, and requires SQL-backed configuration.

## Ordinary configuration editing

The Settings window supports non-sensitive installed operational values for
SQL-backed application configuration and current-version bundled plugins.
Pending edits are scoped to one application/plugin and validated together.
Apply writes only changed existing values, after a verified encrypted backup
and a locked baseline check. The property metadata, enabled state, encryption
flags and versions are unchanged. The ordinary editor excludes credentials,
endpoint/registry metadata, SQL identifiers, external plugins and missing
properties. Use synchronisation to introduce new defaults. Restart after
application-level changes.

## Authenticated restore and operational reset

Restore accepts the format-one encrypted installation backup, not a release
catalogue. The authenticated snapshot must match the destination SQL Server
and database, contain every selected scope, and use matching registered
implementation identities. Exact selected property values and encryption flags,
registry display metadata, enabled status and supported saved versions are
restored; absent saved keys are removed. Database routing and configuration
source cannot change. No plugin registration or schema creation takes place.
External plugin changes require a separate provider-specific workflow.

Reset restores only existing allowlisted operational values to release
defaults. Credentials, encryption flags, endpoints, account identifiers,
unknown keys, registry metadata and versions are retained. Synchronisation
introduces missing settings and upgrades older definitions. Both recovery
operations require explicit confirmation and a verified encrypted pre-change
backup before a locked, validated transaction.

## Plugin registration sources

### Packaged definition

```text
opendata --plugin ofgem --register
opendata --plugin all --register
```

The classpath catalogue determines which packaged definitions are available.

### External definition

```text
opendata --plugin example --register --file C:\OpenData\example.properties
```

The file must include at least:

```properties
plugin.id=example
plugin.display-name=Example Plugin
plugin.implementation-class=com.example.ExamplePlugin
plugin.enabled=true
plugin.configuration-version=1
dataset.id=example-data
```

It must also define at least one endpoint or typed plugin property. The id must
match the command line, and the implementation class must be loadable and
implement `OpenDataPlugin`.


### JavaFX configuration-folder registration

The JavaFX **Register** command scans `<working directory>/config/plugins` and
then the development fallback
`<working directory>/opendata-plugins/src/main/resources/config/plugins`
(and the corresponding parent-directory path when running from a child module). It
validates complete `*.properties` definitions, ignores `index.properties`, and
offers only plugin ids not already present in `core.plugin_registry`.

The JavaFX **Register from File** command uses a file chooser and reads the id
from the selected file's `plugin.id`; unlike normal GUI Register, it may be used
to replace the stored definition of an already registered plugin.

## Registered status versus definition value

`plugin.enabled` supplies the initial status when a plugin is first registered.
Thereafter `core.plugin_registry.is_enabled` is authoritative. Re-registration
preserves the existing status; use `--enable` or `--disable` to change it.

## Removal

`--unregister` removes the registry row and every `core.plugin_property` row for
the plugin. It does not remove application configuration or provider data.

## Key normalisation

Property keys and plugin ids are trimmed and lower-cased for lookup. Values are
trimmed. Plugin ids must satisfy the framework id validation and SQL check
constraint.

See [Plugin Properties Reference](plugin-properties-reference.md) and
[Plugin Registry Reference](plugin-registry-reference.md).
