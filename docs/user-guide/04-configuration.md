# 4. Configuration

**Document ID:** USER-004  
**Documentation version:** 4.6.0  
**First-run feature baseline:** 4.0.0

## Configuration sources

OpenData reads writable deployment bootstrap properties from `config/application.properties` (relative to the working directory) or the packaged first-run defaults. When `init=true`, the JavaFX wizard runs before ordinary CLI or plugin processing. ADR-0070 release-default export works without setup; installed configuration commands require completed setup. On successful setup, the wizard writes `init=false`, enables database-backed configuration and retains the SQL application password encrypted using AES-256-GCM.

The bootstrap stores database connection values and the external key **file path** under `security.aes-key-file`. No JVM option or environment variable is required. After initialisation, application settings, plugin definitions and enabled status are stored in SQL Server:

| SQL Server table | Meaning |
|---|---|
| `core.application_property` | Application settings and encrypted secret values |
| `core.plugin_registry` | Plugin metadata and authoritative enabled status |
| `core.plugin_property` | Registered plugin configuration properties |

External properties use UTF-8 and Java properties escaping. Malformed encoding
or conflicting BOMs are rejected. Use ISO-8601 durations (for example `PT30S`)
and plain decimal values without grouping separators or currency symbols.
The display of formatted counts/currency is not a configuration file format.
Use the normal properties loader; never paste the AES key itself into `application.properties`. Protect both the file and the key path with appropriate filesystem permissions.

## Register and inspect providers

The first-run wizard discovers packaged or external plugin definitions and registers them disabled. From the GUI, **Register** scans the normal configuration folders and **Register from File** opens a JavaFX file chooser for a specific `.properties` definition.

For an existing initialised installation, the CLI supports explicit registration:

```text
opendata --plugin all --register
opendata --plugin ofgem --register
opendata --plugin ofgem --detail
opendata --plugin openmeteo --register --file C:\OpenData\openmeteo.properties
```

The external definition must include a matching `plugin.id` and a loadable implementation class. Registration is insert-only: matching registered definitions and enabled state
are preserved; conflicting implementation identities are rejected. Use Settings
or `--sync-config` for supported release configuration changes.

## Manage plugin state

```text
opendata --list-plugins
opendata --plugin octopus --enable
opendata --plugin octopus --disable
opendata --plugin octopus --detail
opendata --plugin octopus --unregister
```

After registration, `core.plugin_registry.is_enabled` is authoritative; changing `plugin.enabled` in a file alone does not change existing registry status. Unregistering removes the plugin registry entry and its stored properties, not imported provider data.

## Configuration catalogue and installed backup

Use `opendata --application --plugin all --export-defaults` to export release
defaults and `opendata --application --plugin all --export-config` to create an
encrypted backup of installed SQL configuration. The GUI Settings window
provides equivalent Export defaults and Backup commands. Default exports
contain no installation secrets; backups contain an authenticated encrypted
snapshot, not editable plaintext property files. Keep the external AES key
separately and protect backup directories. The backup is verified before
publication. Synchronise is now available. Run a preview first; confirmed synchronisation creates a verified encrypted backup, preserves local settings and applies supported migrations atomically. Stop other OpenData processes during maintenance. Restore and operational reset are available with a preview, explicit confirmation and a verified pre-change backup.
Do not re-register a customised plugin merely to add new release properties.

## Security and migrations

Do not expose the database password, AES key, SQL administrator credential, API tokens or customer billing data in source control or screenshots. The historical `{enc}`/RSA ciphertext format is not supported by the AES reader. Follow [Database access security](../guides/database-configuration-and-security.md) and [First-run migration guidance](../guides/first-run-initialisation.md) for upgrades; do not reset `init=true` on a functioning production database.

See the [full configuration reference](../reference/configuration-reference.md) and [plugin properties reference](../reference/plugin-properties-reference.md).

### Editing installed configuration

Open File > Settings, select Application or an individual synchronised bundled plugin, and double-click an eligible non-sensitive property (or use F2). Pending values are not persisted until Apply (Ctrl+S). Apply validates the selected scope and creates a verified encrypted backup before a guarded transaction. Discard clears pending edits only. Missing values, credentials and structural configuration are not editable through this ordinary editor. Restart OpenData after application-level changes.

### Restoring or resetting installed configuration

Use Settings > File > Restore configuration to select an authenticated encrypted backup for the selected scope, or Configuration > Reset selected operational values to defaults to replace supported installed non-sensitive values. Restore requires the original AES key and same database/registered implementation identities. Reset preserves protected settings, metadata and unknown keys. Neither operation recreates plugins or changes bootstrap files. Preview, confirm and retain the automatically created pre-change backup. Restart after application-level changes.
