# ADR-0071 — P7-C01: Consolidate CSV parsing

Target Java documentation version: 4.5.1. Maven reactor version remains unchanged in this batch.

- API `com.towermarsh.opendata.parsing`: DataRow, CsvParserOptions and CsvParserService.
- Core CsvDataParser is the sole Commons CSV engine. The existing DataParser<Map<String,String>> contract is retained for framework callers, with its mutable ordered maps, and delegates to the generic engine.
- Core supplies the service via PluginExecutionContext. Six-argument context construction remains valid for consumers that do not parse CSV; attempting CSV parsing without an injected implementation fails explicitly.
- Both NESO transformations use typed mapping and the existing inclusive date filter. NESO retains the original whitespace dialect, aliases, nullable values, date formats and numeric conversion.
- Delete Common CsvFields and CsvRecordReader and their old package descriptor. Relocate their regression coverage. Remove Commons CSV dependencies from Common and Plugins; the engine library stays in Core.
- DataRow distinguishes missing header, missing cell and empty value. Detached rows are safe after file closure; returned list is unmodifiable. Mapping/filter failures retain the underlying cause as IOException. The framework facade wraps IOException as ImportException; its nested cause chain now includes the service IOException.
- Existing Core DataParser is not relocated until the broader CSV/Excel/JSON contract review. No HTTP, JDBC, SQL schema or unrelated provider changes.
- Unit tests: typed mapping, alias priority, decimal scale, nulls, filter/order, charset/dialect, short rows and exception cause. Launcher integration tests exercise real Core CSV with both NESO transforms.
- Maven clean verify, Checkstyle, SpotBugs and live NESO dry runs remain acceptance gates. Refresh generated Javadoc after validation.
