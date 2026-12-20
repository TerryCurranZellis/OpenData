# ADR-0071 — Phase 7.0: Ownership and migration review

Baseline `bb88bdc314d34ceeb834b36448e75f74cd2d6892`. All Common production compilation units have a proposed disposition below. Package names are target proposals, not changes already made. The framework contracts must be usable without importing Core or third-party parser types.

## Common class disposition

| Existing class or package descriptor | Proposed owner | Phase | Action / dependency |
|---|---|---|---|
| CsvFields | Core parser / API DataRow contract | 7.3–7.4 | Hide CSVRecord; preserve aliases and missing field semantics |
| CsvRecordReader | Core parser | 7.4 | Merge with CsvDataParser; preserve filter, UTF-8 and error behaviour |
| common.csv/package-info | Core parser | 7.4 | Retire old package descriptor after consumer migration |
| SqlResourcePluginRegistrar | API adapter or Core registration service | 7.7–7.8 | Registration happens before per-run context; design service access via registration contract, not plugin Core imports |
| SqlScriptExecutor | Core database service | 7.7 | Reuse API SqlBatchParser; preserve classloader/resource and batch handling |
| AbstractJdbcUpsertAdapter | API database | 7.7 | Retain extension point; route compatible query/update mechanics through shared helpers |
| JdbcBatchExecutor | API database | 7.7 | Reconcile count contracts, bounded batches and JDBC sentinel values |
| JdbcCompletedFileKeys | Core database service or JDK-only API helper | 7.7 | Already uses JdbcQueries; preserve file-key semantics and provider ownership |
| JdbcConnectionCleanup | API database | 7.7 | Keep internal unless API consumer needs it; preserve suppressed exceptions |
| JdbcStatementBinder | API database | 7.7 | Checked binding contract; consider reuse by JdbcQueries |
| JdbcTransaction | API database | 7.7 | Preserve callback and checked failure contract |
| JdbcTransactionTemplate | API database | 7.7 | Preserve resource manager, connection lifetime and exception mapping |
| JdbcTransactions | API database | 7.7 | Single transaction primitive; preserve commit, rollback and auto-commit restoration |
| JdbcUpsertAdapter | API database | 7.7 | Retain extension contract and provider SQL ownership |
| JdbcUpsertExecutor | API database | 7.7 | Retain update/insert order, metrics and concurrency semantics |
| JdbcUpsertResult | API database | 7.7 | Preserve typed result |
| PersistenceResult | API database | 7.7 | Preserve typed result |
| common.database.jdbc/package-info | API database | 7.7 | Retire old descriptor after move |
| common.database/package-info | Core database / API registration contract | 7.7–7.8 | Retire old descriptor |
| DirectHttpDownloadStrategy | Core download | 7.2 | Merge transport with HttpDataDownloader; preserve strategy behaviour |
| HtmlLinkDiscoveryStrategy | Core discovery / download | 7.2 | Compose shared discovery and download services |
| HtmlLinkResolver | Core discovery | 7.2 | Merge compatible Jsoup mechanics; retain scoring and filtering distinctions |
| ResolvedDownload | API download model | 7.2 | Immutable result contract |
| download.strategy/package-info | Core or API download packages | 7.2 | Retire old descriptor when strategy migration complete |
| DateTimeParsers | API foundation | 7.1 | JDK-only; compare DataValues conversion semantics before moving |
| FileOperations | API foundation | 7.1 | JDK-only; preserve listing, hash, move and overwrite semantics |
| util/package-info | API foundation | 7.1 | Retire old descriptor after consumers/tests migrate |

PluginPropertyValues was already moved to API during the prior consolidation. Do not move it again or introduce an equivalent copy.

## Source-confirmed implementation candidates

Implementation status: P7-C01 through P7-C09A accepted for continuation; P7-C09B implemented for 4.5.1, acceptance pending. [Foundational utilities](phase-7-p7-c09a-foundational-utilities.md) completes Phase 7.1; [Common retirement](phase-7-p7-c09b-common-retirement.md) implements Phase 7.10 ahead of P7-C10/P7-C11. Full regression and generated-document reconciliation remain open.

