# Supported Data Formats

**Document ID:** REF-FORMAT-001  
**Version:** 4.5.1  
**Status:** Current 4.5.1 architecture
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

| Format/capability | Model value | Executable support |
|---|---|---|
| CSV | `CSV` | Generic Apache Commons CSV parser |
| JSON | `JSON` | Shared typed lists, documents and dynamic tree; provider mapping remains local |
| XLS/XLSX | `XLS`, `XLSX` | Shared typed rows and scoped sheet extraction using Core Apache POI |
| PDF | not in `DatasetFormat` | Core PDFBox text extraction via API; Octopus-specific interpretation |
| Static HTML link discovery | `HTML` + `HTML_LINK_DISCOVERY` | Implemented with Jsoup and Java HTTP client |
| Direct file download | `DIRECT_HTTP` | Implemented |
| HTML table extraction | `HTML_TABLE` | Modelled, proposed in ADR-0072; not implemented |
| Authenticated API | `AUTHENTICATED_API` | Modelled, secret-provider/application boundary absent |
| Browser automation | `BROWSER_AUTOMATION` | Modelled, not implemented |
| XML | `XML` | Modelled, XML parser proposed in ADR-0072 |
| ZIP | `ZIP` | Modelled, bounded archive extraction proposed for assessment in ADR-0072 |
| Text/binary | `TEXT`, `BINARY` | Modelled; provider-specific handling required |

`DataParserFactory` detects only `.csv`, `.json`, `.xls` and `.xlsx`. It maps
both Excel extensions to `ExcelDataParser`. PDF uses a distinct text extraction service rather than the tabular factory.
XML and HTML table parsing are future proposals, not released functionality.

An enum value indicates that configuration can represent a format or strategy;
it does not prove that the runtime can execute it.
