# Command-Line Use

**Document ID:** USER-CLI-005  
**Version:** 4.6.0  
**Status:** Current CLI user guidance; commands originated in earlier releases  
**Baseline date:** 15 August 2026  

---

OpenData uses one or more `--plugin` selections followed by either an
administration operation or explicitly authorised execution. A single named
plugin can also be inspected with `--detail`.

Selecting a plugin no longer starts it. Normal execution must include `--execute` or the short form `-x`. Dry-run uses `--dry-run` or `-n` instead.

## Common commands

```text
opendata --help
opendata --about
opendata --list-plugins
opendata --plugin all --register
opendata --plugin ofgem --detail
opendata --plugin example --register --file C:\OpenData\example.properties
opendata --plugin octopus --disable
opendata --plugin octopus --enable
opendata --plugin octopus --unregister
opendata --plugin ofgem --execute
opendata --plugin ofgem --dry-run
opendata --plugin all --dry-run --parallelism 3
```

## Option summary

| Option | Meaning |
|---|---|
| `-p`, `--plugin` | Plugin id, repeated/comma-separated ids, or `all` |
| `-x`, `--execute` | Explicitly authorise normal write-mode plugin execution |
| `--detail` | Show stored configuration for exactly one named registered plugin |
| `-r`, `--register` | Register new packaged plugins or one plugin supplied by `--file`; existing matching registrations are retained |
| `-u`, `--unregister` | Remove selected registered plugins and stored plugin properties |
| `--remove` | Alias for `--unregister` |
| `-e`, `--enable` | Enable selected registered plugins |
| `-d`, `--disable` | Disable selected registered plugins |
| `-f`, `--file` | Plugin definition file; registration only, one named plugin only |
| `-j`, `--parallelism` | Maximum concurrent plugin tasks, integer 1–64 |
| `-n`, `--dry-run` | Explicitly authorise non-writing execution without plugin data writes or run-audit rows |
| `-v`, `--verbose` | Detailed `FINE` logging |
| `-h`, `--help` | Command help |
| `-a`, `--about` | Graphical version/about information |
| `-g`, `--gui` | Open the JavaFX desktop (also the no-argument default) |
| `-l`, `--list-plugins` | Registered plugin ids and enabled/disabled status |

The original requested option list used `-d` twice. OpenData uses `-d` for
**disable** and `-n` for **dry-run**. The long form `--dry-run` is unchanged.
`--detail` has no short option.

## Explicit execution

The following command is intentionally incomplete and is rejected:

```text
opendata --plugin ofgem
```

Use either form:

```text
opendata --plugin ofgem --execute
opendata --plugin ofgem -x
```

A dry run uses its own explicit execution switch:

```text
opendata --plugin ofgem --dry-run
```

`--execute` cannot be combined with detail, register, unregister/remove, enable,
or disable.

## Inspecting one plugin

To see the configuration currently stored for one registered plugin:

```text
opendata --plugin ofgem --detail
```

The output shows the plugin id, name and enabled/disabled status followed by its
stored configuration properties.

`--detail` is deliberately limited to one plugin. These forms are rejected:

```text
opendata --plugin all --detail
opendata --plugin ofgem --plugin openmeteo --detail
opendata --plugin ofgem --detail --execute
```

Use `--list-plugins` first when you need to discover the available plugin ids,
then use `--detail` for the individual plugin you want to inspect.

## Rules that prevent ambiguous commands

- Normal execution requires `--plugin` and `--execute`; dry-run requires `--plugin` and `--dry-run`.
- `--detail` requires exactly one named plugin and does not use `--execute`.
- Every administration operation requires `--plugin` but does not use
  `--execute`.
- `--plugin all` cannot be mixed with named plugins.
- Detail, register, unregister, enable and disable cannot be combined with each
  other.
- `--dry-run` cannot be combined with detail or an administration operation.
- `--file` requires `--register`, exactly one named plugin, and cannot be used
  with `all`.
- Help, About, GUI and plugin listing are mutually exclusive standalone actions.

## Repeated plugin selection

```text
opendata --plugin ofgem --plugin openmeteo --execute --parallelism 2
```

Comma-separated selection remains supported:

```text
opendata --plugin ofgem,openmeteo --execute --parallelism 2
```

A named plugin runs only when it is registered and enabled. `--plugin all` with
`--execute` runs all registered enabled plugins.

Repeated and comma-separated selections are not valid with `--detail`.

## Plugin administration

Registration inserts new plugin metadata and definitions into SQL Server.
Matching re-registrations retain all installed configuration and enabled status.
Conflicting implementation identities require a dedicated migration.

```text
opendata --plugin all --register
opendata --plugin ofgem --plugin openmeteo --register
```

Use an external definition only for one plugin:

```text
opendata --plugin example --register --file C:\OpenData\example.properties
```

Inspect the stored result:

```text
opendata --plugin example --detail
```

Disable and re-enable without deleting configuration:

```text
opendata --plugin example --disable
opendata --plugin example --enable
```

Remove the registration and stored properties:

```text
opendata --plugin example --unregister
```

Unregister does not delete imported provider data or run history.

## Configuration management

ADR-0070 supports release-default export, encrypted installed backup,
installed configuration check, guarded synchronisation, import and reset:

```text
opendata --application --plugin all --export-defaults
opendata --application --plugin all --export-config
opendata --application --plugin all --check-config
opendata --plugin ofgem --sync-config --dry-run
opendata --plugin ofgem --sync-config
```

Release-default export creates a new destination under `config/defaults/` or a
new `--config-dir` destination without accessing SQL Server. Check and preview require an
initialised installation and do not write configuration. Installed backup also
requires the configured AES key. It writes a verified encrypted file in a new
backup directory, defaulting to a timestamped child of `config/backups/`.
Keep the key separately. Synchronisation creates its own verified backup before
committing; run the preview first, stop other OpenData processes, and restart
OpenData after application-level changes.

To restore selected configuration from an encrypted backup, preview first:

```text
opendata --application --import-config --config-dir "C:\OpenData\Backups\snapshot" --dry-run
opendata --application --import-config --config-dir "C:\OpenData\Backups\snapshot" --confirm
```

To reset supported installed operational values:

```text
opendata --plugin ofgem --reset-config --dry-run
opendata --plugin ofgem --reset-config --confirm
```

Both writes create a separate verified pre-change backup. Import requires the
original AES key and same database identity. Reset retains protected properties,
registry metadata and unknown keys. Neither operation recreates plugins.

See the complete [Command-Line Reference](../reference/command-line-reference.md)
or the Unix-style [`opendata(1)` manual page](../reference/opendata.1).

---

Registration is insert-only in the current release. Repeating `--register` for an existing matching implementation preserves its installed settings and enabled state; use `--sync-config` for release changes. New registration creates verified configuration backups where applicable. A different implementation identity requires a dedicated migration.
