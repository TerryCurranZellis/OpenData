# ADR-0072: Extended Data Format Parsing and Structured Data Acquisition

| Attribute | Value |
|---|---|
| Status | Proposed |
| Date | 2026-12-20 |
| Project | OpenData |
| Target architecture | Four-module architecture following ADR-0071 |
| Target release | To be agreed after ADR-0071 acceptance |
| Decision type | Future framework capability |
| Implementation | Deferred until ADR-0071 is merged and accepted |

## 1. Context

OpenData acquires structured datasets using CSV, Excel and JSON services, HTML
link discovery and provider-specific PDF extraction. Some public datasets are
available only as XML documents, XML feeds or tables embedded in web pages.
Supporting these sources would broaden the ETL framework without requiring
each new provider to implement its own parsing and resource-management logic.

The proposal builds on the generic typed parsing contracts and four-module
architecture being established by ADR-0071. It does not interrupt P7-C10,
P7-C11 or Phase 7.11, and does not authorise a release-version change or new
production dependency at this stage. Potential consumers include government
statistics, regulatory publications, planning registers, energy infrastructure
and future data-centre research. Acquisition remains within OpenData; analytical
modelling remains outside the scope of this decision.

## 2. Proposed decision

Add reusable XML and HTML table parsing services, with typed result mapping and
explicit resource limits. Assess streaming XML and bounded ZIP/GZIP extraction
as related capabilities. Record other formats for future assessment rather than
committing to their implementation.

Preserve the existing module boundaries:

| Module | Ownership |
|---|---|
| opendata-api | JDK-only service contracts, immutable options, format-neutral data models and shared conversion/validation utilities |
| opendata-core | XML parsing engines, Jsoup HTML table extraction, bounded archive extraction, HTTP transport, resource lifecycle and shared service implementations |
| opendata-plugins | Source selection, field mapping, source-specific semantics, validation, ETL and persistence |
| opendata-launcher | Runtime assembly and cross-module integration tests |

API must not depend on Core, Plugins or Launcher. Core and Plugins depend on API
but not on one another. No Common module is to be reintroduced. Plugins obtain
services through PluginExecutionContext (or an explicitly approved equivalent
API contract), not via Core imports or duplicate parser instances. Preserve
existing context construction and test compatibility deliberately.

Use existing DataRow for rectangular HTML tables; reuse DateTimeParsers,
DataValues and FileOperations for appropriate conversions and file operations.
Preserve native Java types, record immutability, null/missing distinctions,
ordering, provider-specific validation and source provenance. Do not impose
tabular mappings on hierarchical XML or create a mandatory Map<String,String>
intermediate for typed records.

## 3. XML parsing

### 3.1 Candidate technologies

| Technology | Role and trade-offs |
|---|---|
| JDK StAX (javax.xml.stream) | Preferred initial streaming pull parser; bounded traversal of selected records |
| JDK DOM and XPath | Optional bounded tree navigation and expressive selection for smaller documents |
| JDK SAX | Alternative event-driven processing for large files; assess only if StAX is insufficient |
| JDK JAXP schema validation | Optional XSD validation against explicitly supplied local schemas |
| Jackson XML | Candidate for direct mapping into typed records; assess compatibility with existing Jackson version, namespace handling, annotations and security configuration |
| Jakarta XML Binding (JAXB) | Alternative for schema-generated or schema-centric models; no dependency proposed unless a concrete source justifies it |

Prefer JDK XML facilities for the first implementation, with Core owning the
engine even when it is JDK-only. Assess Jackson XML if typed object mapping
offers material advantages. Do not fix library versions until Phase 8.0
dependency and licence review. No third-party types may leak into public API.

### 3.2 Candidate API contracts

Names and signatures are illustrative; Phase 8.1 must establish the exact
contract before implementation. Candidate API types are XmlParserService,
XmlParserOptions, XmlValue and a namespace-aware element selector. Core may
implement XmlDataParser and a streaming reader. Prefer one authoritative
engine per parsing mode, sharing common configuration and security policies.

Illustrative operations:

```java
<T> List<T> read(
        Path source,
        XmlParserOptions options,
        Function<? super XmlValue, ? extends T> mapper
) throws IOException;

<T> T readDocument(
        Path source,
        Class<T> type
) throws IOException;

<T> List<T> readList(
        Path source,
        Class<T> type
) throws IOException;
```

The typed document/list overloads are conditional on a suitable binding engine.
List mapping must explicitly define the record/container element, either
through options or a documented mapping convention. Provide a bounded
streaming callback or closeable reader for large files; do not require a
complete List<T> allocation for all XML sources. Clarify resource ownership,
early cancellation, checked exceptions and whether returned values remain
usable after parsing closes. Reuse existing parser error conventions.

### 3.3 Functional requirements

- XML declaration, encoding, BOM and explicit source-size policy.
- Namespaces, qualified names, attributes, text, CDATA, nested elements and
  repeated elements; distinguish absent values from present empty values.
