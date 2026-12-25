# ADR-0075 section 2.6 — P10-U01 Unicode and character encoding inventory

Reviewed baseline: `c730e25bf359c98b201ee450da58db486f7c3584` on `feature/4.6.0-adr-0075-foundation`. Target 4.6.0.
Status: inventory and proposed implementation plan for owner review. Owner accepted section 2.5 for progression. Final documentation/release pass remains deferred until section 2.6 is complete.

## Scope and evidence

Enumerated the feature-branch tree (370 main Java source files across the four application modules: API 94, Core 158, plugins 116, launcher 2; documentation examples/templates excluded). This is a targeted inspection of the identified high-risk byte/text boundaries, key JDBC writers and ten packaged production schema scripts, not a line-by-line review of all 370 files. Reviewed five selected PowerShell scripts as well. The detailed inventory below is the baseline for subsequent code changes; search for additional boundaries as each batch proceeds. No live SQL Server connection, historical source corpus, full Maven run, or platform encoding test was performed in P10-U01.

Preserve Unicode text and distinguish Java UTF-16 code units, character encodings, comparison/normalisation, SQL collation and rendering. UTF-8 is the default for OpenData-owned text; external data must follow its format/provider contract. No global Unicode normalisation, guessed charset fallback, binary payload transcoding, or database migration is authorised by this inventory.

## 1. Byte/text boundary review

| Boundary | Observed current implementation | Gap or decision | Batch |
|---|---|---|---|
| Maven source/report/resources | Parent pom.xml declares UTF-8 source/report, resources including properties, and relevant compiler/documentation settings | Retain; check generated artifacts and cross-platform scripts | U03/U07 |
| HTTP raw acquisition | JdkHttpTransport.getBytes uses byte array; download uses input stream and preserves Content-Type in ResolvedDownload | Preserve bytes, digest and provenance; ensure downstream receives charset evidence where useful | U03 |
| OpenMeteo JSON | OpenMeteoDownloader explicitly uses BodyHandlers.ofString(UTF_8); URI query values UTF-8 | Explicit encoding is good, but String body decoding may replace invalid bytes. Prefer strict UTF-8 byte decoding under JSON network contract; diagnose conflicting declarations | U03/U04 |
| NESO CKAN JSON | NesoCkanClient BodyHandlers.ofString() uses HTTP charset selection/fallback; URI encoding explicit UTF-8 | Align network JSON policy with OpenMeteo; do not silently trust arbitrary contradictory charset | U03/U04 |
| NESO CSV | NesoResourceReader uses CsvParserOptions(UTF_8, comma, false, true, true); API default UTF-8 | Document provider encoding; test BOM and legacy source evidence; do not reinterpret unknown bytes | U04 |
| Shared CSV | CsvDataParser Files.newBufferedReader(file, dialect.charset()) and Commons CSV header extraction | Reader uses explicit charset with decoding errors reported; no identified initial BOM removal. Leading BOM may contaminate first header. Preserve embedded U+FEFF, test both malformed and legacy inputs, retain streaming reader (current output list buffering is separate) | U04 |
| HTML discovery | JsoupHtmlLinkDiscoverer fetches bytes, checks content type, uses recognised HTTP charset or null for Jsoup detection | Unsupported or invalid declaration currently falls through without diagnostic; define precedence for BOM/header/document declarations, use format-specific policy, avoid generic guessing | U04 |
| JSON file and String parsing | JsonDataParser delegates to Jackson File or String overloads | Native parser handles byte encoding; String input already decoded, cannot recover lost bytes. Test malformed UTF-8, escaped unpaired surrogates, format BOM behavior and conflicting source declarations. Do not round-trip String to UTF-8 | U04 |
| Excel | ExcelDataParser uses native POI workbook parser and UK DataFormatter | Binary format; no text transcoding; verify multilingual names, cells, formulas, and currency symbols. Display numeric authority remains separate outstanding Ofgem decision | U04 |
| PDF | PdfBoxTextExtractor uses Loader.loadPDF and PDFTextStripper | Binary format; glyph maps/fonts and extracted text fidelity matter, not external plain-text charset. Test £, accents, supplementary chars and historical statements. Do not globally rewrite extracted text | U04 |
| SQL resource scripts | SqlScriptExecutor new String(source.readAllBytes(), UTF_8) | Explicit charset but permissive replacement on malformed bytes. Strict UTF-8 before execution; BOM policy and batch diagnostics | U03 |
| Bootstrap/classpath properties | ApplicationBootstrapPropertiesLoader and ClasspathConfigurationPropertiesSource InputStreamReader(input, UTF_8); Properties Reader-based load | Decoder replacement risk. Preserve Reader-based UTF-8 contract, not Properties.load(InputStream) ISO-8859-1 semantics; strict reader, leading BOM and escaped Unicode tests | U03 |
| Properties file source | PropertiesFileConfigurationPropertiesSource Files.newBufferedReader(UTF_8) | Explicit and strict read; test BOM, escaped values and malformed input | U03 |
| Configuration export/backup | ConfigurationDefaultsExporter and ConfigurationBackupFile buffered UTF-8 writer; backup Properties StringWriter/StringReader inner payload | Retain UTF-8 and encrypted backup format, verify original text and malformed surrogate rejection. No encoding migration or secret logging | U03 |
| AES config cipher | AesConfigurationPasswordCipher getBytes(UTF_8), new String(..., UTF_8); key file readString(US_ASCII); properties InputStreamReader UTF-8 | Strict UTF-8 encoder/decoder for encrypted plaintext, preserve encryption format and valid existing values; ASCII Base64 key contract retained. Reject invalid text without exposing plaintext/key | U03 |
| JUL log output | LoggingManager creates ConsoleHandler and FileHandler without setEncoding | Explicit UTF-8 file output required. Console encoding is a separate terminal contract; test Windows cmd/PowerShell and NetBeans rather than blindly change console | U03 |
| GUI log reading | LogViewerService Files.readString(file, UTF_8) | Potential writer/reader mismatch if handler encoding differs; legacy non-UTF-8 logs need diagnostic, not silent fallback. Review large-file handling separately | U03 |
| Documentation scripts | Invoke-Documentation.ps1 many explicit UTF8 reads/writes and BOM-free .NET writers; CHM project explicitly ASCII; some Get-Content calls implicit | Audit consumer-specific HTML Help encoding; no indiscriminate conversion. PowerShell 5.1 and 7 differ in default encodings/BOM behavior | U03/U07 |
| Version script | Update-Version.ps1 line 14 Get-Content -Raw without -Encoding; line 17 writes UTF-8 without BOM | High-risk mismatch: Windows PowerShell may misread UTF-8 without BOM and rewrite corrupted source. Explicit strict read/write and non-ASCII fixture | U03 |
| Other selected scripts | Convert-PlantUml reads UTF8 config; Export-DependencyAudit metadata writes UTF8; New-ConfigurationEncryptionKey uses BOM-free UTF8 for Base64 | Preserve contracts; assess version-dependent BOM and remaining 10 scripts during implementation | U03/U07 |

No new XML/HTML/archive parser implementation is included here; future ADR-0072 must adopt the resolved encoding contract.

## 2. SQL text inventory

Extracted 94 unique persistent text-column declarations from the ten packaged setup/plugin scripts (41 VARCHAR, 50 NVARCHAR, 3 CHAR). Electric Demand/Supply have no matching persistent text declarations in these scripts. The four duplicate core setup scripts in root sql/ were compared: sql/002-create-core-schema.sql identical; sql/003-create-configuration-store.sql identical; sql/003a-create-plugin-registry.sql identical; sql/006-create-plugin-run-audit.sql identical. This is a DDL baseline, not deployed metadata. Temporary tables and dynamic/generated SQL must be checked separately in U05.

