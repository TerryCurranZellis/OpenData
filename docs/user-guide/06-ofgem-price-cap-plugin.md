# 6. Ofgem Price-Cap Plugin

**Document ID:** USER-006  
**Version:** 4.6.0  
**Status:** Runtime implemented; acceptance required  
**Baseline date:** 15 August 2026  

---

The Ofgem plugin opens the official Energy Price Cap page, discovers the current
“Final levelised cap rates model” workbook, downloads the XLSX file and extracts
annual levelised default-tariff-cap values.

Register and test:

```text
opendata --plugin ofgem --register
opendata --plugin ofgem --enable
opendata --plugin ofgem --dry-run
opendata --plugin ofgem --execute
```

Normal execution requires `--execute` or `-x`; dry-run uses `--dry-run` or `-n` as its own execution authorisation.

For an installed provider, review and synchronise its release configuration
in Settings, then edit supported operational properties and Apply. For a new
registration only, use a complete definition with `--register --file`.
Re-registration does not replace installed settings; `--file` is not a run option.

The published displayed workbook amounts remain authoritative. OpenData parses
them as exact GBP decimals, compares against numeric cell representations for
precision diagnostics, and validates the destination precision and scale.
A blank or dash display is omitted, not treated as a zero amount. Formatting
in logs does not alter the amount stored in SQL Server.

Dry run proves discovery, download, parsing and validation only. A write run can
archive the workbook, record source URI/size/SHA-256, upsert the effective period
and transactionally replace the period's facts.

After a write run verify the plugin summary, `core.PluginRun`,
`core.ingestion_run`, `core.source_file`, `ofgem.price_cap_period` and
`ofgem.price_cap_level`.

The generic `core.PluginRun` UUID and Ofgem's numeric `core.ingestion_run`
identity are separate; correlate by plugin, time, source URI and log context.
