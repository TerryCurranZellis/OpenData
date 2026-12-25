# 10. Dry Runs

**Document ID:** USER-009  
**Version:** 4.6.0  
**Status:** Current  
**Baseline date:** 15 August 2026  

---

Dry run is the recommended first execution for every enabled plugin. It still executes plugin extraction and transformation logic, but `--dry-run` itself is the explicit non-writing execution authorisation:

```text
opendata --plugin ofgem --dry-run
opendata --plugin openmeteo --dry-run
opendata --plugin octopus --dry-run
opendata --plugin octopus-adjustment --dry-run
opendata --plugin electric-demand --dry-run
opendata --plugin electric-supply --dry-run
opendata --plugin all --dry-run --parallelism 3
```

The short form is `-n` for `--dry-run`; `-x` authorises a normal write-mode execution. The `-d`
option means `--disable`.

A dry run:

- reads the persistent registry and active configuration;
- performs remote discovery/API requests or reads local source files;
- downloads replaceable working files where required;
- parses and validates data;
- reports metrics; and
- creates no plugin provider-data writes or generic `core.PluginRun` rows.

Startup still connects to SQL Server to read `core.plugin_registry` and, when
database-backed configuration is enabled, application/plugin properties. Dry run
therefore means no plugin data load, not no database connection at all.

Both Octopus providers deliberately skip their respective processed-file
ledgers in dry-run mode. They parse matching PDFs without moving them.
Dry runs may still consume network bandwidth, temporary disk space and produce
UTF-8 logs; they do not change the main table's last persisted run status/date.

Dry-run success never proves SQL DML, grants, transaction behaviour, audit
completion or archive movement. Complete a controlled write-mode acceptance run
with `--execute` before release.