- Explicit record selection using namespace-aware paths; assess XPath for
  bounded documents, not as a promise of arbitrary streaming XPath.
- Optional XSD validation using approved local schema resources. Distinguish
  syntactic, schema and provider semantic failures.
- Deterministic document order, source record index and line/column diagnostics
  where the parser supports them.
- Support file input and in-memory documents where bounded; streaming input
  ownership must be explicit.
- Test UTF-8 and other declared encodings, malformed documents, default and
  prefixed namespaces, repeated/nested elements, invalid schemas and large
  synthetic documents. RSS/Atom, KML, GML and SOAP are candidate XML consumers,
  not promised domain-specific implementations.

### 3.4 Security requirements

Treat all remote and local input as untrusted. Disable DTDs and external entity
resolution by default, prevent external schema and stylesheet retrieval,
disable XInclude and unsafe polymorphic binding where applicable, and fail
closed if mandatory parser protections cannot be configured. Do not rely
solely on a library's default settings. Configure every parser factory and
schema validator independently and test the resulting behaviour.

No implicit filesystem or network access during parsing or validation.
Resolve approved local schemas through a controlled resolver only; arbitrary
remote schema imports are forbidden. Enforce configurable limits for input
bytes, nesting depth, attributes, text length, record count and other
expansion-sensitive structures, with conservative defaults and explicit
failure diagnostics. Include tests for XXE, external DTDs, entity expansion,
external schema retrieval and excessive nesting. Never log complete sensitive
documents or their secrets.

## 4. HTML table parsing

### 4.1 Engine and contracts

Reuse the existing Core Jsoup dependency and shared HTTP transport. HTML link
discovery (P7-C05) and HTML table extraction are different operations; they may
share document loading and encoding policy but must not duplicate downloading.
No browser automation or new third-party dependency is proposed for the first
implementation.

Candidate API types: HtmlTableParserService, HtmlTableParserOptions and, if
needed, a table metadata or cell provenance model. Candidate Core implementation:
HtmlTableDataParser. Use DataRow and the existing typed mapper/filter conventions.

```java
<T> List<T> read(
        Path source,
        HtmlTableParserOptions options,
        Function<? super DataRow, ? extends T> mapper
) throws IOException;
```

Provide an equivalent operation for bounded HTML content with a source/base URI
when required. A table parser must not fetch a webpage or follow hyperlinks
implicitly. Plugins obtain HTML through the existing HTTP service and supply
the content to the parser. Preserve provenance such as resolved URL, source
table identity and source row position.

### 4.2 Selection and normalisation

| Option | Intended behaviour |
|---|---|
| Table selector | Explicit CSS selector or table identifier |
| Table index | Deterministic selection within matching tables; no silent first-table fallback for ambiguous selections |
| Header rows | Explicit header row(s) and first data row, with documented index convention |
| Whitespace | Configurable trim and text normalisation, including non-breaking spaces |
| Blank rows | Explicit skip or retain policy |
| Rowspan / colspan | Configurable expansion to a rectangular grid, with bounded span sizes |
| Nested tables | Explicit inclusion/exclusion policy; avoid counting nested rows twice |
| Hidden cells | Support explicit hidden attributes and agreed inline visibility rules; no claim to evaluate CSS layout |
| Links and footnotes | Extract text by default; optional safe metadata, provider-owned semantic interpretation |
| Column integrity | Explicit duplicate/blank header, missing cell, surplus cell and irregular-row policy |

Support simple static HTML tables first. Define deterministic multi-row header
flattening and collision handling before expanding complex tables. Preserve
original source coordinates where practical. Reject malformed or excessive
spans rather than constructing unbounded arrays. Do not treat a missing table,
unexpected schema or layout change as a successful empty dataset.

### 4.3 Dynamic sites and access policy

Jsoup does not execute JavaScript or reproduce browser-computed styling.
Prefer documented source APIs and downloadable datasets when available.
JavaScript rendering, browser automation and authenticated scraping are
separate proposals requiring a concrete source and approval. Respect access
terms, licences, rate limits and robots policies where applicable; do not
bypass access controls. Keep source discovery, retries and download size
limits in the shared HTTP layer. HTML parsing must not load external scripts,
stylesheets, images or linked content.

Test multiple tables, malformed but recoverable HTML, header selection,
duplicate headers, nested tables, spans, non-breaking spaces, missing tables,
encoding, hidden cells and realistic bounded public-source fixtures. Test
large and adversarial tables for predictable resource use.

## 5. Related format candidates

### 5.1 Compressed dataset delivery

ZIP and GZIP are extraction/container mechanisms, not table parsers. Assess
a Core-owned archive extraction service with API contracts and JDK facilities.
Keep original archive identity and entry lineage; route selected entries
through the appropriate CSV, Excel, JSON, XML or HTML parser.

