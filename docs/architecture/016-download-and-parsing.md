# Download and Parsing Architecture

**Document ID:** ARCH-016  
**Version:** 4.6.0  
**Status:** Current  
**Baseline date:** 15 August 2026  
**Compiler release:** 24; build JDK 27; provisional runtime minimum 25

---


`PluginEndpointDefinition` describes method, URI, source format, strategy,
headers, query parameters, credential reference and optional discovery rules.

Direct HTTP uses the JDK client, validates 2xx, streams to `.part` and moves the
completed file. HTML discovery uses JSoup selectors and href/text regular
expressions, resolves relative URLs and delegates the file download.

CSV uses Commons CSV, JSON uses Jackson and XLS/XLSX uses Apache POI. HTML-table
and ZIP stages are planned.

Core owns the library-backed parsing engines and HTTP/HTML implementations.
Providers use typed API service contracts through PluginExecutionContext;
provider field mappings and validation remain local. Core retains DataParser<T>
and DataParserFactory as compatibility adapters for generic map-based ingestion.
The JDK-only foundation owns strict charset decoding and Unicode validation;
Core owns format-specific decoding policy and Jackson token validation.

`String.split` is prohibited for general CSV. Excel formatting uses
`DataFormatter` and optional formula evaluation. Source retention is
plugin-specific: Ofgem optionally archives after successful extraction in write
mode; the generic parsers and OpenMeteo path do not archive automatically.

::: {.landscape}
![Download strategy classes](../diagrams/generated/download-strategy-classes.svg){width=22.5cm}
:::
