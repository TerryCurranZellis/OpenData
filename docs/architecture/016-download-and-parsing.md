# Download and Parsing Architecture

**Document ID:** ARCH-016  
**Version:** 4.6.0  
**Status:** Current  
**Baseline date:** 15 August 2026  
**Compiler release:** 24; build JDK 27; provisional runtime minimum 25

---


`PluginEndpointDefinition` describes method, URI, source format, strategy,
headers, query parameters, credential reference and optional discovery rules.

Core `JdkHttpTransport` uses the JDK client and shared API `HttpRequests` /
`HttpRetryPolicy`; bounded GET retries apply before the body-transfer boundary.
The download validates the configured response policy, streams to `.part` and
publishes only the completed file. HTML discovery uses JSoup selectors and href/text regular
expressions, resolves relative URLs and delegates the file download.

CSV uses Commons CSV, JSON uses Jackson, XLS/XLSX uses Apache POI and PDF text
extraction uses PDFBox. Additional structured formats and archive acquisition
are separate ADR-0072 work, not part of the 4.6.0 implementation.

Core owns the library-backed parsing engines and HTTP/HTML implementations.
Providers use typed API service contracts through PluginExecutionContext;
provider field mappings and validation remain local. Core retains DataParser<T>
and DataParserFactory as compatibility adapters for generic map-based ingestion.
The JDK-only foundation owns strict charset decoding and Unicode validation;
Core owns format-specific decoding policy and Jackson token validation via
`UnicodeJsonParser`. CSV and configuration text use explicit charset readers;
JSON, HTML and BOM/transport declarations follow their format-specific rules.
Malformed text is rejected rather than silently replaced. Excel and PDF remain
native binary/document formats; they are not transcoded as text files.

`String.split` is prohibited for general CSV. Excel formatting uses
`DataFormatter` and optional formula evaluation. Source retention is
plugin-specific: Ofgem optionally archives after successful extraction in write
mode; the generic parsers and OpenMeteo path do not archive automatically.

::: {.landscape}
![Download strategy classes](../diagrams/generated/download-strategy-classes.svg){width=22.5cm}
:::