Reject traversal paths, absolute paths, unsafe symbolic-link entries and
entries escaping the caller-owned staging directory. Enforce archive byte
limits, expanded-byte limits, per-entry limits, entry count, compression
ratio and nesting depth; clean up staging on failure. Do not overwrite
existing files unless explicitly authorised. Test malicious and malformed
archives, duplicate entry names and decompression bombs. Streaming GZIP
input should also have an expanded-byte bound.

### 5.2 Deferred candidates

| Format | Candidate approach | Disposition |
|---|---|---|
| TSV and other delimited text | Existing Commons CSV dialect/options | Prefer reuse; verify gaps |
| Fixed-width text | JDK implementation with explicit field positions and encoding | Assess when a source requires it |
| NDJSON / JSON Lines | Existing Jackson streaming facilities | Assess bounded record streaming |
| YAML | Jackson YAML or equivalent | Separate safe-loading and dependency review |
| GeoJSON | Existing JSON service with provider-specific geometry mapping | Prefer reuse |
| Apache Parquet | Apache Parquet ecosystem | Future analytics-oriented assessment |
| Apache Avro | Apache Avro | Future schema-based interchange assessment |
| PDF tables / scanned documents | PDFBox and separate OCR assessment | Not a commitment; follows P7-C10 findings |

RSS/Atom and XML geographical vocabularies should initially be treated as
specific mappings over the XML service rather than separate generic parsers.
No new format enum, configuration catalogue value, schema migration or
dependency is authorised merely by appearing in this register.

## 6. Alternatives and consequences

Provider-local parsers would deliver individual plugins quickly but duplicate
resource handling, security controls and tests. A universal flat parser would
simplify signatures but lose XML hierarchy, namespaces and HTML table
structure. An external browser engine would support JavaScript-rendered
pages but introduce substantial deployment, security and maintenance costs.

The proposed format-specific services with shared typed mapping preserve
structure and modularity, while requiring additional framework contracts,
fixtures and resource-limit validation. DOM and list-returning methods
consume memory proportional to document/result size; streaming is required
for sources whose volume exceeds agreed bounds. HTML page layouts may change
without warning, so each provider must validate its expected table schema.

## 7. Proposed Phase 8 implementation sequence

| Phase | Scope | Acceptance gate |
|---|---|---|
| 8.0 | Source use cases, format inventory, threat model, dependency/JPMS/licence assessment | Owner approves scope and candidate libraries |
| 8.1 | XML service contracts, options and model | API JDK-only; agreed resource ownership and selection rules |
| 8.2 | Secure XML engine and typed mapping | Namespaces, encoding, mapping and malicious-input tests |
| 8.3 | Streaming XML and optional local XSD validation | Bounded-memory and schema security regression |
| 8.4 | HTML table service contracts and DataRow reuse | Selection/header/row semantics agreed |
| 8.5 | Simple static table implementation | Deterministic table selection and typed mapping |
| 8.6 | Complex headers, spans, nested tables and provenance | Fixture-based correctness and bounds tests |
| 8.7 | Optional ZIP/GZIP extraction assessment and implementation | Separate owner approval; traversal and expansion-limit tests |
| 8.8 | Integration, performance, documentation and acceptance | Full build, existing provider regression and representative new-format fixtures |

The numbering describes proposed work packages, not a release schedule.
HTML tables may be implemented before XML if the owner prefers a smaller
initial increment using the existing Jsoup and DataRow infrastructure.
Each batch is independently reviewable and buildable. No implementation
begins until ADR-0071 is accepted and merged, the owner approves Phase 8,
and a target version is agreed.

## 8. Testing and acceptance

- Preserve all six existing providers and their dry-run, audit, transaction
  and persistence behaviour. Parsing itself performs no database writes.
- API tests verify contracts, immutable options and shared model semantics.
  Core tests exercise actual engines, limits, security and resource closure.
  Provider tests cover source-specific mapping; Launcher tests demonstrate
  service injection and module boundary compliance.
- Run Maven clean verify/install, Checkstyle, SpotBugs, dependency analysis,
  coverage checks and Javadoc validation using the established toolchain.
- Demonstrate deterministic typed records from representative XML and HTML
  fixtures without third-party API types or provider dependencies on Core.
- Demonstrate resource closure on normal completion, invalid input, mapper
  failure and early cancellation. For streaming, measure memory and throughput
  on representative large inputs; agree numerical limits in Phase 8.0.
- Update relevant configuration/format references only for implemented
  capabilities, Javadoc including package descriptors, Developer Guide,
  Technical User Guide, diagrams, usage examples and ADR register.
- Record library licences, dependency versions, security settings and known
  limitations. Obtain owner approval before changing status to Accepted.

## 9. Related decisions

ADR-0071 (module simplification and generic framework services) is the
prerequisite. Also builds on ADR-0023 (format parser adapters), ADR-0065
(generic utilities and shared functionality) and the existing provider
architecture. References to ADR-0071 describe the intended post-merge
architecture, not functionality already released on main.