| Schema | Text columns |
|---|---:|
| core | 35 |
| octopus | 28 |
| ofgem | 27 |
| openmeteo | 4 |

| Schema.table | Column | SQL datatype | Nullable | DDL source line |
|---|---|---|---|---:|
| core.schema_version | version | VARCHAR(20) | No | 002-create-core-schema.sql:18 |
| core.schema_version | description | NVARCHAR(200) | No | 002-create-core-schema.sql:19 |
| core.dataset | plugin_code | VARCHAR(50) | No | 002-create-core-schema.sql:34 |
| core.dataset | dataset_code | VARCHAR(100) | No | 002-create-core-schema.sql:35 |
| core.dataset | dataset_name | NVARCHAR(200) | No | 002-create-core-schema.sql:36 |
| core.dataset | publisher_name | NVARCHAR(200) | No | 002-create-core-schema.sql:37 |
| core.dataset | description | NVARCHAR(1000) | Yes | 002-create-core-schema.sql:38 |
| core.dataset | source_page_url | NVARCHAR(2048) | Yes | 002-create-core-schema.sql:39 |
| core.ingestion_run | status | VARCHAR(32) | No | 002-create-core-schema.sql:60 |
| core.ingestion_run | source_page_url | NVARCHAR(2048) | Yes | 002-create-core-schema.sql:65 |
| core.ingestion_run | host_name | NVARCHAR(255) | Yes | 002-create-core-schema.sql:66 |
| core.ingestion_run | application_version | VARCHAR(50) | Yes | 002-create-core-schema.sql:67 |
| core.ingestion_run | status_message | NVARCHAR(2000) | Yes | 002-create-core-schema.sql:74 |
| core.source_file | source_uri | NVARCHAR(2048) | No | 002-create-core-schema.sql:110 |
| core.source_file | original_file_name | NVARCHAR(512) | No | 002-create-core-schema.sql:111 |
| core.source_file | content_type | NVARCHAR(255) | Yes | 002-create-core-schema.sql:112 |
| core.source_file | sha256 | CHAR(64) | No | 002-create-core-schema.sql:114 |
| core.ingestion_error | processing_stage | VARCHAR(50) | No | 002-create-core-schema.sql:144 |
| core.ingestion_error | error_code | VARCHAR(100) | Yes | 002-create-core-schema.sql:145 |
| core.ingestion_error | error_message | NVARCHAR(4000) | No | 002-create-core-schema.sql:146 |
| core.ingestion_error | raw_payload | NVARCHAR(max) | Yes | 002-create-core-schema.sql:147 |
| core.application_property | property_key | VARCHAR(200) | No | 003-create-configuration-store.sql:12 |
| core.application_property | property_value | NVARCHAR(max) | No | 003-create-configuration-store.sql:13 |
| core.plugin_property | plugin_id | VARCHAR(100) | No | 003-create-configuration-store.sql:28 |
| core.plugin_property | property_key | VARCHAR(200) | No | 003-create-configuration-store.sql:29 |
| core.plugin_property | property_value | NVARCHAR(max) | No | 003-create-configuration-store.sql:30 |
| core.plugin_registry | plugin_id | VARCHAR(100) | No | 003a-create-plugin-registry.sql:12 |
| core.plugin_registry | display_name | NVARCHAR(200) | No | 003a-create-plugin-registry.sql:13 |
| core.plugin_registry | description | NVARCHAR(1000) | No | 003a-create-plugin-registry.sql:14 |
| core.plugin_registry | implementation_class | VARCHAR(500) | No | 003a-create-plugin-registry.sql:16 |
| core.PluginRun | PluginId | NVARCHAR(100) | No | 006-create-plugin-run-audit.sql:21 |
| core.PluginRun | Status | VARCHAR(20) | No | 006-create-plugin-run-audit.sql:22 |
| core.PluginRun | ThreadName | NVARCHAR(128) | No | 006-create-plugin-run-audit.sql:25 |
| core.PluginRun | HostName | NVARCHAR(128) | No | 006-create-plugin-run-audit.sql:26 |
| core.PluginRun | ErrorMessage | NVARCHAR(4000) | Yes | 006-create-plugin-run-audit.sql:31 |
| octopus.adjustment_file | file_name | NVARCHAR(260) | No | octopus-adjustment.sql:23 |
| octopus.adjustment_file | sha256 | CHAR(64) | No | octopus-adjustment.sql:24 |
| octopus.adjustment_file | status | VARCHAR(20) | No | octopus-adjustment.sql:26 |
| octopus.adjustment_file | failure_message | NVARCHAR(2000) | Yes | octopus-adjustment.sql:29 |
| octopus.adjustment_electric_data | tariff_name | NVARCHAR(200) | No | octopus-adjustment.sql:56 |
| octopus.adjustment_electric_data | mpan | VARCHAR(13) | No | octopus-adjustment.sql:59 |
| octopus.adjustment_electric_data | meter_id | VARCHAR(100) | No | octopus-adjustment.sql:60 |
| octopus.adjustment_electric_data | start_reading_type | NVARCHAR(100) | No | octopus-adjustment.sql:63 |
| octopus.adjustment_electric_data | end_reading_type | NVARCHAR(100) | No | octopus-adjustment.sql:66 |
| octopus.adjustment_gas_data | tariff_name | NVARCHAR(200) | No | octopus-adjustment.sql:133 |
| octopus.adjustment_gas_data | mprn | VARCHAR(20) | No | octopus-adjustment.sql:136 |
| octopus.adjustment_gas_data | meter_id | VARCHAR(100) | No | octopus-adjustment.sql:137 |
| octopus.adjustment_gas_data | start_reading_type | NVARCHAR(100) | No | octopus-adjustment.sql:140 |
| octopus.adjustment_gas_data | end_reading_type | NVARCHAR(100) | No | octopus-adjustment.sql:143 |
| octopus.statement_file | file_name | NVARCHAR(260) | No | octopus.sql:19 |
| octopus.statement_file | sha256 | CHAR(64) | No | octopus.sql:21 |
| octopus.statement_file | status | VARCHAR(20) | No | octopus.sql:23 |
| octopus.statement_file | failure_message | NVARCHAR(2000) | Yes | octopus.sql:26 |
| octopus.electric_data | tariff_name | NVARCHAR(200) | No | octopus.sql:46 |
| octopus.electric_data | mpan | VARCHAR(13) | No | octopus.sql:49 |
| octopus.electric_data | meter_id | VARCHAR(100) | No | octopus.sql:50 |
| octopus.electric_data | start_reading_type | NVARCHAR(100) | No | octopus.sql:53 |
| octopus.electric_data | end_reading_type | NVARCHAR(100) | No | octopus.sql:56 |
| octopus.gas_data | tariff_name | NVARCHAR(200) | No | octopus.sql:121 |
| octopus.gas_data | mprn | VARCHAR(20) | No | octopus.sql:124 |
| octopus.gas_data | meter_id | VARCHAR(100) | No | octopus.sql:125 |
| octopus.gas_data | start_reading_type | NVARCHAR(100) | No | octopus.sql:128 |
| octopus.gas_data | end_reading_type | NVARCHAR(100) | No | octopus.sql:131 |
| ofgem.charge_restriction_region | region_code | VARCHAR(40) | No | ofgem.sql:17 |
| ofgem.charge_restriction_region | region_name | NVARCHAR(100) | No | ofgem.sql:18 |
| ofgem.payment_method | payment_method_code | VARCHAR(30) | No | ofgem.sql:34 |
| ofgem.payment_method | payment_method_name | NVARCHAR(100) | No | ofgem.sql:35 |
| ofgem.tariff_type | tariff_type_code | VARCHAR(40) | No | ofgem.sql:49 |
| ofgem.tariff_type | tariff_type_name | NVARCHAR(150) | No | ofgem.sql:50 |
| ofgem.tariff_type | fuel_code | VARCHAR(20) | No | ofgem.sql:51 |
| ofgem.tariff_type | metering_arrangement | VARCHAR(30) | Yes | ofgem.sql:52 |
| ofgem.consumption_basis | consumption_basis_code | VARCHAR(20) | No | ofgem.sql:68 |
| ofgem.consumption_basis | consumption_basis_name | NVARCHAR(100) | No | ofgem.sql:69 |
| ofgem.price_cap_period | period_name | NVARCHAR(100) | No | ofgem.sql:82 |
| ofgem.price_cap_level | region_code | VARCHAR(40) | No | ofgem.sql:120 |
| ofgem.price_cap_level | payment_method_code | VARCHAR(30) | No | ofgem.sql:121 |
| ofgem.price_cap_level | tariff_type_code | VARCHAR(40) | No | ofgem.sql:122 |
| ofgem.price_cap_level | consumption_basis_code | VARCHAR(20) | No | ofgem.sql:123 |
| ofgem.price_cap_level | source_sheet | NVARCHAR(128) | No | ofgem.sql:126 |
| ofgem.price_cap_level | source_cell | VARCHAR(20) | No | ofgem.sql:127 |
| ofgem.price_cap_component | component_code | VARCHAR(20) | No | ofgem.sql:177 |
| ofgem.price_cap_component | component_name | NVARCHAR(150) | No | ofgem.sql:178 |
| ofgem.price_cap_component | description | NVARCHAR(1000) | Yes | ofgem.sql:179 |
| ofgem.price_cap_component_value | region_code | VARCHAR(40) | No | ofgem.sql:192 |
| ofgem.price_cap_component_value | payment_method_code | VARCHAR(30) | No | ofgem.sql:193 |
| ofgem.price_cap_component_value | tariff_type_code | VARCHAR(40) | No | ofgem.sql:194 |
| ofgem.price_cap_component_value | consumption_basis_code | VARCHAR(20) | No | ofgem.sql:195 |
| ofgem.price_cap_component_value | component_code | VARCHAR(20) | No | ofgem.sql:196 |
| ofgem.price_cap_component_value | source_sheet | NVARCHAR(128) | No | ofgem.sql:200 |
| ofgem.price_cap_component_value | source_cell | VARCHAR(20) | No | ofgem.sql:201 |
| openmeteo.Location | LocationKey | NVARCHAR(100) | No | openmeteo.sql:18 |
| openmeteo.Location | LocationName | NVARCHAR(200) | No | openmeteo.sql:19 |
| openmeteo.Location | TimeZone | NVARCHAR(100) | No | openmeteo.sql:22 |
| openmeteo.DailyWeather | WeatherDescription | NVARCHAR(200) | No | openmeteo.sql:46 |

