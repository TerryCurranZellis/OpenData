# Future Architecture

**Document ID:** ARCH-015  
**Version:** 4.6.0  
**Status:** Roadmap  
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

## Near term

- remove plaintext credentials and private key material from tracked source;
- verify deployment permissions and external bootstrap/AES key locations;
- evaluate managed secret facilities for future credential providers;
- unify `core.PluginRun` and the separate ingestion/provenance identities;
- remove or clearly deprecate duplicate compatibility classes;
- publish and verify one SQL installation order;
- prove live SQL Server writes, rollback, idempotency and least privilege;
- verify executable packaging and define process exit-code mapping;
- evaluate bounded asynchronous acquisition and concurrent ETL (ADR-0077).

## Medium term

ZIP/XML/HTML-table adapters (ADR-0072), managed credential providers,
universal source archiving, quality statistics, incremental imports and stronger
operational telemetry. Typed parser contracts and module-boundary tests are
already implemented.

## Shelved or optional

Internal scheduling, browser automation, direct
Octopus account/API statement acquisition, IMAP attachment acquisition, dynamic
plugin installation and a plugin marketplace.

Database-backed application and plugin property storage is no longer future
work; it is implemented through registration and JDBC property sources. The
classpath index remains the packaged registration catalogue; SQL Server is the
installed-plugin registry. Graphical administration and configuration maintenance
are implemented.

Future changes preserve Java 24 unless a new ADR raises the baseline.
