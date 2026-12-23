# Dataset Lifecycle

**Document ID:** ARCH-009  
**Version:** 4.6.0  
**Status:** Baseline  
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---


## States

The diagram describes logical task stages: `CONFIGURED`, `RUNNING`,
`ACQUIRED`, `PARSED`, `PERSISTING` and the terminal outcomes `SUCCESS`,
`DRY_RUN_COMPLETE`, `FAILED` and `CANCELLED`. These are illustrative processing
states, not a separate persisted state machine. The coordinator's actual audit
status and Ofgem ingestion status remain distinct.

Each stage produces an artefact or result: typed plugin configuration from `PluginDefinition`, resolved URI,
raw source, parsed rows, validation result, target rows, import result and
final run summary. Archiving is provider-specific and follows successful
persistence where applicable. Dry runs never archive or persist provider data.

Archived inputs support reprocessing without another network request. Each run
should record software and plugin configuration versions. Dataset-specific keys,
release dates or checksums support idempotency.

![Dataset lifecycle](../diagrams/generated/dataset-lifecycle.svg){width=16cm}