### Storage and binding findings

- Owner's existing decision: retain Latin1_General_CI_AS database default. Previous numeric audit reported this collation; live deployed column collations and SQL Server version need current metadata.
- Fresh installation discrepancy: root sql/001-create-database-and-login.sql executes CREATE DATABASE [OpenData] without COLLATE; SqlServerInitialiser line 167 also creates a quoted database without COLLATE. Both can inherit the instance default. Plan to make the already agreed fresh-install default explicit in U05 after review; do not ALTER DATABASE or change an existing collation. Report a mismatched existing database rather than silently alter it.
- NVARCHAR fields already include names/descriptions, tariff names, reading types, messages, URLs, file names, configuration values, weather descriptions. National string binding is not consistently explicit. JdbcConfigurationPropertiesSource, JdbcConfigurationSnapshotStore, SqlServerIngestionAuditRepository, OfgemPersistenceRepository, OpenMeteoRepository and shared Octopus upsert adapters use setString/getString for reviewed mixed text mappings. This is not proof of current corruption: JDBC driver configuration and SQL parameter types matter. Verify effective sendStringParametersAsUnicode policy; align setNString/getNString to national columns and retain suitable ASCII binding for code fields; test actual driver and null handling. Review generic SqlServerRepository's setString mapping and remaining repositories, staging/temp columns, seed literals and indexes.
- VARCHAR/CHAR candidates: schema/version, status, SHA-256, plugin/dataset/property keys, class name, region/payment/tariff/component codes, MPAN/MPRN, meter_id, spreadsheet cell reference. Retain where contract explicitly limits ASCII. Meter identifiers and externally supplied keys must be checked rather than assumed ASCII. No automatic conversion of all VARCHAR columns. Use field-specific validation only with evidence; never transliterate identifiers.
- NVARCHAR(n) capacity is UTF-16 byte-pairs, not guaranteed user-perceived characters; VARCHAR(n) capacity is bytes under its collation. Supplementary character storage and SQL string functions/comparison under the legacy non-SC collation require actual round-trip and query tests. No global _SC/_UTF8 migration; exceptional column changes require explicit approval.
- The read-only diagnostic sql/diagnostics/adr-0075-text-schema-audit.sql compares expected types, byte lengths and nullability, lists current database/server collations and SQL version, and identifies indexed text columns. It reports unmatched/extra fields separately from collation differences; it does not read application data or change schema. Run it against OpenData and export all three result sets for U05. Metadata permissions may limit visibility.

## 3. Normalisation and identifier rules

DiscoveryTextNormalizer intentionally lowercases and restricts its discovery matching representation to ASCII a-z0-9. This is a search/matching helper, not a lossless normalisation function; retain original text and review international matching separately. ConfigurationPropertyReader normalises keys via trim/lowercase(Locale.ROOT); do not apply that to values, passwords or arbitrary source identifiers. DataValues length validation and existing model field rules require field-specific audit of UTF-16 units versus code points; never truncate mid-surrogate or arbitrarily remove diacritics. NFC should only be applied to approved comparison/normalised fields. Preserve raw source text, keys and provenance; no global NFC/NFKC, accent removal, whitespace collapsing or case conversion. Distinguish a leading BOM byte signature from embedded U+FEFF.

## 4. Proposed shared API and delivery plan

JDK-only foundation utility (candidate TextEncoding): strict CharsetDecoder/CharsetEncoder factories using REPORT for malformed/unmappable data, explicit UTF-8 convenience, byte-to-text and text-to-byte operations, streaming reader/writer construction, carefully bounded BOM inspection with preservation of consumed bytes. Do not duplicate StandardCharsets constants unnecessarily or use host default. Charset selection belongs to format/provider callers; define a separate resolution/provenance contract if needed. Explicit unsupported charset/conflicting declaration must be diagnosed. Preserve binary formats and original bytes; no heuristic dependency. Do not apply generic BOM handling to native Excel/PDF/JSON parsers without a format-specific decision.

| Batch | Deliverable and acceptance |
|---|---|
| P10-U01 | This inventory and read-only database audit; owner reviews proposed boundaries |
| P10-U02 | Shared strict text encoding utilities; test UTF-8, UTF-16LE/BE, Windows-1252, ISO-8859-1, malformed bytes, unmappable characters, isolated surrogates, BOM and streaming |
| P10-U03 | Owned text and HTTP boundaries: SQL resources, config/encrypted backups, log writer/reader, PowerShell version/documentation scripts, explicit HTTP decoding and diagnostic provenance; retain format interoperability |
| P10-U04 | CSV BOM/legacy encoding, network and file JSON, HTML declared charset conflicts, native Excel/PDF regression fixtures; no global transcode |
| P10-U05 | Reconcile actual SQL metadata and JDBC mappings, ASCII contracts, collation and index behavior, explicit fresh-install default; no existing-schema changes without approval |
| P10-U06 | Selective Unicode normalisation/validation, field-specific comparison and length rules, no source mutation |
| P10-U07 | Consolidated source review, regression and local build/test acceptance; final documentation and release pass follows separately |

