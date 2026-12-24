# 12. Maintenance and Security

**Document ID:** USER-011  
**Version:** 4.6.0  
**Status:** Current 4.6.0 candidate guidance
**Baseline date:** 15 August 2026  

---

## Routine maintenance

- review Ofgem page/workbook, Open-Meteo API and NESO catalogue/resource changes;
- monitor final status, terminal audit rows, metrics, logs and database capacity;
- reconcile Octopus input, archive and statement ledger after every warning;
- test replay/idempotency after code, schema or configuration changes;
- retain source archives and SQL backups according to policy; and
- rebuild and validate documentation when behaviour changes.

## Security controls

- keep deployment credentials and AES keys outside source control; remove legacy private PFX material from deployment and rotate exposed credentials;
- rotate any credential that may have been exposed;
- protect the external AES key and bootstrap file with operating-system ACLs;
- use a least-privilege SQL principal;
- use `encrypt=true` with a trusted SQL Server certificate and
  `trustServerCertificate=false` outside local development;
- treat downloaded workbooks, API responses and PDFs as untrusted input; and
- restrict Octopus statements, logs and backups as personal data.

Encryption of the bootstrap password is not a substitute for protecting the
AES key. Anyone with the encrypted value and original key can recover the
password. Retain secure separate copies for authenticated configuration restore;
configuration backups do not replace full database backups.

## Recovery

After a failure, confirm transaction rollback and retain the failed audit row.
Start a new run rather than changing an old row to success. After database
restore, verify configuration, plugin listing, supported dry runs and one
controlled write per plugin before resuming routine execution.

Retain `Latin1_General_CI_AS` on the current database and verify actual
Unicode and exact decimal values after restore. Do not treat changing collation
or normalising identifiers as routine repair. Preview configuration recovery
and retain the verified pre-change backup before confirming writes.

See [Backup and recovery](../operations/backup-and-recovery.md) for the complete
administrator procedure.
