# OpenData: first-run configuration wizard

**Document ID:** GUIDE-INIT-040  
**Release:** 4.6.0  
**Applies to:** SQL Server installations running the JavaFX desktop application  
**Documentation version:** 4.6.0. Core selects JavaFX 27.0.1.1; full builds require JDK 27+, with a provisional Java 25 runtime minimum.

## When the wizard runs

A new installation has a writable `config/application.properties` containing:

```properties
init=true
application.version=4.6.0
application.use-database-properties=false
```

The shipped resource inside the core JAR also has `init=true`, so a first run
without a writable file opens the wizard. The path is relative to the process
working directory (the NetBeans project working directory can differ from the
repository root). The wizard runs before ordinary GUI or CLI requests. Configuration-management commands are routed separately: release-default export works before setup; installed configuration commands require completed setup. A desktop session with JavaFX is required.

## Before starting

- Install a reachable SQL Server instance with TCP/IP enabled (default port 1433).
- Have an existing SQL-authenticated administrator account with `CREATE DATABASE`,
  `CREATE LOGIN`, database object DDL, user/role management and permission-granting rights.
- Supply a **different** strong SQL application login/password. If the SQL login
  already exists, the wizard does not reset its password; provide its current one.
- Use a writable, private path **outside source control** for the 32-byte AES key.
- Prefer a server certificate trusted by the computer. The wizard has a local-
  development-only option to trust a self-signed server certificate.
- Make a backup before re-running the wizard against an existing database.

## Wizard steps

1. **SQL Server:** enter the hostname/IP, port, desired database name (default
   `OpenData`) and *temporary* administrator SQL credentials. Choose whether to
   trust a self-signed certificate. Names are limited to letters, digits and
   underscores, and must start with a letter.
2. **Application credentials:** enter the normal OpenData SQL login, its
   password twice, and the AES key file path. If the key does not exist, setup
   generates a cryptographically random 256-bit AES key. An existing valid key
   is reused without overwriting it.
3. **Review / initialise:** confirm the database name, user and key location.
   Setup creates the database (if absent, with `Latin1_General_CI_AS` collation),
   core schema, configuration tables,
   registry, run-audit table, and `opendata_app` role. It grants the application
   login database access, installs schemas for new definitions using the temporary administrator connection,
   seeds missing release defaults and inserts new plugin definitions with
   both `core.plugin_registry.is_enabled=0` and
   `core.plugin_property.plugin.enabled=false`.
**Progress and Finish (after the three input steps):** setup verifies an encrypted initial configuration backup under
   `config/backups/opendata-initial-<timestamp>-<uuid>/`. Only then does the wizard
   write the encrypted database password and key file location to the deployment properties file, changes `init=false`, and opens
   the ordinary OpenData GUI. **No plugin runs automatically.** Enable plugins
   individually after verifying configuration.

Plugins are discovered both from the packaged classpath indexes and from
`config/plugins/*.properties`, including development source-tree fallback
paths. External files take precedence when the same ID is also packaged;
conflicting external files with the same plugin ID cause an error. An external-only installation with no packaged plugin index is supported;
plugins must still have their implementation classes on the runtime classpath.

## Completed configuration

The writable file (not the JAR resource) contains keys similar to:

```properties
init=false
application.version=4.6.0
application.use-database-properties=true
database.url=jdbc:sqlserver://localhost:1433;databaseName=OpenData;encrypt=true;trustServerCertificate=false;loginTimeout=15
database.user=OpenData
database.password={aes}<encrypted-payload>
security.aes-key-file=C:/OpenDataSecrets/opendata-aes.key
```

The file is UTF-8 and Java `Properties`-escaped; it must be read through the normal
property loader rather than parsed as simple unescaped text. Passwords use
AES-256-GCM with a new random nonce for every encrypted value. The AES key file
is **not encrypted** and must be protected with NTFS permissions. Administrator
credentials are never stored. The encrypted application credential is also
written to `core.application_property` with `is_encrypted=1`.

## Safe failure and recovery

