# Excel Parsing Reference

**Document ID:** REF-EXCEL-001  
**Version:** 4.6.0  
**Status:** Implemented  
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

Core `ExcelDataParser` owns Apache POI and supports XLS and XLSX. Plugins use
API `ExcelParserService` via `context.excelParser()`.

## `ExcelParserOptions`

| Setting | Default |
|---|---|
| Sheet name | blank |
| Sheet index | `0` |
| Header row | `0` |
| First data row | `1` |
| Evaluate formulas | `true` |
| Skip completely blank rows | `true` |

A non-blank sheet name takes precedence. Row and sheet indexes are zero-based,
and the first data row must be after the header row.

Cells are returned as UK-locale display text. Blank headings become
`COLUMN_<n>`. Repeated heading text receives `_2`, `_3` and later suffixes.
Typed rows use `DataRow` with one-based worksheet row provenance. A caller
maps each row into its chosen type; results are unmodifiable and in sheet order.
Formula evaluation disabled uses cached formula results when available.

The generic parser does not interpret provider units, dates or identifiers,
filter hidden rows, join sheets, preserve formula expressions, archive files or
perform database work. Complex publisher workbooks require a provider-specific
extractor using `readSheet` and its callback-scoped `ExcelSheet` view.
`ExcelSheet.numericValue(row, column)` returns an optional unformatted decimal
representation of a numeric cell or numeric formula result. Excel numbers may
already be binary floating point; it does not promise original source precision.
Ofgem retains the published displayed amount and reports differences from the
numeric representation. Do not use display strings as an indiscriminate numeric
source. The callback returns detached data before the workbook closes. It must not
retain the view. All worksheet and cell indexes are zero-based. Failures use
`ImportException`; provider-specific layout interpretation remains local.
