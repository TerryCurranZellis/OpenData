# Adding a JSON Plugin

**Document ID:** GUIDE-JSON-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 architecture
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

## Choose the correct JSON path

The API `JsonParserService` supplied by `context.jsonParser()` supports typed
arrays, typed documents and a detached dynamic tree. Core owns Jackson decoding;
provider code must not create an ObjectMapper or import Core.

```java
record Observation(String name, int value) { }
var rows = context.jsonParser().readList(file, Observation.class);
var document = context.jsonParser().readDocument(file, Observation.class);
var tree = context.jsonParser().readTree(responseBody);
```

Use the operation matching the actual source shape. The example document and
array calls are alternatives for different files. OpenMeteo maps a typed
response containing parallel arrays; NESO maps the CKAN envelope via JsonValue.
Nested provider semantics remain in the plugin. Core rejects malformed Unicode
in JSON strings and field names, including escaped isolated surrogates. Preserve
exact decimal fields with `BigDecimal` rather than round-tripping through
a floating-point or formatted string representation. Do not normalise raw
identifiers or payloads merely because comparison keys may use NFC.

## Plugin responsibilities

- enforce the expected root shape and required fields;
- reject unexpected or incomplete responses;
- convert text/numbers into immutable provider records;
- validate date ranges, units and cross-record invariants;
- preserve source identifiers needed for audit; and
- keep database work in `load`.

Do not silently coerce a nested provider response into string maps merely to use
the generic parser.

## Tests

Include representative responses, missing fields, `null`, unexpected types,
empty arrays, unknown fields, malformed JSON, invalid Unicode, provider error payloads, date/unit
boundaries and large responses. Tests should use local fixtures rather than a
mutable live API.
