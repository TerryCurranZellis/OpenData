# Bootstrap the OpenData SQL Server Database

**Document ID:** GUIDE-DB-BOOTSTRAP-001  
**Applies to:** Manual administrative SQL provisioning for OpenData 4.x

New graphical installations should use the [first-run SQL Server wizard](first-run-initialisation.md), which applies packaged core schema resources, installs plugin tables, and registers discovered plugins disabled. Manual SQL deployment is for controlled administration, recovery and migrations.

## Manual core script order

The canonical paths are in the repository `sql/` directory. Run the scripts in the order listed in [sql/README.md](../../sql/README.md), with a privileged SQL Server account and a backup:

```text
sql/001-create-database-and-login.sql
sql/002-create-core-schema.sql
sql/003-create-configuration-store.sql
sql/003a-create-plugin-registry.sql
sql/006-create-plugin-run-audit.sql
sql/008-grant-application-permissions.sql
sql/009-grant-shared-schema-permissions.sql
sql/010-verification-queries.sql  (read-only)
```

## Example SQLCMD session (Windows PowerShell)

Use a disposable SQL Server first and supply a secure application-login password locally; SQLCMD performs textual substitution. Do not put a production secret in version control or command transcripts.

```powershell
$server = 'localhost'
sqlcmd -S $server -E -b -i '.\sql\001-create-database-and-login.sql' -v OpenDataPassword='REPLACE_WITH_LOCAL_SECRET'

$coreScripts = @(
    '002-create-core-schema.sql',
    '003-create-configuration-store.sql',
    '003a-create-plugin-registry.sql',
    '006-create-plugin-run-audit.sql',
    '008-grant-application-permissions.sql',
    '009-grant-shared-schema-permissions.sql'
)
foreach ($script in $coreScripts) {
    sqlcmd -S $server -E -d OpenData -b -i (Join-Path '.\sql' $script)
}
sqlcmd -S $server -E -d OpenData -b -i '.\sql\010-verification-queries.sql'
```

SQL authentication and permissions depend on the deployment; `-E` is for a Windows-authenticated **administrator**, not OpenData's application SQL login.

Each provider owns its DDL in `opendata-plugins/src/main/resources/sql/plugins/<id>.sql`. Registering a provider invokes its `RegisterPlugin` hook. The application login needs appropriate DDL privileges for subsequent registrations; the first-run wizard configures this separately from the temporary administrator credentials.

Verify `core.plugin_registry`, `core.plugin_property`, `core.application_property`, plugin run audits and each provider schema. No provider should be enabled or executed merely because its schema exists.