Fixtures: Welsh names (e.g. Llŷn), accented Latin café and decomposed cafe + combining acute, Greek, CJK, supplementary characters, £/€/smart quotes, invalid UTF-8, Windows-1252 vs ISO-8859-1 bytes 0x80/0x93/0x94, UTF-16 endian/BOM cases, embedded FEFF, trailing/leading spaces and invalid surrogate sequences. Test source byte fidelity, malformed/conflict diagnostics without sensitive payloads, case/accent comparisons and SQL lengths, GUI/log/console and Windows PowerShell/PowerShell 7 interoperability. Actual provider encodings must be verified with representative inputs and documented declarations. Legacy collation semantics and historical text corruption cannot be inferred solely from DDL.

P10-U01 is review-only: no Java, tests, DDL, stored records, dependencies, POM, main or final documentation changed. The focused inventory and metadata-only diagnostic are working deliverables. P10-U02 next, subject to owner acceptance.

## 5. Deployed database reconciliation — 23 December 2026

Owner supplied Database.csv, TextColumns.csv and TextIndexes.csv from the read-only text schema audit. All three were read directly as UTF-8 with an initial BOM, CRLF line endings, comma separators and no header row; result-set columns interpreted using the diagnostic SELECT order. This also provides a real example of an initial UTF-8 BOM requiring handling at the file boundary. No raw application records or secrets were included in the exports.

- Database OpenData; SQL Server 17.0.1165.4, Enterprise Developer Edition (64-bit); server and database collations both Latin1_General_CI_AS.
- 94 unique text-column rows across 25 tables, all definition_status MATCH and collation_status AGREED_COLLATION. Independently compared exported expected/actual datatype, maximum byte length and nullability; no discrepancies, missing/unlisted rows or duplicate column identities. Canonical sorted schema/table/column/type/max_length/nullability tuples from the committed audit and exported expected columns both count 94 and have FNV-1a checksum 49637986 (a reconciliation check, not a cryptographic integrity guarantee).
- 50 NVARCHAR, 41 VARCHAR, 3 CHAR; 80 NOT NULL and 14 nullable; core 35, octopus 28, ofgem 27, openmeteo 4. No text columns reported for electricdemand or electricsupply. Three NVARCHAR(MAX) columns: core.application_property.property_value, core.plugin_property.property_value, core.ingestion_error.raw_payload.
- Index export: 64 index-column memberships, representing 45 distinct text columns in 34 distinct indexes containing text columns. Of these indexes 22 are unique and 15 primary keys (primary keys are included in the unique count). 55 memberships are key columns and 9 included columns; 40 distinct text columns participate in unique-index keys. Indexed text column types: 32 VARCHAR, 10 NVARCHAR, 3 CHAR. All index-column collations agree; no unmatched indexed column references or duplicate index rows.
- Particular care: Octopus tariff_name participates in all four billing-table primary keys; statement_file and adjustment_file file_name participates in unique file-name/hash indexes. Ofgem region_name and payment_method_name have unique indexes; OpenMeteo LocationKey is unique. Configuration property/plugin codes and other restricted identifiers also participate in keys. Do not change canonical forms, comparison semantics, datatypes or key widths without considering collisions, joins and indexes. A proposed NFC comparison must not automatically rewrite existing key values.

### Consequences for P10-U05

No existing schema datatype or collation conversion is indicated by the metadata reconciliation. Retain all 94 existing column definitions provisionally; evaluate field-specific ASCII restrictions and national JDBC bindings separately. Both fresh creation paths currently inherit the server collation; on this installation that happens to be correct. Making the agreed collation explicit for newly created databases is still a proposed U05 consistency improvement, not an instruction to alter the deployed database.

The export demonstrates metadata compatibility only; it does not prove Unicode round trips, stored-value fidelity, effective JDBC Unicode parameter configuration, or supplementary-character comparison/length semantics. Those tests, fresh-install verification and any exceptional migration decisions remain U05/U07 acceptance items. No additional database metadata export is currently required for U02–U04. No Java, DDL, dependency, configuration, main or final documentation changes in this reconciliation. Proceed to U02 when authorised by the owner.

## 6. P10-U02 — shared strict text encoding facilities

Owner authorised P10-U02 after the database inventory reconciliation. Implementation commit `879367f8a6e705725b0ae4c78dafc476780e2d19`. The new JDK-only foundation types are:

- TextEncoding: fresh strict encoder/decoder factories (REPORT for malformed and unmappable input); explicit whole-array decode and string encode; buffered streaming reader/writer factories; bounded consumeBom(PushbackInputStream); resolveCharset(Optional<ByteOrderMark>, Charset declared, Charset fallback). No implicit host default or heuristics; no global Unicode normalisation. Null fallback means no authorised default. A BOM and explicit declaration must agree; generic UTF-16/UTF-32 declarations allow matching BOM-selected endianness. Fallback only applies when both BOM and declaration are absent. Callers retain observed BOM and declaration/default provenance and own the format-specific resolution policy and diagnostic context.
- ByteOrderMark: UTF-8, UTF-16LE/BE and UTF-32LE/BE recognition, with four-byte signatures checked first. Optional JDK charset support resolved only when needed. Signature recognition is not arbitrary charset detection. consumeBom requires at least four free pushback bytes, consumes only the recognised initial signature and restores all other inspected bytes. It does not close the stream. On I/O failure caller must not assume the stream position is intact. Use only at a format boundary that permits a BOM; do not use on binary files. The FF FE 00 00 prefix is inherently ambiguous between UTF-32LE and a UTF-16LE signature followed by NUL; longest signature is selected, and an incompatible explicit declaration fails rather than guesses.
- Charset-native signature semantics remain intact for plain encode/decode and reader/writer. UTF-8 encoding emits no automatic BOM. UTF-16 generic encoding can emit a signature. JDK UTF-32 decoders can consume an initial FEFF even when endianness is explicit: when using those native decoders with meaningful immediately following FEFF text, retain the original signature rather than consuming it separately. This limitation was confirmed in the local JDK and documented. Embedded FEFF following ordinary text is retained. No custom UTF-32 codec or charset detection dependency added.

Streaming reader/writer closes its underlying stream; a coding error may be reported during a buffered operation or final flush/close. Publish owned output only after successful close, preserving existing atomic staging contracts. Whole-array utilities are for bounded payloads, streaming factories for large text. Charset selection and HTTP/document declaration parsing are later boundary-specific work.

Ten JUnit test methods in TextEncodingTest cover multilingual UTF-8/16, legacy CP1252/Latin-1 and CP1250 distinctions, malformed bytes and isolated surrogates, unmappable characters, fresh codecs, complete/truncated BOM signatures, preserved bytes, charset conflicts/defaults, split reads and writes and streaming failures. Package Javadoc updated; no production callers migrated yet. Unicode normalisation and field-specific length validation remain U06, not part of this generic encoding batch.

### Focused verification

The original committed production sources were reconstructed locally and independently verified against Git blob hashes: ByteOrderMark `3ace39c5d8efd91d2237febea73d945178c10d88`, TextEncoding `14515d6b5ecd50ffe3ebcb3d0cb6c53094595df2`. Both compiled using JDK 21.0.12.1 and javac -encoding UTF-8 -Xlint:all, without diagnostics. Standalone harness passed 12,615 assertions: 12,000 generated checks (1,000 deterministic random valid Unicode strings, six Unicode encodings, encoded-byte comparison with JDK and round-trip equality), 115 fixed/boundary checks (legacy encoding, BOM, conflicts, malformed input, streaming including one-byte reads, and exact byte restoration), and 500 concurrent UTF-8 round trips. UTF-32 native leading-FEFF behaviour separately checked in JShell. Subsequent documentation-only comments clarify that behaviour and a JUnit regression covers split BOM/read handling; standalone production behaviour unchanged. Full Maven/JUnit, Checkstyle and SpotBugs not executed here: Maven unavailable and installed JDK below application build requirement. Actual provider integration, Windows console and database round-trip verification remain pending.

