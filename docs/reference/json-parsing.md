# JSON Parsing Reference

**Document ID:** REF-JSON-001  
**Version:** 4.6.0  
**Status:** Typed and dynamic JSON parsing implemented  
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

Core `JsonDataParser` owns Jackson decoding. Plugins obtain `JsonParserService`
from the execution context and select the operation matching the source:

| Operation | Result |
|---|---|
| `readDocument(Path/String, Class<T>)` | typed document |
| `readList(Path/String, Class<T>)` | unmodifiable typed array in source order |
| `readTree(String)` | detached `JsonValue` view |

Nested objects, parallel arrays, metadata, units and response-error semantics
remain the provider's responsibility. OpenMeteo uses typed response records;
NESO navigates CKAN manifests through `JsonValue`. The Core legacy map facade
remains available for compatible flat arrays but is not the provider contract.

Core `UnicodeJsonParser` validates decoded names and string values, including
escaped isolated surrogates, without normalising payloads. Network JSON paths
use strict UTF-8 decoding; retain explicit encoding policy for file inputs.
Use `BigDecimal` for exact decimal fields. The API service reports checked `IOException`. No library type is exported.
Streaming and schema validation are separate future requirements; parsing has no
archive or database side effect.