If setup fails while creating SQL tables or registering plugins, the wizard
reports the failed operation, **does not set `init=false`**, and does not launch
the main GUI. SQL Server DDL and registration cannot be rolled back as a single
cross-database transaction. Schema scripts and insert-only configuration registration are intended to be safe to retry. Existing settings are retained; conflicting credentials or implementation identities are rejected. Inspect partial database objects, correct the problem, and
start the wizard again. Existing SQL logins and valid AES key files are not
recreated or overwritten. An existing database is not deleted.

If SQL commits but initial backup or final properties-file publication fails, fix
permissions and rerun using the same database, credentials and original AES key.
Committed configuration is retained and a verified initial backup is required. Do **not** edit `init=false` manually until the
registry and bootstrap values have been checked.

## Upgrade from OpenData 3.x

The old loader wrote to
`src/main/resources/config/application.properties` in the source tree. Version
4 uses the deployment path `config/application.properties`. For an existing,
working database, **copy the current bootstrap settings to the new location**,
add the existing AES key path as `security.aes-key-file`, and set `init=false`.
Do not use the first-run wizard to rebuild or re-register an already-running
production installation. Back up both the properties file and AES key before
upgrading. The previous JVM property `opendata.config.key-file` and environment
variable `OPENDATA_CONFIG_KEY_FILE` are deprecated fallbacks; their replacement
is `security.aes-key-file` in the properties file. The legacy `{enc}` RSA format
remains unsupported and must be migrated to `{aes}`.

## Security consideration

The current normal plugin-registration design runs database DDL via the
application connection, so the wizard adds the application login to SQL
Server's `db_ddladmin` database role to support future registrations.
This is more privileged than a pure data-processing account and is a deliberate
trade-off in this existing architecture. For hardened production deployments,
use separate administrative provisioning workflows and restrict normal runtime
permissions after setup; future plugin registrations will then need a suitably
privileged administrator session. TLS trust bypass should not be used for
remote or production databases.

## Verification queries

```sql
USE [OpenData];
SELECT [plugin_id], [is_enabled] FROM [core].[plugin_registry] ORDER BY [plugin_id];
SELECT [plugin_id], [property_value]
FROM [core].[plugin_property] WHERE [property_key] = 'plugin.enabled';
SELECT [property_key], [is_encrypted]
FROM [core].[application_property] WHERE [property_key] = 'database.password';
```

On a fresh database all plugin enabled values should be `0`/`false` until an operator enables them. A retry retains existing enabled state.

## Screenshots and architecture diagram

The capture plan is maintained in [GUI screenshot plan](../development/gui-screenshot-plan.md).
For this first-run guide, capture the following actual application views:

- `gui-init-database-server.png`: Step 1, SQL Server and administrator entries;
- `gui-init-application-account.png`: Step 2, application login and AES key;
- `gui-init-aes-key-file-chooser.png`: AES key path chooser;
- `gui-init-review.png`: Step 3, review and confirmation;
- `gui-init-progress.png`: asynchronous setup progress;
- `gui-init-success.png`: successful completion;
- `gui-config-init-backup.png`: verified initial backup in the progress log (link after the real capture is supplied);
- `gui-init-failure.png`: representative safe failure and recovery.

The following illustrations use temporary placeholders until approved captures
from the application replace them. The filenames remain stable for generated
HTML, DOCX, PDF and CHM manuals.

![OpenData first-run database server — screenshot placeholder](../screenshots/gui-init-database-server.png)

![OpenData first-run application account — screenshot placeholder](../screenshots/gui-init-application-account.png)

![OpenData first-run aes key file chooser — screenshot placeholder](../screenshots/gui-init-aes-key-file-chooser.png)

![OpenData first-run review — screenshot placeholder](../screenshots/gui-init-review.png)

![OpenData first-run progress — screenshot placeholder](../screenshots/gui-init-progress.png)

![OpenData first-run success — screenshot placeholder](../screenshots/gui-init-success.png)

![OpenData first-run failure — screenshot placeholder](../screenshots/gui-init-failure.png)

See [first-run initialisation sequence](../diagrams/source/first-run-initialisation-sequence.puml)
for the maintainable PlantUML source. Screenshots must be captured from the
running JavaFX application and checked for secrets before publication.
