# Adding an Excel Plugin

**Document ID:** GUIDE-EXCEL-001  
**Version:** 4.5.1  
**Status:** Current 4.5.1 architecture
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
`COLUMN_<n>` and duplicate headings gain a numeric suffix.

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

## Tests

Cover sheet selection, missing sheets, heading/data row indexes, formulas,
dates, percentages, blank rows, duplicate headings, corrupt files, merged cells
when relevant and representative publisher workbooks.

The parser does not archive source files. Retention and archive behaviour belongs
to the plugin lifecycle.
