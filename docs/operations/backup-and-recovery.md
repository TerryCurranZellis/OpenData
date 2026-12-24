# Backup and Recovery

**Document ID:** OPS-RECOVERY-001  
**Version:** 4.6.0  
**Status:** Current AES configuration recovery guidance  
**Baseline date:** 15 August 2026  

---

## Protected assets

- `OpenData` database including `core.plugin_registry`, properties and schema history;
- writable `config/application.properties` and the matching external AES-256 key file specified by `security.aes-key-file`;
- external complete plugin definition files retained by deployment policy;
- provider archives, logs and release/test evidence.

Restore the database, compatible application JARs, SQL scripts, bootstrap and
**matching original AES key file** as one compatible set. Do not generate a new AES
key when restoring existing `{aes}` ciphertext. Test the application SQL
principal and SQL Server TLS certificate trust settings.

Unregister removes metadata/configuration, not provider data or historical audit.
After accidental unregister, re-register the correct definition with approved
schema access and restore the intended enabled status. Matching existing
registrations retain their settings and are not a repair mechanism.

## Configuration versus database backup

ADR-0070 installed configuration backups are authenticated encrypted snapshots,
not SQL Server database backups. Preview import/reset before committing, verify
the source database and implementation identities, retain the original key and
verified pre-change backup. Restore the full database separately when provider
data or schema recovery is required. Maintain the existing database collation
and validate exact decimal values and Unicode round trips after recovery.

## Recovery verification

1. run `sql/010-verification-queries.sql`;
2. verify decryption and `--list-plugins`;
3. compare registry/status with the recovery record;
4. run `--plugin all --dry-run`;
5. perform controlled write/replay tests;
6. reconcile audit, provider data and file ledgers.
