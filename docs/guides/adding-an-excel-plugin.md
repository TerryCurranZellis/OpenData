# Adding an Excel Plugin

**Document ID:** GUIDE-EXCEL-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 architecture
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

## Shared parser

API `ExcelParserService` is injected via `context.excelParser()`; Core owns
Apache POI through `ExcelDataParser`. Default
`ExcelParserOptions` select sheet index `0`, header row `0`, first data row `1`,
formula evaluation enabled and completely blank rows omitted.

```java
var options = new ExcelParserOptions(
        "Data",
        0,
        4,
        5,
        true,
        true);
record Observation(String name, java.math.BigDecimal value) { }
var rows = context.excelParser().read(file, options, row ->
        new Observation(row.field("name"), new java.math.BigDecimal(row.field("value"))));
```

A non-blank sheet name takes precedence over sheet index. With formula evaluation
disabled, cached values are used when available. Cell values are
formatted as display text using the UK locale. Blank headings become
`COLUMN_<n>` and duplicate headings gain a numeric suffix. Formatted text is
not universally an exact numeric source; decide and document the provider's
authoritative representation. The existing Ofgem contract retains published
displayed amounts and diagnoses differences from the numeric cell value.

## When to write a provider extractor

Use a provider-specific extractor for multi-row headings, merged cells, multiple
related sheets, repeated sections, hidden semantic columns, complex formulas or
workbooks whose layout changes by reporting period. The Ofgem workbook is an
example of source-specific extraction rather than a simple generic table.
Use the same API service's scoped worksheet operation instead of opening POI
workbooks in a provider:

```java
var heading = context.excelParser().readSheet(file, "Data", 0, true,
        sheet -> sheet.text(0, 0));
```

The callback must return detached data; the sheet view is invalid after return.
`ExcelSheet.numericValue(row, column)` exposes an optional unformatted decimal
representation for diagnostics. It does not coerce text or guarantee precision
beyond Excel's numeric storage. Native Excel files are not decoded as text.

## Tests

Cover sheet selection, missing sheets, heading/data row indexes, formulas,
dates, percentages, blank rows, duplicate headings, corrupt files, merged cells
when relevant and representative publisher workbooks.

The parser does not archive source files. Retention and archive behaviour belongs
to the plugin lifecycle.
