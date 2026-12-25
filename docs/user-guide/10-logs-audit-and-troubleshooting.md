# 11. Logs, Audit and Troubleshooting

**Document ID:** USER-010  
**Version:** 4.6.0  
**Status:** Current 4.6.0 candidate guidance
**Baseline date:** 3 August 2026

---

OpenData uses `java.util.logging` with console output and rotating files named
`opendata-%g.log`. File output is UTF-8; the GUI log viewer uses the same
encoding. Use `--verbose` for `FINE` output. Counts and elapsed durations may
be formatted for readability; SQL audit values retain their native types.

Concurrent plugin records contain context similar to:

```text
[2026-12-23 11:12]:[INFO]:[opendata-plugin-1][openmeteo]:[<run-uuid>]Logger - message
```

Use the UUID to correlate write-run logs with `core.PluginRun`. Dry runs do not
create `core.PluginRun` rows.

## Failure records

When a plugin fails, the log receives diagnostic context and a summary; full
stack traces are retained for failures requiring them. The write-run
`core.PluginRun.ErrorMessage` is bounded to 4,000 UTF-16 code units without
splitting a supplementary character. Consult the complete log for details:

```text
Step: load (com.towermarsh.opendata.plugin.octopus.load.OctopusLoad.load)
Error: com.towermarsh.opendata.exception.PluginException: [octopus] ...
Caused by: java.sql.SQLException: Invalid object name 'octopus.statement_file'. [sqlState=S0002, errorCode=208]
  at com.towermarsh.opendata....
```

The `Step:` line names the pipeline step (initialise, extract, transform, load
or finalise) that failed, followed by every exception in the cause chain with
its type, SQL state and error code and the first OpenData stack frames of the
root cause.

## Common failures

| Symptom | Check |
|---|---|
| Missing required `--plugin` | operational commands require `--plugin <id|all>` |
| Plugin is not registered | run `--list-plugins`, then register the definition |
| Plugin is disabled | use `--plugin <id> --enable` before running it |
| `--file` rejected | it is valid only with `--register` and one named plugin |
| `-d` starts disable | use `-n` or `--dry-run` for dry-run execution |
| Registry table missing | apply `003a-create-plugin-registry.sql` and grants |
| Plugin tables missing | check provisioning evidence and the provider SQL resource with an authorised administrator; matching re-registration does not repair schema |
| Registration fails with class not found | the provider project is not on the runtime classpath or `plugin.implementation-class` is misspelled |
| Octopus finds no files | the log lists the expected file name pattern; statements are `octopus-energy-statement-YYYY-MM-DD.pdf`, adjustments start with the account number followed by `-` |
| Configuration database fails | AES-encrypted bootstrap password, original AES key file, SQL TLS trust, URL and grants |
| Pool timeout | SQL availability, long transactions, leaked connections and parallelism |
| Malformed text or Unicode | inspect declared charset/BOM, source bytes and target capacity; do not silently replace characters or change database collation |
| HTTP request retries | check network/DNS, service response, configured attempt/time limits; mid-transfer failures do not retry automatically |
| Ofgem extraction fails | publisher page, link text and workbook layout |
| OpenMeteo fails | explicit dates, coordinates, timezone, HTTP response and array lengths |
| Octopus archive warning | commit succeeded but file move failed; reconcile ledger and directories |
| Stale `RUNNING` row | retain evidence and start a new run |

Never publish passwords, private keys, unredacted statement text or complete
configuration files. Do not rely on the shell exit code; confirm the final
application log line and every plugin summary.