P10-U02 source implementation complete for owner validation. P10-U03 next: migrate owned text and HTTP byte/text boundaries, without changing external file contracts indiscriminately. No DDL, plugin behaviour, dependencies, configuration, POM or main changes. Final documentation/release pass deferred until section 2.6 is complete.

## 7. P10-U03 — owned text and HTTP integration

Owner accepted P10-U02 and pushed formatting changes at `7e1e3fcc0a6adb863b0feda3f5cf4867e06ff140`. All U03 commits descend from that owner baseline; only the relevant sections are changed. Main and existing database/schema are untouched.

- TextEncoding.decodeUtf8 and utf8Reader implement a fixed UTF-8 document contract: accept and consume one optional initial UTF-8 BOM; reject UTF-16/32 signatures and malformed input; retain embedded FEFF and source bytes. Plain encode/decode still preserve the charset's native semantics and do not strip a UTF-8 BOM. Streaming reader construction requires caller-owned cleanup if opening fails.
- SqlScriptExecutor validates the complete UTF-8 resource before borrowing the JDBC connection. Bootstrap, packaged and external properties and AES key-path property sources now use strict UTF-8 document readers, as does the outer encrypted configuration backup. Existing Files.newBufferedWriter(..., UTF_8) and ASCII key-file Files.readString remain explicit and strict, so no duplicate writer replacement is necessary. Java Properties Reader semantics, existing key/value normalisation, backup layout, AES format, nonce/tag handling, and staging/atomic publication remain. AES plaintext conversion now uses strict encode/decode without BOM removal; malformed surrogate plaintext and malformed decrypted UTF-8 fail. Plaintext migration semantics unchanged. Escaped surrogate validation after Properties.load and arbitrary in-memory text belong to U06.
- JUL FileHandler explicitly uses UTF-8; existing GUI Files.readString(..., UTF_8) already decodes strictly. Console handler retains runtime/terminal policy. Standard JUL does not expose a REPORT encoder for malformed in-memory log strings; U06 validation and local console/legacy log checks remain. No conversion of historical log files.
- OpenMeteo and NESO CKAN JSON requests use byte responses and the shared HttpRequests.decodeJsonUtf8 policy, after accepted transport status. Optional UTF-8 BOM is tolerated; explicit conflicting, unsupported or malformed charset parameters fail, including repeated declarations. Quoted non-charset parameters may contain semicolons. FINE logging records the host and HTTP declaration versus network JSON contract without logging raw header values, URLs or body text. No additional retry for invalid character encoding. Media type and JSON syntax remain caller concerns; escaped surrogate/file JSON, HTML/CSV and binary format handling are U04. Existing getText remains available for other callers; raw file downloads unchanged.
- Update-Version.ps1 uses strict .NET UTF8Encoding(false,true), recognises an optional initial UTF-8 BOM, rejects non-UTF-8 Unicode signatures, and writes changed files as BOM-free UTF-8 while preserving text/line endings. An invalid file is not rewritten; the script remains a per-file update, not an atomic repository-wide transaction. Five other scripts now specify their input encoding rather than host defaults (Build-Windows-Package, LookForDuplicateClasses, Test-DocumentHeaders, Test-Gui-Batch7, Invoke-Documentation). These read-only Get-Content paths are explicit but do not promise strict malformed-byte rejection. Existing CHM ASCII project format and jpackage launcher properties output are retained pending actual consumer interoperability tests. Test-VersionEncoding.ps1 supplies isolated valid/invalid byte fixtures for local Windows PowerShell 5.1/PowerShell 7 execution.

### Verification and remaining limitations

Production integration commit `44728425792121f15a243abede29575a8e49fcc1`, script changes `21c759bb5f3fe1d2360be4d6450e1e8b4ae2deb3`, regression tests `2bb66053071e4c2dfc5ed5969075152b53baae79`. Seven added JUnit methods cover fixed UTF-8 documents, SQL resource validation before borrowing, external properties, exact AES secret round-trip and malformed surrogate rejection, log output and loopback JSON charset/encoding failures. Package Javadoc updated. A standalone harness compiled isolated copies of the relevant TextEncoding, ByteOrderMark and HttpRequests methods with JDK 21.0.12.1 and javac -encoding UTF-8 -Xlint:all -sourcepath empty; initial flat-directory compilation was corrected with explicit sourcepath. Executed with -Dfile.encoding=windows-1252, passed 8,049 assertions: 8,000 generated comparisons across 1,000 deterministic Unicode strings with and without BOM (array decoding, reader, byte preservation, HTTP response stub), 49 other checks (malformed bytes and incompatible signatures, HTTP charset conflicts, properties loading, strict secret encoding and standalone JUL UTF-8 file output). These are isolated method copies, not hash-verified full sources or full application integration. No Maven or PowerShell executable available in the execution environment; repository connector access works but direct git networking is unavailable. Full reactor/JUnit/Checkstyle/SpotBugs, the committed PowerShell fixtures, actual provider responses and Windows GUI/console checks must be run locally. U03 source implementation complete for owner validation; U04 next. Final documentation/release review remains deferred.

## 8. P10-U04 — external format boundaries and Ofgem numeric diagnostics

Owner approved the Ofgem display-value policy and proposed diagnostic refinement following the successful full Ofgem execution on 23 December 2026. The newly introduced session-wide GUI verbose logging control (commits `38ac83389a002eacb8658676fb7be4484ad31091` and `2db7e7c73307aed6bde1c36cff74a795c03c5aba`) also received real execution evidence: FINE records persisted across runtime configuration. This is not proof of every GUI toggle interaction or full reactor test.

### Ofgem source authority and diagnostic policy

The supplied log for the archived January 2027 Ofgem workbook reported SUCCESS, 384 read, 384 updated, zero inserted/skipped, duration four seconds, dryRun=false. All 65 logged numeric/display value pairs were replayed with the new diagnostic enum: 19 tiny floating-point artefacts, 46 differences consistent with rounding to pennies, no hidden numeric or significant differences, maximum absolute difference GBP 0.005. The owner accepted retaining published displayed GBP values, exact DECIMAL(19,6) validation and archived workbooks. This is evidence for the tested workbook, not an independent guarantee of every historical workbook or Ofgem's formal calculation rules.

OfgemDisplayDifference introduces diagnostic-only thresholds: absolute delta at most GBP 0.000000001 is classified as a floating-point artefact (FINEST); delta at most GBP 0.005 with a display value expressible to two decimal places is consistent with display rounding (FINE); larger or unexpected precision differences are WARNING; underlying numeric values with blank/dash display are WARNING and retain existing omission behaviour. Invalid displayed amounts continue to fail extraction and are reported by the existing execution failure path. INFO gives four independent category counts for each workbook. These tolerances do not establish mathematical equivalence or an authorised settlement rounding mode and never modify imported values. Counts apply to processed output cells, not all workbook cells. No changes to monetary persistence, provider model or schema.

### Format integration

