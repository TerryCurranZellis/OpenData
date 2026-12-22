# ADR-0077: Bounded asynchronous resource acquisition and concurrent ETL pipelines

- **Status:** Proposed — feasibility investigation and implementation deferred
- **Date:** 22 December 2026
- **Target release:** To be agreed; current review baseline 4.6.0
- **Decision owners:** OpenData maintainers
- **Affected modules:** opendata-api, opendata-core, opendata-plugins; launcher lifecycle where applicable
- **Related decisions:** ADR-0009 (staged ETL), ADR-0011 (JDK HTTP client), ADR-0018 (standard Java first), ADR-0034 (provenance), ADR-0038 (bounded plugin execution), ADR-0039 (transaction-owned concurrency), ADR-0041 (contextual JUL), ADR-0042 (dry run), ADR-0056 (GUI logging), ADR-0068 (provider packages), ADR-0070 (configuration), ADR-0071 (module architecture), ADR-0075 (foundation conventions).
- **Implementation prerequisite:** complete/accept ADR-0075 and agree this ADR's scope and target version. No executable code, schema or configuration change authorised by this proposal.

## 1. Context and verified baseline

The owner observed annual electricity CSV downloads (e.g. 2009 to 2025) completing sequentially. Independent resources could overlap network I/O and subsequently transformation and loading. The objective is higher throughput without compromising correctness, provider service availability, memory limits or SQL Server integrity. This is an extension of existing plugin-level parallelism, not replacement of the plugin model or a background scheduling service.

Reviewed feature-branch baseline `1d671fd444ef22c890e36ae4291f9b45057272a0`:

| Current component | Observed behaviour |
|---|---|
| PluginExecutionCoordinator | Fixed-size plugin executor; one run UUID per plugin; shared parser and transport instances; ordered result collection. |
| NesoResourceDownloader | Discovers catalogue resources, then invokes client.download in a for loop; waits for every file before returning. |
| NesoCkanClient | Discovers CSV resources, resolves HTTPS URLs including DataStore dump endpoints, assigns index-based filenames, requests one download at a time from the caller. |
| JdkHttpTransport | Creates/closes a fresh HttpClient per operation; stages each file, streams the body and publishes the completed file; maximum size supported but NESO currently requests unlimited size. |
| HttpRequests | Existing bounded retry policy, jitter, Retry-After handling and retryable status classification. Transfer retries are limited to the send boundary, not a partially consumed file body. |
| NesoResourceReader | Reads files in catalogue order, accumulating all records in a list. |
| ElectricDemandInitialise / ElectricSupplyInitialise | Extract all, transform all, load all, finalise in finally. |
| ElectricDemandLoad / ElectricSupplyLoad / JdbcUpsertExecutor | Prepared update/insert operations in one transaction per plugin load, with dry-run no-write behaviour. |
| SQLServerResource | Existing Apache Commons DBCP/Pool connection pool, with configured maximum total, idle limits and borrow wait. |
| PluginLogContext | ThreadLocal plugin/run context, not automatically inherited by resource workers. |

Existing SQL keys: demand (SettlementDate, SettlementPeriod); supply (DateTimeUtc). Different annual files must not be assumed to be disjoint, chronological or immutable. Current resource order may affect the outcome of duplicate-key updates. Review actual catalogue partitioning, historical corrections and duplicate precedence before changing load order.

## 2. Decision drivers

- Overlap network waits and processing of independent resources; avoid waiting for all annual downloads before useful processing where safe.
- Reuse HTTP connections and existing database connections; limit requests, not just threads.
- Preserve staged Initialise/Extract/Transform/Load/Finalise responsibilities and four-module dependency direction.
- Preserve exact numeric and Unicode contracts being addressed in ADR-0075, date-window filtering, HTTPS policy, provenance, dry-run semantics, audit counts and CLI/GUI behaviour.
- Bound memory, temporary disk consumption, CPU, socket/request concurrency, retries and database transactions across all plugins.
- Ensure deterministic outcomes, cancellation, cleanup, restart behaviour, and no accidental change from atomic to partially committed runs.
- Standard JDK first; no additional dependency or preview feature assumed.

## 3. Proposed architecture

### 3.1 Separate concurrency layers

