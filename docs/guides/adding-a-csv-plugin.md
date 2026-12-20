# Adding a CSV Plugin

**Document ID:** GUIDE-CSV-001  
**Version:** 4.5.1  
**Status:** Current 4.5.1 architecture
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

## Shared parser

Providers use the API `CsvParserService` supplied by `context.csvParser()`.
Core `CsvDataParser` owns Commons CSV and file resources. Typed reads return
an unmodifiable `List<T>` in source order; the old Core map facade is not the
provider integration contract. Defaults are:

- UTF-8;
- comma delimiter;
- first record as headings;
- trimming enabled; and
- empty physical lines ignored.

Use `CsvParserOptions` for a different character set, delimiter, trimming or
empty-line behaviour.

```java
var options = new CsvParserOptions(
        StandardCharsets.UTF_8,
        ';',
        true,
        true);
record Observation(String name, java.math.BigDecimal value) { }
var rows = context.csvParser().read(file, options, row ->
        new Observation(row.field("name"), new java.math.BigDecimal(row.field("value"))));
```

## Plugin responsibilities

The shared parser does not infer types, validate required headings, normalise
publisher values, archive files or write SQL. Those are provider responsibilities
in `transform`, root finalisation and `load`.

Validate required headings and distinguish missing headers/cells from optional
values in the mapper. Use the filter overload for typed record filtering.
A header-only input may have no data rows; apply source-specific empty-dataset policy. Preserve source row
numbers in provider records when they are needed for audit or error reporting.

## Tests

Cover quoted delimiters, embedded line breaks, escaped quotes, duplicate or
blank headings, missing required headings, empty datasets, malformed records,
the configured character set and large-file behaviour.

Do not use `String.split` as a substitute for a CSV parser.