- CSV now opens strict streaming TextEncoding.documentReader with the explicit dialect charset. Accept compatible UTF-8/16/32 BOMs (generic Unicode families resolve endianness); reject conflicting signatures or malformed/unmappable bytes; preserve embedded FEFF and quoted content subject to existing dialect whitespace rules. Declared legacy CP1252, Latin-1 and other supported charsets remain available, no guessing. Longest BOM signature ambiguity remains documented. Native UTF-32 decoder consumes its original signature. Source bytes and record mapping unchanged.
- File JSON now follows a fixed strict UTF-8 document contract with optional UTF-8 BOM, consistent with network JSON and OpenData-owned text. This intentionally disallows UTF-16/32 JSON files previously auto-detectable by Jackson; no reviewed production provider requires those encodings. An explicit format-specific compatibility decision is needed if a future legacy source does. Trailing JSON documents/tokens are rejected, so valid prefixes cannot conceal invalid trailing input. Existing typed/list/map/tree contracts and mapper numeric binding remain. Validation of isolated surrogate escape sequences after JSON parsing is deferred to U06 alongside in-memory text validation (strict byte decoding alone cannot detect ASCII escape sequences that represent invalid Unicode).
- Shared HttpRequests contentTypeCharset and responseCharset parse explicit charset parameters consistently for network JSON and HTML. Conflicting repeated declarations, unsupported charsets and malformed parameters fail. Quoted unrelated parameter values containing semicolons do not become charset declarations. JSON remains UTF-8.
- HTML uses explicit transport declaration and BOM agreement, otherwise Jsoup's native declaration discovery/default. It then strictly decodes the original bytes, validates recognised meta charset declarations and parses the resulting text with the final response URI. The detection parse is only used when no transport/BOM evidence exists; actual link extraction uses the strict result. This is targeted HTML discovery, not a general XML parser or full browser encoding-sniffing algorithm. Some contradictory or malformed legacy pages previously accepted may now fail; test actual landing pages. No global legacy charset guessing or transcoding of downloaded files.
- Excel (POI) and PDF (PDFBox) stay native binary parsers with no generic charset or text normalisation applied. New regression fixtures cover Unicode XLS/XLSX sheet names, text and string formulas (evaluated/cached), and PDF font-mapped Western European text/currency. PDF glyph mapping and broader historical/supplementary-character coverage remain dependent on source fonts and local acceptance. No changes to spreadsheet numerical display policy or PDF extraction ordering.

### Verification

Parser changes `9037d5c59866042d7ca2cb2719381095fd91c3b0`; Ofgem diagnostics `565f19464efe286a8c903016a0931c43a860e273`; parser regression fixtures `7e60ce10b10fb8a4f91ba81d33036df507993438`. Three exact production sources were reconstructed and independently checked against their Git blob hashes: TextEncoding `7b1180f39a500daf064f98d4b47e8031e2ea8a04`, ByteOrderMark `5040efba8f712ae11a447c552c180fc07e30290f`, OfgemDisplayDifference `0a969eef315aceb4c4aa635a15812f9f1ce4e4aa`. Compiled on JDK 21.0.12.1 with javac -encoding UTF-8 -Xlint:all. Standalone harness passed 131 checks (55 document-reader checks including one-byte reads, long streams, UTF-8/16/32 BOM and double-FEFF preservation, CP1252/Latin-1 and malformed/conflicting input; 76 Ofgem checks including all 65 supplied numeric/display pairs, aggregate counts, maximum delta, classification boundaries and logging levels). This executes only those three types, not the full library-backed parsers, JUnit or GUI. Added JUnit fixtures for all five formats and Ofgem diagnostics, including workbook summary. Full Maven, JUnit, Checkstyle, SpotBugs and actual provider compatibility must be validated in the owner's environment; Maven and required dependency versions are unavailable here. No schema, dependency, POM, configuration, historical data, main or final documentation changes. P10-U05 next after local validation: SQL Server Unicode storage and JDBC mappings using reconciled 94-column inventory; retain existing collation and schema unless explicitly approved otherwise.

## 9. P10-U05 — SQL Server Unicode storage and JDBC consistency

Owner accepted U04 for progression. Baseline `581064ab26a4d7963bcc1f7dad7dd5c5246d83f2`. Re-read the three supplied audit CSV files using UTF-8 with BOM handling: Database.csv reports SQL Server 17.0.1165.4 Enterprise Developer Edition and database/server Latin1_General_CI_AS; TextColumns.csv contains 94 MATCH and AGREED_COLLATION records (50 NVARCHAR, 41 VARCHAR, 3 CHAR); TextIndexes.csv contains 64 memberships. No new live metadata query or application data read was performed. Earlier reconciliation remains the deployed evidence.

### Binding policy and mapping

Microsoft JDBC national setters always transmit Unicode regardless of sendStringParametersAsUnicode; ordinary setString depends on that property (default true). Explicit setNString/getNString are used for known national columns; ordinary methods retained for existing CHAR/VARCHAR codes. Do not globally set sendStringParametersAsUnicode=false or override user connection settings, and do not claim ordinary setString necessarily sends a non-Unicode parameter. No broad ASCII enforcement or transliteration of externally supplied identifiers; review field contracts in U06. Unknown-destination generic SqlServerRepository remains unchanged, as it can also map non-text columns and lacks a typed schema contract. No new JDBC dependency or driver-specific API.