Retain execution.max-parallel-plugins for top-level plugin tasks. Add a framework-owned resource execution facility that is injected through API contracts and owned by core at execution/application scope as appropriate. Provider plugins identify independent work units and supply ETL operations; they do not create competing private unbounded executors. Launcher/GUI/CLI share the same limits within an application execution scope. Independent JVMs require separate operational coordination for network quotas and database locks.

Each work unit represents a concrete catalogue resource (not necessarily a year). Candidate immutable descriptor: provider, plugin ID, run ID, stable resource ID, source URI, catalogue ordinal, source version/modification metadata, date coverage when known, and unique local path. Candidate result: bytes, rows read/inserted/updated/skipped, stage times, checksum, terminal status, safe error information. Reuse existing types where practical; names are proposals only.

### 3.2 HTTP connection reuse

Use a long-lived JDK HttpClient per compatible immutable client policy rather than per request. JDK clients already manage reusable connections and may multiplex HTTP/2 when supported; a JDBC-style manually leased socket pool is not proposed. Prefer a bounded client registry keyed by actual client configuration (e.g. connect timeout, redirect policy, proxy, TLS/authenticator isolation). Keep request timeouts, retry and status policy separate where appropriate. Do not share credentials/cookies across security contexts, weaken HTTPS/redirect checks, or change proxy/TLS settings silently.

Core owns creation, lifecycle, eviction/close, cancellation and shutdown of clients. Do not close a shared client while an active transfer uses it. Fully consume/close response streams on success, failure and retry. Review all existing construction sites and compatibility constructors before changing ownership. Support bounded shutdown and no leaked threads/sockets. Preserve staged sibling files and publish only completed validated downloads; unique paths allocated before submission, not by racing counters.

### 3.3 Execution technology options

| Option | Assessment |
|---|---|
| Bounded platform-thread executor with existing synchronous transport | Preferred first proof of concept: minimal API/exception changes, familiar cancellation and logging, sufficient for a handful of transfers. Use bounded submission/queues or sliding window; newFixedThreadPool alone does not bound its queue. |
| Virtual thread per resource task (Java 21+, current baseline Java 24+) | Strong candidate for larger blocking-I/O workloads; maintain straightforward synchronous ETL code. Do not pool virtual threads; use separate permits for scarce resources and bounded admission. Measure JDBC driver/native blocking behaviour, CPU, memory and cancellation. |
| HttpClient.sendAsync with CompletableFuture | Alternative for explicitly asynchronous HTTP; isolate blocking file/JDBC work from completion/common-pool threads. Body completion is not necessarily full stream consumption; publish only after body/file is complete. Use explicit executors and cancellation propagation. |
| Separate bounded extract, transform and load workers | Candidate later pipeline when measurements show bottlenecks differ; bounded handoff with backpressure, separate CPU and database admission limits. |
| New HTTP client/pooling library or reactive framework | Not preferred unless JDK proof of concept demonstrates a requirement it cannot meet; require dependency ADR approval. |
| Unrestricted task per file or nested executor per plugin | Rejected: multiplicative resource use, retry storms, pool starvation and unbounded queued data. |

The first implementation should compare a small bounded platform executor and virtual-thread approach using identical limits and representative workloads. Do not adopt preview structured concurrency APIs without explicit approval and build/runtime impact review. Async relative to the parent does not require every API to become asynchronous.

### 3.4 Candidate processing modes

| Mode | Behaviour | Transaction semantics |
|---|---|---|
| SEQUENTIAL | Existing processing | Existing single load transaction |
| PARALLEL_EXTRACT | Bounded downloads, then existing transform/load | Unchanged; collect in original deterministic order |
| PIPELINED_TRANSFORM | Transform each complete file while other downloads continue; ordered staging/handoff | Preserve existing atomic load; bound retained records, investigate disk-backed staging or streaming loader |
| PARTITIONED_ETL | Independent resource E/T/L/F work units, subject to proven independence and bounded writes | Per-partition commits only after explicit approval; partial success and recovery contract required |

