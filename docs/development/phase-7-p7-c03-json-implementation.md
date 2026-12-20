# ADR-0071 — P7-C03: Consolidate JSON parsing

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0.

API JsonParserService supports typed JSON documents and arrays from files or in-memory responses, plus library-independent dynamic JSON navigation via JsonValue. Core JsonDataParser owns dataset decoding with one configured Jackson mapper, retaining the existing map-based DataParser contract for legacy framework callers. Typed arrays are unmodifiable and retain order and null elements; null roots are rejected for array reads. The generic service does not replace Core's configuration-specific JSON serialization or policies.

OpenMeteo retains its annotated response model, parallel-array validation and daily transformation. The redundant provider response extractor is retired; decoding failures retain the existing IllegalArgumentException translation. The explicit date-range execute overload now requires a supplied JsonParserService, as do direct provider transform/extract calls. The normal OpenDataPlugin execution contract is unchanged.

NESO uses JsonValue for CKAN success/error, resource filters and URL metadata. The existing HTTP transport, HTTPS rules and DataStore fallback remain intact. Direct JSON parsing libraries are removed from Plugins except jackson-annotations, which is retained for OpenMeteo field names and unknown-property handling. API remains JDK-only. Core supplies JSON via PluginExecutionContext, preserving previous constructor overloads for contexts that do not require JSON. A unified service bundle can be considered separately when HTTP is consolidated.

Core tests cover typed list/document reads, dynamic tree access, missing/null fields and invalid input. Launcher tests exercise actual Core JSON with OpenMeteo and CKAN fixtures without network access. Module boundaries prohibit provider imports of Jackson core/databind but allow model annotations.

P7-C01 and P7-C02 reported working by owner (latest message interpreted as Excel acceptance and instruction to proceed with JSON). P7-C03 requires local Maven verification and live dry runs. No HTTP download, SQL or schema changes. Generated Javadoc remains the inventory baseline until regenerated.