Reference: Microsoft Learn [International features](https://learn.microsoft.com/en-us/sql/connect/jdbc/international-features-of-the-jdbc-driver?view=sql-server-ver17), [connection properties](https://learn.microsoft.com/en-us/sql/connect/jdbc/setting-the-connection-properties?view=sql-server-ver17), [nchar and nvarchar](https://learn.microsoft.com/en-us/sql/t-sql/data-types/nchar-and-nvarchar-transact-sql?view=sql-server-ver17).

| Production type | Changed national bindings | Destination / use |
|---|---:|---|
| JdbcCompletedFileKeys | 1 | Completed file_name read; hash unchanged |
| JdbcConfigurationPropertiesSource | 4 | Application/plugin property values |
| JdbcConfigurationSnapshotStore | 16 | Configuration values, registry display name/description, database identity metadata |
| SqlServerIngestionAuditRepository | 8 | Source page/URI/file name/content type, host, status/error message and raw payload |
| JdbcPluginRegistry | 3 | Registry display name/description, plugin.enabled property value |
| JdbcPluginRunAudit | 4 | PluginId, ThreadName, HostName, ErrorMessage |
| ElectricityRecordUpsertAdapter | 6 | Tariff name in key/insert/update and reading types |
| GasRecordUpsertAdapter | 6 | Same for gas; both adapters shared by Octopus and Adjustment |
| OctopusPersistenceRepository | 2 | File name in MERGE source and insert |
| OctopusAdjustmentPersistenceRepository | 2 | Adjustment file name in MERGE source and insert |
| OfgemPersistenceRepository | 7 | URLs, file name/content type, period name, source sheet and run status message |
| OpenMeteoRepository | 9 | LocationKey, LocationName, TimeZone, WeatherDescription, Unicode application-lock resource |
| **Total** | **68** | Existing binding call sites, not a count of distinct columns |

All 94 persistent column definitions, indexes, lengths, nullability and existing collations retained. Null national values use setNString(index, null), not empty strings. Numeric and temporal bindings unchanged. OpenMeteo's transaction-scoped #OpenMeteoDaily WeatherDescription uses COLLATE DATABASE_DEFAULT rather than inheriting tempdb's collation. Reviewed packaged Ofgem national seed literals already use N prefixes. Existing provider model trim/truncation and SQL legacy comparison policies not changed; in particular UTF-16-safe truncation, malformed in-memory surrogate validation and comparison/normalisation rules are U06 tasks. VARCHAR identifiers may be lossy outside the destination code page; no assertion that all arbitrary user strings are ASCII or that setNString can make a VARCHAR column lossless.

### Fresh installation policy

Both SqlServerInitialiser and sql/001-create-database-and-login.sql now explicitly create absent databases with Latin1_General_CI_AS, the previously agreed default. Existing databases are never altered; the setup paths report a warning if a different collation is observed. SQL bootstrap password literal now uses the national prefix, matching the GUI DDL path; SQLCMD substitution restrictions remain. No ALTER DATABASE, ALTER COLUMN, data migration or re-indexing. This is a fresh-install default decision and an ephemeral staging-table definition change, not a migration of deployed tables. Local first-run test on a server with a different instance default remains outstanding.

### Real database verification deliverables

- sql/diagnostics/adr-0075-unicode-round-trip.sql: synthetic batch-local table variable only; reports database/server metadata, exact byte round trips for bounded/MAX Unicode, null/empty, hash/code widths, supplementary UTF-16 byte storage and SQL LEN/SUBSTRING, case/accent/canonical-equivalence comparisons and the observable loss from converting Unicode to legacy VARCHAR. Does not read or modify application rows. Report supplementary and canonical comparison behaviour rather than assuming the non-SC collation supports full Unicode semantics.
- SqlServerUnicodeRoundTripTest: opt-in real-driver JUnit, enabled by OPENDATA_TEST_JDBC_URL. Supply OPENDATA_TEST_JDBC_USER and OPENDATA_TEST_JDBC_PASSWORD locally if required; omit sendStringParametersAsUnicode from URL, because the test sets it true and false separately. Batch-local table variable only; verifies national setters/getters, exact UTF-16LE bytes, large NVARCHAR(MAX), nullable and empty values and ASCII code with both settings. Do not upload passwords or connection strings containing secrets. SQL script results alone do not establish JDBC transport fidelity.

### Verification status

Production commit `37af17ef4135e61d80a028f87529e5e70f03d86b`, regression updates `eddf6b56644bc8df37815b421ba7b821a749bc5a`, live diagnostic fixtures `20f64339a151b87b7e606bd0ebb14d24658db8cf`. Updated nine existing regression test classes to reflect the explicit getters/setters and verify configuration Unicode values, audit null/message handling, shared Octopus exact decimal and national text parameters, and OpenMeteo bindings; added one opt-in real-driver test class. Static compare verified no removed since tags or new overlength Java lines in those commits. Actual local CSV re-read completed; no Maven, SQL Server or sqlcmd available in this environment (installed JDK 21.0.12.1, below build minimum). No claim of executed JUnit, Checkstyle, SpotBugs, real database or driver round-trip success. Run the full reactor locally and execute the diagnostic; use the opt-in JDBC test to verify the real driver. Supplementary-character storage and comparison, non-ASCII legacy codes, effective user connection settings and actual historical text fidelity remain unproven until tested. U05 implementation delivered for local validation; U06 next. Final documentation and release pass remains deferred. Main untouched.

### Deployed SQL Unicode probe reconciliation — 23 December 2026

Owner supplied four CSV exports from sql/diagnostics/adr-0075-unicode-round-trip.sql:
Database(1).csv, adr-0075-unicode-round-trip.csv, adr-0075-unicode-round-trip2.csv and
adr-0075-unicode-round-trip3.csv. Read all four directly as strict UTF-8 with initial BOM,
CRLF line endings and no header row. Column interpretation follows the committed SELECT order.

- OpenData, SQL Server 17.0.1165.4; server and database both Latin1_General_CI_AS.
- Five synthetic rows, all ten bounded/MAX binary round-trip comparisons MATCH.
  Row 1: multilingual sample (Welsh, composed/decomposed accented Latin, Chinese,
  pound/euro) 42 bytes, SQL LEN 21, repeated MAX value 12,600 bytes.
  Row 2: supplementary U+1F680, bounded and MAX both 4 bytes, SQL LEN 2.
  Row 3: bounded empty 0 bytes, MAX SQL NULL; row 4: bounded SQL NULL, MAX empty 0 bytes.
  Row 5: embedded U+FEFF and trailing space preserved (8 bytes, LEN 3);
  decomposed cafe + U+0301 in MAX preserved (10 bytes).
  All hash fields have 64 bytes; ASCII code column returned OFGEM_PRICE_CAP, MPAN_001,
  EMPTY, literal NULL, EXACT respectively. Export represents SQL NULL as text NULL;
  interpret the storage nulls using lengths and the known fixture, not CSV text alone.
- Comparison result case_equal=1, accent_equal=0, canonical_forms_equal=1.
  The tested composed/decomposed cafe forms compare equal but retain different bytes.
  This is an observed comparison for these specific values, not a guarantee of general
  canonical equivalence or identical Java/SQL comparison semantics.
- Supplementary storage: SQL LEN=2, DATALENGTH=4, UTF-16LE 0x3DD880DE.
  SUBSTRING(value,1,1) returned 0x3DD8, an isolated high surrogate. Confirmed actual
  non-SC string-function behavior. LEN also excludes trailing spaces (row 5),
  so do not use LEN as an exact NVARCHAR capacity or fidelity check.
- Legacy VARCHAR conversion: original "Llŷn café café 中文 £€" became
  "Llyn café cafe´ ?? £€"; varchar_preserved_unicode=0. Confirms best-fit
  substitution and loss, not merely replacement with question marks. No application
  record was involved. National parameter binding cannot make legacy VARCHAR storage
  lossless when the destination code page cannot represent the input.

SQL storage probe accepted for progression: no existing datatype or collation migration
indicated for the known Unicode fields. Retain the agreed Latin1_General_CI_AS and
all indexed keys; do not globally normalise, transliterate or rewrite persisted values.
U06 must distinguish Unicode scalar validity from UTF-16 capacity: reject unpaired
surrogates, truncate only approved bounded diagnostic text without splitting a pair,
measure NVARCHAR(n) capacity in code units including trailing spaces, preserve raw
source/secret/key values, and apply NFC only to explicitly approved comparison fields.
Review VARCHAR field contracts and lossless representability (strict rejection rather
than best-fit substitution where applicable); do not assume all external identifiers
are ASCII or change existing column definitions without explicit approval.

This verifies SQL engine storage and comparison with synthetic batch-local values,
not Java-to-SQL transport, application persistence, all historical text or every
possible character. Opt-in SqlServerUnicodeRoundTripTest against the real Microsoft
driver, full Maven/Checkstyle/SpotBugs and fresh-install validation remain outstanding
unless separately confirmed. No code, SQL, schema, configuration, main or final
documentation changes in this reconciliation. U06 ready for owner authorisation.

## 10. P10-U06 — selective Unicode normalisation and validation

Owner authorised U06 after the successful SQL storage probe. Baseline `9b2c4872f8010ae5d50a67fdefbf1cb2bc75dc37`. The observed non-SC collation behavior (supplementary character LEN=2 and SUBSTRING splitting a surrogate pair) and lossy legacy VARCHAR conversion motivate explicit Java boundary checks. Retain Latin1_General_CI_AS, existing persistent column definitions and keys.

### Implementation decisions

- New API foundation UnicodeText: requireWellFormed rejects unpaired UTF-16 surrogates; requireUtf16Capacity measures code units including trailing spaces; requireEncodedCapacity checks strict encoding, exact byte capacity and decoded equality; nfcForComparison returns an explicit NFC comparison representation. No implicit normalisation, accent removal, NFKC, transliteration or truncation of validated source values. Null is not an empty string; validation of required values preserves the caller's null contract. Unicode scalar validity is not a complete field grammar or a guarantee that arbitrary control characters are appropriate in a field.
- diagnosticPrefix is confined to derived diagnostic messages and audit thread/host text. It stops before splitting a valid surrogate pair, and explicitly replaces isolated units with U+FFFD in the diagnostic representation so failure reporting does not create another malformed string. It is not a source repair operation or grapheme-cluster-safe truncation algorithm. Applied to PluginFailureReport, JdbcPluginRunAudit and bounded ingestion audit messages; raw payloads and provenance are validated, never truncated or normalised. The existing raw archived files remain untouched.
- DataValues required text checks use UnicodeText while retaining their established blankness/trim semantics and exception contracts; capacity is checked after existing trimming. ConfigurationPropertyReader validates decoded property keys and values, including Java properties escapes, before existing key case and value trim handling. ConfigurationBackupFile validates decoded authenticated payload and outer properties without applying that trim policy. Existing AES and backup layout are unchanged. No new trimming/normalisation of password values. Legacy trimming already present in application configuration is not removed by this batch.
- DiscoveryTextNormalizer applies NFC and locale-independent lowercase only to the derived token-matching text, then NFC again after case conversion. Retains Unicode letter, mark and number tokens instead of the former ASCII-only token rule. Matching canonically equivalent accents is intentional; this changes discovery matching for non-ASCII terms and warrants actual provider regression tests. No NFC on persisted names, file keys, hashes, URLs, tariffs, configuration keys, passwords, or raw content. Does not attempt to reproduce SQL collation comparison.
- JsonDataParser uses UnicodeJsonParser (Jackson JsonParserDelegate) on all shared file/string typed, list, map and dynamic tree reads. Validates decoded field names and strings, including escaped surrogate sequences, and routes convenience token advancement and skipChildren through validation. No tree conversion of numeric tokens, no global mapper numeric coercion change. Full Jackson integration is not executed here; custom deserializers and any direct library entry points outside the shared service remain U07 review targets.
- Storage checks use the reconciled audit byte lengths (NVARCHAR maximum byte length divided by two): Octopus tariff 200 UTF-16 units, reading types 100, file names 260; meter identifiers VARCHAR(100), MPAN VARCHAR(13), MPRN VARCHAR(20). Existing numeric identifier grammar, trim behavior and signed decimal semantics retained. Legacy identifiers use strict Windows-1252 round-trip validation, not a blanket ASCII rule. Ofgem fixed provider codes and cell references use US-ASCII and audited VARCHAR widths (40/30/40/20/20); sheet name NVARCHAR(128), period NVARCHAR(100); published monetary values unchanged. OpenMeteo daily location and description NVARCHAR(200). Configuration JDBC property keys VARCHAR(200), plugin id VARCHAR(100), implementation class VARCHAR(500), registry display name NVARCHAR(200), description NVARCHAR(1000); property values validated without an artificial MAX limit. Ingestion audit provenance URI 2048, file name 512, content type 255 UTF-16 units; derived status/error messages bounded at 2000/4000, host 255. PluginRun plugin id 100, thread/host 128, error message 4000 UTF-16 units. All reject lossy source values rather than truncating them; diagnostic exception explicitly noted above.
- Windows-1252 policy is for the agreed legacy collation and reviewed fields, not an assertion that every installation or every VARCHAR destination uses this code page. No connection-property override. No schema migration or key canonicalisation. Not all 94 columns have new independent field-level validators: remaining generated codes, generic map-based repository, unused/legacy paths, direct library callers and nullable/length edge cases are consolidated-review items. Actual SQL/JDBC comparison collisions and all source historical fidelity are not established by the standalone tests.

### Verification

Commits `31bd7f70e26d8ef564a10a37e8c0eeed083b1646` (foundation and initial boundary changes), `cae0e1d1277875f1625a529338285c0c139d5f0f` (JSON tokens and national fields), `f56b3db53b4d03021ec4393dfbc55cd93ab59c25` (configuration/Ofgem storage checks), `209e3386b0ca0a72566fb67ffe759fda6ad4922f` (regression fixtures), `234e1e8eddb2f3c1a9fcd2dafe152d6ca442a710` (audit and model boundaries).

Four exact production sources compiled with JDK 21.0.12.1, javac -encoding UTF-8 -Xlint:all -sourcepath empty, after Git blob verification: UnicodeText `674145224192d21e0258c74aa8eac26c15fcda97`, TextEncoding `7b1180f39a500daf064f98d4b47e8031e2ea8a04`, ByteOrderMark `5040efba8f712ae11a447c552c180fc07e30290f`, DiscoveryTextNormalizer `8e6984ad855eadeb669cfba2286852e65dc593ba`. Standalone Smoke harness rerun after last code commit: PASS 13,615 assertions (9,000 generated checks over 1,000 valid Unicode strings; 4,096 checks for all 2,048 isolated surrogate units and diagnostic replacement; 507 checks over all 256 Windows-1252 byte values; 12 additional fixed cases). This executes only the four foundation types, not the full application. Static comparison: 30 Java files changed/added, 14 new JUnit methods, no removed since tags or added overlength Java lines. Maven, required Jackson dependencies, full reactor JUnit, Checkstyle and SpotBugs not available here; the committed parser, configuration, audit and provider fixtures remain local validation requirements. Actual optional real-driver Unicode round trip and fresh-install acceptance from U05 still pending unless separately confirmed. Main remains unchanged. No SQL, POM, dependency or final-documentation edits.

U06 implementation delivered for owner validation. U07 remains the consolidated functional review and regression closure, including the outstanding boundary coverage and integration risks noted above. After U07, perform the deferred comprehensive documentation/Javadoc and ADR-register update, final release review, merge only with owner approval, then owner blank-database end-to-end acceptance and release tagging as agreed.


## 11. P10-U07 — consolidated functional review (initial closure changes)

Owner confirmed successful local validation/testing on 23 December 2026 after
the deterministic diagnostic-boundary test fix (07fd2e12) and Jackson
dependency scope correction (72e9df7). The explicit Jackson annotations
compile dependency is required by Databind's production JPMS resolution;
the narrowly documented ignoredNonTestScopedDependency entry reflects
test-only direct annotation references. No general quality gate was disabled.
The confirmation applies to the preceding baseline, not the new U07 commits.

- Generic SqlServerRepository now validates every non-null record value for
  well-formed UTF-16 during its existing pre-connection validation pass.
  ImportException identifies the failure without exposing source content.
  Valid strings, nulls, ordering and setString bindings are preserved.
  Destination type, capacity and code-page fidelity cannot be inferred from
  the generic map contract; no blanket setNString or charset conversion.
  Production f141db3; regression tests 323680a (invalid high/low surrogate
  in a later record, no connection acquisition, valid Unicode and null binding).
- Reviewed shared JSON parser and validating delegate: the existing shared
  document/list/map/tree entry points use the validating wrapper, including
  skipChildren and convenience advancement. This is a source inspection,
  not a repository-wide proof of absence of direct Jackson users.
- Reviewed shared CSV reader (explicit dialect charset and strict document
  reader), NESO CSV helper (numeric/date semantics), configuration property
  reader and release defaults export (explicit UTF-8 writer), JUL file
  configuration and GUI log viewer/handler. Existing native Excel/PDF
  acceptance fixtures remain applicable. Console encoding deliberately
  follows the terminal policy; GUI live handler passes Java strings.
- Extended existing LogViewerServiceTest to exercise parameterised JUL
  logging through the real UTF-8 file handler and log viewer with Welsh,
  composed/decomposed accents, Greek, CJK, supplementary characters,
  currency symbols and embedded FEFF (5da0c59). This does not exercise
  actual JavaFX glyph rendering or terminal output.

New tests require local Maven verification. Remaining U07 work: complete
direct library entry-point and remaining storage/encoding boundary inventory;
review additional provider and configuration paths, generated legacy codes,
native format output, CLI/GUI rendering and actual provider compatibility.
Real-driver opt-in JDBC and fresh-install acceptance remain unconfirmed.
No persistent schema, collation, dependency version or main changes.
Do not mark U07 or ADR completed on this initial review evidence.


### Owner acceptance and ADR-0071 follow-up — 23 December 2026

Owner confirmed P10-U07 complete except approved R71-01–04. Those architecture
changes are now delivered (ea77f42, dacfc91, 38201d20), with targeted architecture
documentation and register reconciliation. See ADR-0071 closure evidence.
New architecture tests require local execution; combined final documentation,
release verification and end-to-end acceptance remain open. This does not
assert that the optional real-driver test or fresh installation was executed.
