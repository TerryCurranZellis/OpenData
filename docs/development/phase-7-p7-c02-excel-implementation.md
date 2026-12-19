# ADR-0071 — P7-C02: Consolidate Excel parsing

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0.

API owns ExcelParserOptions, ExcelParserService and ExcelSheet. Core ExcelDataParser is the sole production POI workbook engine. Tabular reads use DataRow, typed mapping and optional post-mapping filters, retaining the existing map facade, header handling, sheet selection, blank-row handling and formula policy. Excel DataRow row numbers are one-based worksheet coordinates.

Structured extraction uses a scoped read-only ExcelSheet callback; it must return detached results, not retain a worksheet. Core owns workbook opening, formula evaluator, Locale.UK formatting and closure. No POI objects cross API boundaries. Ofgem retains label scanning, section ordering, C:J dimensions, monetary conversion and source A1 coordinates. Both parsing services are supplied through PluginExecutionContext. Existing six- and seven-argument construction remains supported for consumers that do not use the omitted service.

Ofgem's existing workbook integration fixture is relocated to Launcher and uses the real Core service. Formula cells are included. Core tests cover XLS/XLSX, formula policies, typed mapping, filtering, coordinates, missing sheets and error causes. Plugins no longer declare POI; Core retains POI and OOXML.

P7-C01 owner confirmed working. P7-C02 requires Maven clean verify, IDE verification and Ofgem dry-run acceptance. Generated Javadoc remains a historical inventory until regenerated. No database, HTTP or JSON changes.
