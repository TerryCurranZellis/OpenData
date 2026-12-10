# Configure Database Access Securely — AES-256-GCM

**Applies to:** OpenData 4.x with the external AES key-file setting  
**Build requirements:** Windows PowerShell 5.1 for the supplied key generator; current Maven reactor requires JDK 26+

## Encryption design

`AesConfigurationPasswordCipher` uses AES/GCM/NoPadding with a random 12-byte nonce, a 128-bit authentication tag and a 32-byte AES key. Encrypted values use the `{aes}` prefix with Base64URL ciphertext. A new nonce is generated for every encryption, so encrypting the same password twice gives different text.

The external key file contains Base64 representing exactly 32 random bytes. **It is not encrypted.** Never commit the key file, database credentials, personal input files or usable tokens to Git or a release package.

## New installations

New installations should use the [first-run GUI wizard](first-run-initialisation.md), which provisions SQL Server using a temporary administrator connection and writes the completed `config/application.properties` only after successful setup. Choose an AES key-file path outside the source checkout; the wizard can create a new random key or validate an existing one.

For a manually prepared key on Windows PowerShell 5.1:

```powershell
.\scripts\New-ConfigurationEncryptionKey.ps1 -Path 'C:\ProgramData\OpenData\security\database.key'
```

Configure the key-file **path** through the normal bootstrap property:

```properties
security.aes-key-file=C:/ProgramData/OpenData/security/database.key
```

Do not require `OPENDATA_CONFIG_KEY_FILE` or `-Dopendata.config.key-file`. Those were legacy fallbacks; `security.aes-key-file` is the current setting. Limit access to the file and its containing directory to the OpenData runtime identity and trusted administrators using NTFS ACLs.

## Installed configuration backups

ADR-0070 supports verified encrypted configuration backups through
File > Settings > File > Backup configuration or
`opendata --application --plugin all --export-config`. The complete selected
configuration payload is encrypted using the existing external AES-256-GCM key
before any file write, including values not individually encrypted in SQL Server.
Backup directories must be access restricted, and the key must be backed up
separately using an approved secure procedure. Never commit either. Wrong keys
or tampered payloads fail verification. Restore is available for supported same-database scopes; retain normal SQL
Server database backups and bootstrap/key backups. Configuration exports do not
include provider data, run history or bootstrap/key files.

Phase 3C synchronisation creates and verifies a pre-change encrypted snapshot before each non-empty transaction. A stale snapshot, failed verification or invalid migration prevents writes. Retain these backups even after a failed migration and keep normal SQL Server backups independently of configuration restore. Stop other OpenData instances during configuration maintenance.

Phase 3D ordinary configuration editing also requires a verified encrypted pre-change snapshot and a locked stale-state check. Existing encryption flags, configuration versions and registry metadata remain unchanged. The GUI editor excludes credentials, protected properties and structural settings; it is not a secure credential entry mechanism. Retain automatic edit backups and the separate key.

Phase 3E recovery authenticates the source backup and checks its scope and database identity before preview. Explicitly confirmed restore preserves saved encryption flags and values; saved database credentials must still be valid at restart. Database routing and configuration-source changes are refused. Operational reset never resets credentials or account details. Each operation requires a new verified encrypted pre-change backup. Retain the original AES key separately. Configuration recovery is not a replacement for SQL Server recovery.

Phase 3F setup verifies an encrypted initial configuration backup using the explicitly chosen installation AES key before clearing init. Existing setup retries require matching installation credentials and preserve stored values and encryption flags. Registration creates pre-change and post-registration backups where applicable, without exporting the key or administrator credentials. A backup failure after SQL commit requires inspection and retry; never replace the original key.

## Upgrading existing installations

1. Back up the SQL Server database, writable deployment `config/application.properties` and existing encryption material securely.
2. If the application was already migrated to `{aes}`, **retain the original key file** and set `security.aes-key-file` to its correct absolute path. Do not generate a replacement key.
3. If upgrading from the old `{enc}` RSA certificate format, perform a controlled credential migration with an administrator in a disposable/test environment before production. The AES reader cannot decrypt `{enc}`. Recover the correct SQL password through the normal credential-management process; do not publish it or store it in Maven resources.
4. Verify SQL connectivity, persisted `core.application_property` values, plugin registry visibility, GUI startup and safe provider dry runs. For existing working databases keep `init=false` and do not rerun the first-run wizard.
5. Securely remove any temporary plaintext passwords. Retain old migration material only as required for recovery, outside source control.

Losing the AES key makes existing ciphertext unrecoverable. Key rotation is a separate migration: re-encrypt stored ciphertext before discarding the old key. Always validate the server TLS certificate for remote or production SQL Server connections.

See the [first-run guide](first-run-initialisation.md) and [configuration reference](../reference/configuration-reference.md).

Phase 3G shares defensive masking across CLI and GUI detail and configuration comparison. Known credential fields, sensitivity declarations and recognised embedded secret markers are masked, including AES ciphertext; captured application encryption flags also protect Settings rows. Credential-bearing records have redacted diagnostic strings. These checks do not make arbitrary custom property names safe for storing secrets. Keep backups encrypted, restrict the AES key and avoid disclosing raw SQL configuration.