Start with PARALLEL_EXTRACT as opt-in; sequential remains fallback. Pipelining can subsequently reduce latency and memory when resources are independently validated. A single database writer can load ordered chunks within one transaction, or staging can be populated independently and published in one controlled transaction, but both require investigation (transaction lifetime, disk/DB capacity, cleanup, and staging visibility). Do not hold a database transaction open waiting for arbitrary remote downloads by default. If per-resource transactions are selected, never describe a partially committed run as atomic or successful.

Illustrative flow (not a timing prediction):

~~~text
Initialise / discover / assign resource identity and order
                         |
                bounded admission
          +--------------+--------------+
          |              |              |
       Extract A      Extract B      Extract C
          |              |              |
      Transform A    Transform B    Transform C
          +--------------+--------------+
                         |
              bounded ordered handoff
                         |
           Load (one writer initially)
                         |
        aggregate metrics / audit / Finalise
~~~

A later partitioned mode may allow each independent resource its own load transaction and finalisation. A slow/failing resource must not cause uncontrolled accumulation of completed files or transformed records. Maintain deterministic ordering or explicitly specify duplicate precedence before allowing out-of-order writes.

## 4. Network limits and responsible acquisition

As checked on 22 December 2026, NESO [API guidance](https://www.neso.energy/data-portal/api-guidance) recommends at most one CKAN catalogue request per second and two DataStore API requests per minute. NESO may block excessive use. [NESO Open Licence](https://www.neso.energy/data-portal/neso-open-licence) also describes possible throttling. Confirm applicability to each endpoint, notably /datastore/dump/, static CSV downloads and redirects, before enabling concurrency; do not assume bulk exports are exempt. Until confirmed, use conservative DataStore limits for its dump endpoints and sequential downloads for uncertain endpoints. Respect current provider policy even if it is stricter than OpenData configuration.

Separate:
- in-flight concurrency limit (including body consumption);
- start-rate limiter (per provider/endpoint class; shared across Electric Demand and Supply and their retry attempts);
- backoff/cooldown (429, Retry-After, transient service failure);
- pending queue and total staged bytes/records limits.

Acquire admission for every network attempt including retries and redirects as applicable; review automatic redirect handling so it cannot bypass a provider limit or security policy. Use cancellable monotonic-time waits, fairness between plugins, no burst on retry, and no wait while holding unrelated database or CPU permits. Retain existing bounded retry and jitter; investigate safe whole-file retry from a clean staging path for interrupted bodies (no append to unknown partial data, no retries of permanent parse/validation failures). Avoid retry amplification at nested layers. A Retry-After exceeding permitted bounds should defer/fail safely, not be ignored. Record endpoint-class throttling and elapsed queue time without logging secrets.

Evaluate incremental acquisition separately: use catalogue resource identity and reliable modification metadata or conditional GET (ETag/Last-Modified if supported), checksums, and explicit force-refresh/backfill. Historical files may change. Only skip a resource when an accepted checkpoint proves the correct resource version was successfully committed for the intended date window/schema/parser contract. A download alone is not a completed load. Distinguish missing validators, stale cache, changed date filters and changed source corrections. Dry runs must not advance persisted checkpoints.

## 5. Database concurrency and transaction safety

Use the existing DBCP pool rather than adding a second pool. A JDBC Connection, PreparedStatement, ResultSet and transaction belong to one worker/repository and must never be shared concurrently. Borrow only for the load/audit operation, return in finally/try-with-resources, restore pooled session state. Do not hold a connection during HTTP waits or transformation. Reserve pool capacity for parent run audit, other plugins and administration; calculate effective concurrent loaders against configured maxTotal, reserve, and other borrowers. Fail/serialize safely if capacity is inadequate; do not assume all pool slots are available to this pipeline.

Keep one writer per plugin dataset initially. Before enabling parallel writes:
- prove key-range disjointness or define serialization/conflict resolution, including overlapping resources and independent JVMs;
- inspect unique keys, isolation/locking, indexes, update-then-insert races, lock escalation, transaction log growth, deadlocks and transaction-owned application locks where justified;
- use consistent key order and bounded batch/transaction size as approved;
- retry a whole transaction only after confirmed rollback and only for classified transient failures with idempotent operations; ambiguous commit requires reconciliation, not blind retry;
- preserve audit and counts, including committed versus attempted records, failed partitions and cancellations.

No DDL changes are proposed now. A resource-level audit/checkpoint table or staging schema may be justified later and requires separate approval, versioned migration, compatibility, backup/rollback and fresh-install testing. Decide whether existing audit records suffice or extend them. One parent plugin run remains the public run identity. If partial commits are authorised, expose partial state explicitly in audit/CLI/GUI and preserve committed counts; assess whether new status values require migration.

## 6. Configuration and resource budgets (proposals only)

Use ADR-0070's versioned configuration catalogue, centralised defaults and validation. No actual keys/defaults are changed by this ADR. Candidate controls:

| Control (illustrative) | Initial proof-of-concept value / requirement |
|---|---|
| execution.resource-mode | SEQUENTIAL compatibility default; opt-in PARALLEL_EXTRACT for pilot |
| execution.max-parallel-downloads | 2–4 for controlled local tests; production determined by provider policies |
| execution.max-parallel-transforms | 1–2 or measured CPU budget |
| execution.max-parallel-loads | 1 initially per dataset; application cap derived from DB capacity |
| execution.max-pending-resources | Small bounded window, e.g. 2x download limit; count active and queued work clearly |
| execution.max-staged-bytes / max-resource-bytes | Finite measured limits for disk and individual files; no unlimited default without explicit policy |
| execution.max-buffered-records / bytes | Bound transformed handoff and memory; do not retain every result in memory by accident |
| execution.database-reserved-connections | Reserve audit/admin capacity, validated against pool maximum |
| provider request interval/rate and concurrent request caps | Endpoint-class policy; conservative NESO limits above; shared within execution |
| execution cancellation/shutdown deadlines | Explicit finite bounds; coordinate HTTP timeout, retry, DB lock/borrow timeout and GUI cancellation |

Do not multiply plugin and per-resource limits without an application-wide ceiling. Multiple OpenData processes must coordinate or be configured conservatively. Keep existing --parallelism semantics for plugins; any resource CLI override or GUI configuration/progress feature requires explicit contract and documentation. Validate inconsistent settings before dispatch. Do not auto-increase concurrency based solely on CPU count or connection-pool size.

## 7. Lifecycle, errors, logging and dry run

Initialise discovers and validates the manifest once and creates an immutable plan. Assign stable ordinals and unique file destinations. Extract workers own their streams/staging files. Transform workers consume only published complete files; verify parsers and provider state are thread-safe or allocate per-task instances. Load operates at the agreed transaction boundary. Resource finalisation releases permits and temporary artifacts only after consumers finish; run-level finalisation occurs once after child tasks terminate or their termination is safely reconciled.

On failure/cancellation stop admission, cancel siblings according to policy, interrupt and close blocking I/O where supported, join workers before deleting their directories or closing shared clients/pool. Preserve interrupt status and original exceptions/suppressed cleanup failures. Current all-or-nothing mode must not load if any required extraction/transform fails. Other independent top-level plugins remain isolated per ADR-0038. If partitioned continuation is approved, track every terminal outcome and restart only safe work. No fire-and-forget work after parent run completion.

Explicitly capture PluginLogContext and open/close its scope on each worker; ThreadLocal state is not automatically propagated. Include resource identity, stage, duration, thread name and parent run UUID in JUL diagnostics; use ADR-0075 number/duration conventions; maintain existing scoped GUI handler behaviour and bounded progress updates. GUI stays responsive, no JavaFX scene updates from worker threads, no unbounded log queue. CLI returns only after child work is settled. Dry run may perform acquisition and transformation per existing rules, but never writes business data, audit/checkpoint state or persistent cache metadata, and cleans temporary work.

## 8. Phased investigation and delivery plan

| Phase | Work and gate |
|---|---|
| A77-01 | Inventory transport construction, parser safety, pool capacity, source URL classes/limits, resource overlap, actual transaction contracts, test fixtures; measure baseline. Owner agrees requirements and target version. |
| A77-02 | Prototype client reuse, bounded resource admission and provider-wide rate limiting using local mock HTTP server. Compare platform vs virtual threads; test reuse, isolation, shutdown and retry. Review before live traffic. |
| A77-03 | Opt-in bounded NESO parallel extraction, preserving manifest order, atomic load, dry run and existing pipeline contracts. Verify both plugins jointly. |
| A77-04 | Prototype per-resource transform overlap, backpressure and ordered/staged handoff; measure memory/disk/CPU. Decide whether streaming/staging is required. |
| A77-05 | Evaluate partitioned loading and transaction/audit/checkpoint strategy on disposable SQL Server database. Separate approval before changing commit boundaries or schema. May retain one writer. |
| A77-06 | Evaluate conditional acquisition, incremental refresh and recovery; extend to other providers only when independence and policy are demonstrated. |
| A77-07 | Integrate CLI/GUI configuration/progress, documentation, Javadoc, release and end-to-end tests. Agree default/fallback policy and close ADR only after owner acceptance. |

Phases are reviewable commits; each may be rejected/deferred. ADR-0075 completion is not blocked by this proposal.

## 9. Verification and measurable acceptance

Compare identical manifest, raw fixture snapshots, date filters and initial DB state. Use reproducible local HTTP tests (delayed/slow/truncated responses, redirects, 429/Retry-After, 503, invalid content, timeouts), concurrency counters, latches and controllable clocks rather than timing-only assertions. Demonstrate actual overlapping transfers with bounded maxima, rate-limit compliance across both plugins and retries, no connections or staging leaks, stable ordering, cancellation and shutdown. Test one resource, zero matches, many resources, overlapping years, duplicate keys, revised historical resource, malformed rows, large files and insufficient disk/queue capacity.

For SQL Server test clean setup and upgrade (where applicable), exact row/key/value equivalence to sequential baseline including signed/nullable decimal data, duplicate precedence, committed metrics, rollback, idempotent re-run, pool exhaustion, deadlocks and cancellation at each stage. Use read-only comparisons/checksums and actual database verification, not only mocks. Dry-run tests must assert no writes and correct skipped metrics. Verify thread context isolation and GUI/CLI completion/error/cancellation. Test concurrent unrelated plugins and multiple application instances if supported.

Measure end-to-end wall time, bytes/second, per-stage timings, queue and throttle wait, maximum in-flight requests, reused connections where observable, retries/errors, peak heap/GC, temp disk, active/waiting pool connections, lock waits, transaction log and committed rows/second. Compare sequential and candidate settings (1, 2, 3, 4 workers) with repeat runs using local fixtures; live tests must respect provider limits. Establish a target after baseline, not an invented speed-up. A mode is acceptable only with identical required results/semantics, bounded resource use, no increased uncontrolled failures and a demonstrated useful improvement. A speed improvement alone is insufficient.

Run Maven reactor tests, Checkstyle, SpotBugs, Javadoc and documented CLI/GUI end-to-end acceptance. Use approved target version for new/changed Java Javadoc, preserve existing @since, and update package-info. No build/performance test was executed for this proposal.

## 10. Consequences and open decisions

Benefits: reduced sequential network waiting; potential reuse of TCP/TLS connections; overlap of acquisition and transformation; bounded resource ownership; reusable framework for multi-resource plugins including future UK postcode/data-centre sources. Costs: more lifecycle and failure complexity, nondeterministic arrival, possible source throttling, CPU/disk/DB contention and changed transaction semantics if partitioned commits are permitted.

Open decisions: production concurrency/rate settings and endpoint classifications; platform or virtual threads; client ownership/cache bounds; ordered staging vs per-resource commits; handling duplicate keys; resource audit/checkpoint schema; compatibility and GUI visibility; performance threshold and release target. Preserve sequential fallback and current database collation. No implementation or version increment until explicitly approved.

## 11. External references

- [Java SE 24 HttpClient API](https://docs.oracle.com/en/java/javase/24/docs/api/java.net.http/java/net/http/HttpClient.html) — client reuse, synchronous/asynchronous requests, body handling and lifecycle.
- [OpenJDK JEP 444: Virtual Threads](https://openjdk.org/jeps/444) — virtual-thread model (reference to review during feasibility).
- [NESO Data Portal API guidance](https://www.neso.energy/data-portal/api-guidance) — recommended request rates and efficient fetching.
- [NESO Open Licence](https://www.neso.energy/data-portal/neso-open-licence) — dataset-specific licensing and service protection.

Provider guidance checked 22 December 2026; reconfirm before deployment. Repository findings are static review observations, not proof of runtime throughput or current production resource independence.
