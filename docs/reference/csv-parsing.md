# CSV Parsing Reference

**Document ID:** REF-CSV-001  
**Version:** 4.6.0  
**Status:** Implemented  
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

`CsvDataParser` owns Apache Commons CSV in Core and implements API
`CsvParserService` alongside the legacy Core `DataParser` facade. Providers use
`context.csvParser().read(file, options, mapper[, filter])`.

## Defaults

| Option | Default |
|---|---|
| Character set | UTF-8 |
| Delimiter | comma |
| Header | first record |
| Trim | enabled |
| Ignore empty lines | enabled |
| Ignore surrounding spaces | disabled |

The typed result is an unmodifiable `List<T>` in source order. `DataRow`
provides a one-based logical record number, ordered headers and available values.
`contains` checks header presence; `getString` rejects absent values; `field`
selects the first mapped alias and trims it. Provider mapping defines null and
blank semantics. The optional filter is applied after mapping.

Quoted delimiters, escaped quotes and multiline fields are handled by Commons
CSV. The parser does not infer types, validate a provider schema, archive the file or write to a database.

`CsvParserOptions` rejects newline, carriage-return and NUL delimiters.
The source charset is explicit; compatible BOMs are consumed and conflicts or
malformed byte sequences fail. Keep exact source decimal values as `BigDecimal`
when required and apply provider-specific whitespace and missing-value rules.
Typed reads report checked `IOException` with source/record context; the
legacy Core map facade translates failures to `ImportException`.