| ID | Current implementations and consumers | Decision |
|---|---|---|
| P7-C01 | Core CsvDataParser and Common CsvRecordReader both open buffered reader, configure Commons CSV and iterate rows; NESO NesoResourceReader consumes Common reader, NesoCsv consumes CsvFields | One Core CSV engine, API mapper and row contract; keep provider aliases and date filters |
| P7-C02 | Core ExcelDataParser and OfgemPriceCapWorkbookExtractor both open files and WorkbookFactory workbooks | Share workbook/resource mechanics; preserve Ofgem multi-sheet period parsing, formula formatting, coordinates and lineage; do not flatten blindly |
| P7-C03 | Core JsonDataParser uses Jackson List<Map<String,String>>; OpenMeteoResponseExtractor binds OpenMeteoResponse, NesoCkanClient reads JsonNode manifest | One Core decoding service with typed list and typed document operations; provider interpretation of nested/parallel arrays and CKAN manifests remains local |
| P7-C04 | Core HttpDataDownloader, Common DirectHttpDownloadStrategy/HtmlLinkDiscoveryStrategy, OpenMeteoDownloader and NesoCkanClient construct HTTP clients and use HttpRequests.send | One shared transport with explicit request/response, status, retry and streaming policy; keep endpoint-specific request construction in providers |
| P7-C05 | Core JsoupHtmlLinkDiscoverer and Common HtmlLinkResolver both parse HTML; OfgemWorkbookDownloader uses HtmlLinkDiscoveryStrategy | Share fetch and HTML parsing; preserve selector/scoring, URI resolution and selection policies |
| P7-C06 | Core SqlServerRepository.insert and Common JdbcBatchExecutor both prepare and execute batches | Single primitive with checked count semantics; do not silently alter batch size or transaction scope |
| P7-C07 | Common AbstractJdbcUpsertAdapter and JdbcUpsertExecutor, Core configuration snapshot/initialisation and provider repositories use prepared query/update patterns | Consolidate compatible resource/binding mechanics via JdbcQueries and update helper; retain SQL, generated keys, locks, affected-row validation |
| P7-C08 | Common SqlScriptExecutor and Core SqlServerInitialiser execute batches via API SqlBatchParser | Share execution of compatible batches, preserve bootstrap administrative connection and error semantics |
| P7-C09 | Common transaction primitives and OpenMeteoRepository explicit commit; Core configuration and provider transactions require further detailed inspection | Verify nesting, isolation, auto-commit, rollback, cleanup and connection ownership before consolidation |
| P7-C09A | Relocate DateTimeParsers and FileOperations to API foundation; migrate shared conversion and filesystem callers | Preserve formats, source policies, file ownership and tests |
| P7-C09B | Retire empty Common reactor module and runtime/packaging references | After C09A validation |
| P7-C10 | Octopus family PdfTextExtractor already shares PDFBox text extraction | No proven duplicate PDF engine; consider Core service only when justified, preserve bill-specific parsing |
| P7-C11 | API DataValues, API PluginPropertyValues and Core configuration validation facades | Reuse primitive validation; retain distinct missing-value, property default and diagnostic semantics |

## Legitimate repetition — retain

Plugin execution stage methods (initialise/extract/transform/load/finalise), descriptors, enum values, record accessors, equals/hashCode and provider registrations are not duplicate business logic just because the names match. Provider SQL, natural keys, configuration keys, transformations, schema resources and billing validation are provider responsibilities. Octopus and Electric family sharing is legitimate within Plugins, not a reason to preserve the Maven Common module.

## Dependency and execution constraints

- Core provides API-defined services via dependency injection. Inspect PluginExecutionCoordinator, PluginExecutionContext and launcher construction; plugin registration has a separate lifecycle, so its service access must be designed explicitly.
- Keep API JDK-only; do not introduce Commons CSV, POI, Jackson or Jsoup types into exported contracts.
- Phase 7.1 should move DateTimeParsers and FileOperations with tests and all imports, in small independently compilable batches. Compare APIs against DataValues and avoid semantic changes during relocation.
- Design HTTP download versus in-memory response access separately; CKAN and OpenMeteo need response bodies, and HTTP retry must not accidentally retry non-idempotent requests or leak streams.
- Parser contract: List<T> as primary return, mapper for tabular rows, typed JSON document binding plus list support. Specify missing/blank values, row numbering, ordering, filtering, aliases, error context, encoding, Excel options and null handling. Preserve dry-run and provenance. No reflection-only CSV mapping requirement.
- JDBC: preserve caller-owned connection lifetime, bounded batches, count overflow, SUCCESS_NO_INFO/EXECUTE_FAILED, transaction boundaries, isolation and checked exception translation.
- Before each relocation run whole-repository reference checks including resources, scripts, build, Javadoc configuration and module boundary tests. Keep provider tests with providers and implementation tests with their new owner. Common retired after owner validation of C09A and static build/packaging review; full reactor/packaging validation remains the C09B acceptance gate.
- Phase 7.11 regenerate Javadoc rather than manually edit generated files; reconcile active documentation and historical ADR status. Live SQL Server and provider regression remain owner validation gates.

## Review/approval

Each candidate above has a stable ID and can be accepted, amended, deferred or rejected independently. The overall architecture is agreed in ADR-0071; the candidate dispositions are review proposals, not a blanket instruction to change behaviours. Phase 7.0 is an inventory and migration baseline; detailed private-method/caller checks remain mandatory within each implementation batch. Recommended first batch: 7.1 JDK-only utilities, with no parser or JDBC behavioural changes.
