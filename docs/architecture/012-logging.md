# Logging Architecture

**Document ID:** ARCH-012  
**Version:** 4.6.0  
**Status:** Current 4.6.0 logging architecture  
**Baseline date:** 15 August 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

---


OpenData uses `java.util.logging`; framework code logs through JUL rather than a separate logging implementation.
Third-party logging bridges route library diagnostics to JUL; they do not
replace the application logging contract.

One console handler and one rotating file handler are shared. The formatter
includes timestamp, level, worker thread, plugin id, run UUID, logger and
message. Rotating file output uses UTF-8; startup configures UTF-8 console
streams. Shared API date/time, duration and numeric presentation helpers
format values without changing stored metrics. GUI execution uses a scoped
handler alongside normal console and file handlers. A `ThreadLocal` `PluginLogContext` is opened and closed by the
coordinator because executor threads are reused.

`INFO` records lifecycle milestones, `WARNING` recoverable anomalies, `SEVERE`
run failures and `FINE` diagnostics. `--verbose` enables `FINE`.

API keys, passwords, tokens, secret files and credential-bearing URLs are never
logged. Headers/query parameters are redacted before diagnostics.

The entry point logs final status and elapsed duration in `finally`. Each plugin
task has a UUID shared by contextual logs and `core.PluginRun`. The Ofgem domain
ingestion row currently uses a separate identity; this is a documented audit
model gap.
