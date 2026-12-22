# ADR-0075 — Section 2.4 numeric datatype inventory

- Date: 22 December 2026
- Target: 4.6.0
- Branch: `feature/4.6.0-adr-0075-foundation`
- Reviewed baseline: `e2bab89e7e18bc554c1cf565b5826ece4542d2ef`
- Status: source inventory and live datatype/nullability audit reconciled; P8-N01–N05 implemented; local validation, remaining provider changes and historical source precision checks outstanding
- Related: [ADR-0075](../decisions/ADR-0075-shared-constants-formatting-and-foundation-utility-enhancements.md)

## 1. Scope and evidence

Reviewed all ten unique packaged table-creation SQL resources (four core setup and six provider scripts), four corresponding standalone core scripts (identical Git blobs), key production Java models, parsers, JDBC loaders, and targeted tests. The corrected inventory enumerates 104 numeric and BIT columns across 25 permanent tables (103 ordinary columns and one non-persisted computed column in the repository DDL). It is based on repository DDL and the owner's exported live metadata, not a direct database connection. The five numeric columns in the temporary OpenMeteo staging table are recorded separately. Date/time, UUID, hashes, account/meter identifiers and general text are outside the numeric datatype inventory. No persistent FLOAT, REAL, MONEY or SMALLMONEY column appears in these ten reviewed definitions. No narrowing, SQL schema edits, Java changes or data migrations are authorised by this report.

| Schema | Numeric/bit columns |
|---|---:|
| core | 22 |
| electricdemand | 7 |
| electricsupply | 13 |
| octopus | 34 |
| ofgem | 19 |
| openmeteo | 9 |
| Total | 104 |

Evidence locations:
- `opendata-core/src/main/resources/sql/setup/{002-create-core-schema,003-create-configuration-store,003a-create-plugin-registry,006-create-plugin-run-audit}.sql`; equivalent root `sql/` files.
- `opendata-plugins/src/main/resources/sql/plugins/{electric-demand,electric-supply,octopus,octopus-adjustment,ofgem,openmeteo}.sql`.
- `opendata-api`: `JdbcUpsertExecutor.bindNullableDecimals`, `PluginMetrics`; `opendata-core`: `JdbcPluginRunAudit`, `SqlServerIngestionAuditRepository`, `JdbcConfigurationSnapshotStore`, `JdbcPluginRegistry`, `ExcelDataParser.PoiSheet.text`.
- Provider code: `NesoCsv`, `DemandRecord`, `GenerationMixRecord`, electric load/transform classes; `ElectricityRecord`, `GasRecord`, `OctopusStatementParser`, both shared upsert adapters and persistence repositories; `OfgemPriceCapWorkbookExtractor`, `OfgemPriceCapLevel`, `OfgemPersistenceRepository`; `OpenMeteoConfiguration`, `OpenMeteoResponse`, `DailyWeatherRecord`, `OpenMeteoTransformer`, `OpenMeteoRepository`.

## 2. Recommendations and priorities

| ID | Finding | Proposed action | Approval / risk |
|---|---|---|---|
| N01 | NESO CSV decimal tokens become Double; the generic binder converts every Number to double even if a future caller supplies BigDecimal. SQL targets are exact DECIMAL(18,3). Double.valueOf also accepts non-finite values. | Add an exact decimal parsing contract; change both record lists to nullable BigDecimal; retain alias order and blank/null tokens; use a typed BigDecimal binder and setNull(DECIMAL). Validate precision and scale before binding. Do not introduce a rounding default. Review grouped-token validation against source fixtures. | High source/API compatibility; no initial DDL change. |
| N02 | OpenMeteo stores decimal coordinates and temperatures but binds doubles. DailyWeatherRecord range comparisons allow NaN to evade coordinate checks; daylight Math.round can turn NaN into zero. | Validate finite inputs and null JSON explicitly; preserve source decimal values where needed. Coordinates must meet geographic bounds and declared scale; document any conversion/rounding policy before applying it. Check source precision before selecting exact decimal versus explicitly approximate input. Match staging and target. | Medium/high; no initial DDL change. |
| N03 | Octopus PDF decimal parsing and both shared adapters use BigDecimal/setBigDecimal, but no column-specific precision/scale check is evident in the reviewed model/binder path. | Add exact-fit validation for both normal and adjustment records; preserve negative corrections and six fractional digits. Correct stale numeric Javadoc describing fields as strings when implementation work is approved. | Medium; no narrowing. |
| N04 | Ofgem uses BigDecimal but extracts POI DataFormatter text, not necessarily the underlying numeric cell/formula result. Display formatting can already have rounded the cell. | Establish whether the published displayed value or underlying formula/cell value is the authoritative source; compare representative workbook fixtures before changing extraction. Keep DECIMAL(19,6), validate exact fit, and do not fabricate precision beyond workbook semantics. | High source interpretation; no initial DDL change. |
| N05 | Ofgem reads an INT dataset ID with getLong/setLong, and writes BIGINT ingestion counts using setInt. Current values fit but types are inconsistent. | Align the dataset FK to int/getInt/setInt (or checked narrowing where generic key API returns long); widen audit counts to long/setLong. Retain existing DDL and count semantics. | Low code risk. |
| N06 | Daylight is deliberately derived by rounding seconds to minutes, but the model uses long for SMALLINT and only checks nonnegative. Weather codes are int for SMALLINT. | Keep smallint and existing whole-minute definition. Validate finite source seconds and range before rounding; validate 0–1440 and 0–999 as applicable. Use checked conversion, not a narrowing cast; test fractional JSON codes and unknown valid code policy. | Medium code risk. |
| N07 | Monetary totals and annual caps are stored at six decimal places. | Preserve current scale until section 2.5 classifies settled values versus tariffs/model values and owner approves rounding. Do not change to MONEY or impose two decimals on storage. | High migration risk if narrowed; defer. |
| N08 | Live metadata supplied: all 103 originally expected columns MATCH; one known computed column was omitted from the audit. Historical source profiles remain outstanding. | Correct the audit and inventory; review representative raw datasets for range, precision, sign and missing values. | No datatype/nullability drift identified; source checks remain required before any migration. |

### Exact decimal policy for proposed implementation

Use `BigDecimal` from original decimal text where the source is authoritative. An exact-fit check can call `setScale(s, RoundingMode.UNNECESSARY)` and then verify `precision() <= p`; this accepts extra trailing zeroes and rejects genuine discarded fractional digits and integral overflow. Keep original source evidence. Do not silently coerce NaN, infinity, null or malformed input to zero. An approved provider-specific rounding policy must be explicit, tested and applied at the appropriate transformation boundary, never incidentally by SQL Server. Do not impose a shared rounding mode or reject valid source precision until fixtures and the owner confirm the policy. All decimal precision/scale candidates below retain the existing DDL provisionally.

Representable signed limits (not claims about source accuracy): DECIMAL(18,3) has 15 integral digits; DECIMAL(18,6) has 12; DECIMAL(12,6) has 6; DECIMAL(19,6) has 13; DECIMAL(9,6) has 3; DECIMAL(6,2) has 4. Integer ranges: TINYINT 0–255, SMALLINT -32768–32767, INT signed 32-bit, BIGINT signed 64-bit. Domain constraints may be narrower. BIT is a Boolean flag, not an arithmetic count.

## 3. Column-level inventory

Each row is an individual column in a permanent table, including the computed duration column. Current SQL type and nullability are from the reviewed DDL and corroborated by the supplied live metadata. Proposed types are unchanged initially; Java changes and validation are recommendations, not implemented. Risk describes the suggested change rather than an observed production failure. Source precision/accuracy and actual stored extrema remain unverified.

### core

| Table | Column | Current SQL type | Nullable | Current Java / binding | Meaning / unit | Proposed action | Risk |
|---|---|---|---|---|---|---|---|
| core.dataset | dataset_id | int | No | Ofgem getLong/setLong; SQL-generated identity | surrogate key | Retain INT; align Ofgem int mapping or checked conversion | Low code; no DDL |
| core.dataset | is_active | bit | No | SQL seed literal | active flag | Retain BIT | None |
| core.ingestion_run | ingestion_run_id | bigint | No | long; generated key | run identifier | Retain BIGINT | None |
| core.ingestion_run | dataset_id | int | No | SQL SELECT in core; Ofgem long/setLong | dataset FK | Retain INT; align Ofgem with parent key | Low code; no DDL |
| core.ingestion_run | rows_extracted | bigint | No | core long/setLong; Ofgem int/setInt | record count ≥0 | Retain BIGINT; align Ofgem audit binders to long/setLong | Low code; no DDL |
| core.ingestion_run | rows_loaded | bigint | No | core long/setLong; Ofgem int/setInt | record count ≥0 | Retain BIGINT; align Ofgem audit binders to long/setLong | Low code; no DDL |
| core.ingestion_run | rows_rejected | bigint | No | core long/setLong; Ofgem SQL literal 0 | record count ≥0 | Retain BIGINT | None |
| core.ingestion_run | duration_ms | bigint (computed in DDL) | Yes | SQL DATEDIFF_BIG; no JDBC write; nullable Long if read | elapsed milliseconds; NULL until finished_at is present | Retain existing computed definition; verify live expression if required | None for datatype; live expression not audited |
| core.source_file | source_file_id | bigint | No | long; generated key / setLong | identity / run FK | Retain BIGINT | None |
| core.source_file | ingestion_run_id | bigint | No | long; generated key / setLong | identity / run FK | Retain BIGINT | None |
| core.source_file | size_bytes | bigint | No | long/setLong | bytes ≥0 | Retain BIGINT | None |
| core.ingestion_error | ingestion_error_id | bigint | No | generated identity / long/setLong | identity / run FK | Retain BIGINT | None |
| core.ingestion_error | ingestion_run_id | bigint | No | generated identity / long/setLong | identity / run FK | Retain BIGINT | None |
| core.ingestion_error | source_file_id | bigint | Yes | nullable Long/setLong or setNull(BIGINT) | source FK / row ordinal >0 | Retain BIGINT and NULL | None |
| core.ingestion_error | source_row_number | bigint | Yes | nullable Long/setLong or setNull(BIGINT) | source FK / row ordinal >0 | Retain BIGINT and NULL | None |
| core.application_property | is_encrypted | bit | No | boolean/setBoolean/getBoolean | encryption flag | Retain BIT | None |
| core.plugin_registry | is_enabled | bit | No | boolean/setBoolean/getBoolean | enabled flag | Retain BIT | None |
| core.plugin_registry | configuration_version | int | No | int/setInt/getInt | catalogue revision ≥1 | Retain INT | None |
| core.PluginRun | RowsRead | bigint | No | PluginMetrics long/setLong | record count ≥0 | Retain BIGINT; test arithmetic overflow separately | None for DDL |
| core.PluginRun | RowsInserted | bigint | No | PluginMetrics long/setLong | record count ≥0 | Retain BIGINT; test arithmetic overflow separately | None for DDL |
| core.PluginRun | RowsUpdated | bigint | No | PluginMetrics long/setLong | record count ≥0 | Retain BIGINT; test arithmetic overflow separately | None for DDL |
| core.PluginRun | RowsSkipped | bigint | No | PluginMetrics long/setLong | record count ≥0 | Retain BIGINT; test arithmetic overflow separately | None for DDL |

### electricdemand

| Table | Column | Current SQL type | Nullable | Current Java / binding | Meaning / unit | Proposed action | Risk |
|---|---|---|---|---|---|---|---|
| electricdemand.Demand | SettlementPeriod | tinyint | No | Integer.parseInt; int/setInt | settlement ordinal 1–50 | Retain TINYINT and range validation | None |
| electricdemand.Demand | NationalDemandMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricdemand.Demand | TransmissionSystemDemandMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricdemand.Demand | EnglandWalesDemandMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricdemand.Demand | EmbeddedWindMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricdemand.Demand | EmbeddedSolarMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricdemand.Demand | PumpingMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |

### electricsupply

| Table | Column | Current SQL type | Nullable | Current Java / binding | Meaning / unit | Proposed action | Risk |
|---|---|---|---|---|---|---|---|
| electricsupply.GenerationMix | GasMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | CoalMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | NuclearMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | WindMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | EmbeddedWindMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | HydroMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | ImportsMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | BiomassMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | OtherMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | SolarMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | StorageMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | GenerationMW | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | MW; signed as supplied | Retain DECIMAL(18,3) provisionally; BigDecimal parse/model/setBigDecimal; exact fit check | High code/precision; no DDL initially |
| electricsupply.GenerationMix | CarbonIntensity | decimal(18,3) | Yes | NesoCsv Double → List<Double> → setDouble | carbon intensity; confirm source unit (candidate gCO2/kWh) | Retain DECIMAL(18,3) provisionally; BigDecimal; confirm source unit/scale | High code/precision; no DDL initially |

### octopus

| Table | Column | Current SQL type | Nullable | Current Java / binding | Meaning / unit | Proposed action | Risk |
|---|---|---|---|---|---|---|---|
| octopus.statement_file | statement_file_id | bigint | No | SQL-generated identity | file identifier | Retain BIGINT | None |
| octopus.statement_file | size_bytes | bigint | No | long/setLong | bytes ≥0 | Retain BIGINT | None |
| octopus.adjustment_file | adjustment_file_id | bigint | No | SQL-generated identity | file identifier | Retain BIGINT | None |
| octopus.adjustment_file | size_bytes | bigint | No | long/setLong | bytes ≥0 | Retain BIGINT | None |
| octopus.electric_data | start_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading kWh | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.electric_data | end_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading kWh | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.electric_data | energy_used_kwh | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | kWh; signed | Retain DECIMAL(18,6); validate exact fit | Medium validation |
| octopus.electric_data | unit_rate_p_kwh | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/kWh; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.electric_data | standing_charge_rate_p_day | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/day; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.electric_data | standing_charge_total_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.electric_data | total_cost_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.gas_data | start_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading; m³ per model, confirm meter units | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.gas_data | end_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading; m³ per model, confirm meter units | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.gas_data | consumption_m3 | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | m³; preserve signed corrections | Retain DECIMAL(18,6); validate exact fit | Medium validation |
| octopus.gas_data | energy_used_kwh | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | kWh; signed | Retain DECIMAL(18,6); validate exact fit | Medium validation |
| octopus.gas_data | unit_rate_p_kwh | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/kWh; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.gas_data | standing_charge_rate_p_day | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/day; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.gas_data | standing_charge_total_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.gas_data | total_cost_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.adjustment_electric_data | start_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading kWh | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.adjustment_electric_data | end_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading kWh | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.adjustment_electric_data | energy_used_kwh | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | kWh; signed | Retain DECIMAL(18,6); validate exact fit | Medium validation |
| octopus.adjustment_electric_data | unit_rate_p_kwh | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/kWh; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.adjustment_electric_data | standing_charge_rate_p_day | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/day; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.adjustment_electric_data | standing_charge_total_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.adjustment_electric_data | total_cost_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.adjustment_gas_data | start_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading; m³ per model, confirm meter units | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.adjustment_gas_data | end_reading_value | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | meter reading; m³ per model, confirm meter units | Retain DECIMAL(18,6); validate exact fit and nonnegative values | Medium validation; no DDL initially |
| octopus.adjustment_gas_data | consumption_m3 | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | m³; preserve signed corrections | Retain DECIMAL(18,6); validate exact fit | Medium validation |
| octopus.adjustment_gas_data | energy_used_kwh | decimal(18,6) | No | BigDecimal from PDF text/setBigDecimal | kWh; signed | Retain DECIMAL(18,6); validate exact fit | Medium validation |
| octopus.adjustment_gas_data | unit_rate_p_kwh | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/kWh; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.adjustment_gas_data | standing_charge_rate_p_day | decimal(12,6) | No | BigDecimal from PDF text/setBigDecimal | pence/day; ≥0 | Retain DECIMAL(12,6); validate exact fit; no 2 dp rule | Medium validation |
| octopus.adjustment_gas_data | standing_charge_total_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |
| octopus.adjustment_gas_data | total_cost_gbp | decimal(19,6) | No | BigDecimal from PDF text/setBigDecimal | GBP; signed corrections permitted by DDL | Retain DECIMAL(19,6); assess settled versus calculated amounts in 2.5 | High if narrowing; defer |

### ofgem

| Table | Column | Current SQL type | Nullable | Current Java / binding | Meaning / unit | Proposed action | Risk |
|---|---|---|---|---|---|---|---|
| ofgem.charge_restriction_region | display_order | smallint | No | SQL MERGE seed integer literals | display ordinal | Retain SMALLINT; seed values fit | None |
| ofgem.payment_method | display_order | smallint | No | SQL MERGE seed integer literals | display ordinal | Retain SMALLINT; seed values fit | None |
| ofgem.tariff_type | display_order | smallint | No | SQL MERGE seed integer literals | display ordinal | Retain SMALLINT; seed values fit | None |
| ofgem.consumption_basis | display_order | smallint | No | SQL MERGE seed integer literals | display ordinal | Retain SMALLINT; seed values fit | None |
| ofgem.price_cap_component | display_order | smallint | No | SQL MERGE seed integer literals | display ordinal | Retain SMALLINT; seed values fit | None |
| ofgem.charge_restriction_region | is_gb_average | bit | No | SQL seed literal | classification flag | Retain BIT | None |
| ofgem.tariff_type | is_derived | bit | No | SQL seed literal | classification flag | Retain BIT | None |
| ofgem.price_cap_period | price_cap_period_id | bigint | No | long/getLong/setLong; identity | period identifier | Retain BIGINT | None |
| ofgem.price_cap_period | source_column_reference | int | Yes | Integer/setInt or setNull(INTEGER) | positive workbook column reference | Retain INT and NULL | None |
| ofgem.price_cap_period | source_file_id | bigint | No | long/setLong | source file FK | Retain BIGINT | None |
| ofgem.price_cap_period | is_current | bit | No | SQL literal/filtered unique index | current period flag | Retain BIT | None |
| ofgem.price_cap_level | price_cap_period_id | bigint | No | long/setLong | period / ingestion FK | Retain BIGINT | None |
| ofgem.price_cap_level | ingestion_run_id | bigint | No | long/setLong | period / ingestion FK | Retain BIGINT | None |
| ofgem.price_cap_level | amount_gbp | decimal(19,6) | No | formatted Excel text → BigDecimal → setBigDecimal | annual cap GBP ≥0 | Retain DECIMAL(19,6); verify cell precision and exact fit | High source interpretation; no DDL initially |
| ofgem.price_cap_level | vat_included | bit | No | boolean/setBoolean | VAT flag | Retain BIT | None |
| ofgem.price_cap_component_value | price_cap_period_id | bigint | No | DDL only in reviewed repository; no component write path found | period / ingestion FK | Retain BIGINT; verify live consumers | Unknown live usage |
| ofgem.price_cap_component_value | ingestion_run_id | bigint | No | DDL only in reviewed repository; no component write path found | period / ingestion FK | Retain BIGINT; verify live consumers | Unknown live usage |
| ofgem.price_cap_component_value | amount_gbp | decimal(19,6) | Yes | DDL only in reviewed repository; no component write path found | GBP model component; nullable | Retain DECIMAL(19,6); preserve signed components and NULL | Unknown live usage |
| ofgem.price_cap_component_value | is_levelised | bit | No | SQL default 1; component write path not found | levelisation flag | Retain BIT | Unknown live usage |

### openmeteo

| Table | Column | Current SQL type | Nullable | Current Java / binding | Meaning / unit | Proposed action | Risk |
|---|---|---|---|---|---|---|---|
| openmeteo.Location | LocationId | bigint | No | long/getLong/setLong; identity | location identifier | Retain BIGINT | None |
| openmeteo.Location | Latitude | decimal(9,6) | No | configuration double/setDouble | decimal degrees; ±90 / ±180 respectively | Retain DECIMAL(9,6); explicit finite/range/scale conversion; consider BigDecimal config | Medium code; no DDL initially |
| openmeteo.Location | Longitude | decimal(9,6) | No | configuration double/setDouble | decimal degrees; ±90 / ±180 respectively | Retain DECIMAL(9,6); explicit finite/range/scale conversion; consider BigDecimal config | Medium code; no DDL initially |
| openmeteo.DailyWeather | LocationId | bigint | No | long/setLong | location FK | Retain BIGINT | None |
| openmeteo.DailyWeather | MinimumTemperatureC | decimal(6,2) | No | JSON List<Double> → double → setDouble into staging | degrees Celsius; signed | Retain DECIMAL(6,2); explicit finite and precision policy; prefer exact source decimals if required | High precision policy; no DDL initially |
| openmeteo.DailyWeather | MaximumTemperatureC | decimal(6,2) | No | JSON List<Double> → double → setDouble into staging | degrees Celsius; signed | Retain DECIMAL(6,2); explicit finite and precision policy; prefer exact source decimals if required | High precision policy; no DDL initially |
| openmeteo.DailyWeather | MeanTemperatureC | decimal(6,2) | No | JSON List<Double> → double → setDouble into staging | degrees Celsius; signed | Retain DECIMAL(6,2); explicit finite and precision policy; prefer exact source decimals if required | High precision policy; no DDL initially |
| openmeteo.DailyWeather | DaylightMinutes | smallint | No | JSON Double seconds → Math.round(seconds/60) → long/setLong | minutes 0–1440 | Retain SMALLINT; validate finite seconds and bounds before rounding; use int/setInt after checked conversion | Medium code; no DDL |
| openmeteo.DailyWeather | WeatherCode | smallint | No | JSON Integer → int/setInt | WMO code 0–999 per DDL | Retain SMALLINT; verify integral JSON and code bounds | Medium code; no DDL |

### Temporary staging (not counted in persistent inventory)

`OpenMeteoRepository` creates `#OpenMeteoDaily` with these numeric columns; all are NOT NULL:

| Column | Type | Java binding | Proposal |
|---|---|---|---|
| MinimumTemperatureC | decimal(6,2) | setDouble | Same exact-fit or explicitly approved rounding as target |
| MaximumTemperatureC | decimal(6,2) | setDouble | Same as target |
| MeanTemperatureC | decimal(6,2) | setDouble | Same as target |
| DaylightMinutes | smallint | setLong | Validate domain and use checked integer binding |
| WeatherCode | smallint | setInt | Validate domain and integral input |

### Deliberate non-numeric exceptions

- MPAN, MPRN, meter serial numbers, workbook cell references, plugin/dataset codes, schema version strings, SHA-256 hashes and UUIDs are identifiers. Preserve their representation and leading zeros.
- Application/plugin configuration property values are NVARCHAR(MAX) by design: the configuration catalogue owns typed validation and encryption. Do not replace the generic property storage with numeric columns.
- No repository DDL for the owner's DimDate or other manually maintained tables was found in the reviewed SQL tree. The live audit exposes additional numeric columns in application schemas for separate review; other schemas are not assessed.
- SQL temporal precision (date/time/datetime2), text encoding and collation are separate concerns. Keep `Latin1_General_CI_AS`.

## 4. Source-to-column mappings

**Demand:** SETTLEMENT_PERIOD → SettlementPeriod; ND → NationalDemandMW; TSD → TransmissionSystemDemandMW; ENGLAND_WALES_DEMAND → EnglandWalesDemandMW; EMBEDDED_WIND_GENERATION → EmbeddedWindMW; EMBEDDED_SOLAR_GENERATION → EmbeddedSolarMW; PUMP_STORAGE_PUMPING → PumpingMW. Existing header aliases remain in the transform. Preserve period 1–50 and signed measures.

**Supply:** GAS, COAL, NUCLEAR, WIND, WIND_EMB, HYDRO, IMPORTS, BIOMASS, OTHER, SOLAR, STORAGE, GENERATION, CARBON_INTENSITY map in that order to the 13 listed measure columns. The NESO generation resource describes power as MW and percentage fields as percent. The carbon intensity field is an emissions-per-kWh measure, not power; NESO generally reports gCO2/kWh, though the individual resource metadata unit entry is blank. No unit conversion is performed. See the ADR's P8-N02 evidence.

**OpenMeteo:** configured coordinates (not returned grid coordinates) populate Location. temperature_2m_min/max/mean map to respective Celsius columns. daylight_duration seconds becomes rounded whole minutes. weather_code maps to WeatherCode, not a count. Validate source null, non-finite, fractional code coercion and range. Keep staging type parity.

**Octopus:** both ledgers share the corresponding gas/electricity record adapters. Preserve PDF decimal tokens, meter reading units and signed adjustment amounts; rates remain pence, totals GBP. Both normal and adjustment table definitions require coordinated verification.

**Ofgem:** the levelised DTC sheet supplies annual GBP amounts with dimensional keys, source sheet/cell and VAT flag. The reviewed repository writes level rows; component tables exist in DDL but no matching component write path was found in the inspected persistence repository. Do not infer data availability from table existence.

## 5. Live verification and acceptance plan

### Owner-supplied live audit — 22 December 2026

The owner supplied the first result set in Results.csv (database OpenData, collation Latin1_General_CI_AS) and the headerless nine-column second result set in Columns.csv. The latter contains 104 data rows: 103 MATCH, zero DIFFERENT, zero MISSING and one UNLISTED. The comparison covers type, precision/scale where applicable, and nullability. Identity is reported but was not compared to an expected identity flag.

| Schema | Original expected | MATCH | UNLISTED |
|---|---:|---:|---:|
| core | 21 | 21 | 1 |
| electricdemand | 7 | 7 | 0 |
| electricsupply | 13 | 13 | 0 |
| octopus | 34 | 34 | 0 |
| ofgem | 19 | 19 | 0 |
| openmeteo | 9 | 9 | 0 |
| Total | 103 | 103 | 1 |

The sole UNLISTED row is core.ingestion_run.duration_ms, actual bigint, nullable, not identity. Both identical copies of 002-create-core-schema.sql already define it as a non-persisted computed column: CASE WHEN finished_at IS NULL THEN NULL ELSE DATEDIFF_BIG(MILLISECOND, started_at, finished_at) END. Its inferred type and nullability agree with the live output. The original manual inventory omitted the column because its DDL uses AS rather than an explicitly declared numeric type. This is an audit omission, not an unexpected database column or a reason for a migration. The corrected inventory and read-only SQL audit now include it (104 expected columns); a re-run should return 104 MATCH if the live metadata remains unchanged. This corrected result has not yet been executed on SQL Server. The supplied export does not establish the live computed expression or persistence flag; the corrected script includes an optional metadata result set for checking these against the DDL.

No numeric datatype/scale/nullability drift is identified by this audit in the six application schemas. Retain the existing database types and collation. The audit does not validate constraints, indexes, computed expressions, actual stored values, original source precision, or JDBC conversion behaviour. No schema migration is required to reconcile the supplied metadata.

The [read-only metadata audit](../../sql/diagnostics/adr-0075-numeric-schema-audit.sql) can be repeated in SSMS with sufficient metadata visibility. It reads no application records and makes no persistent changes. Source profiling and explicit precision policies remain outstanding; metadata cannot reveal precision already lost before persistence.

Implementation batches: P8-N01 shared numeric validation and exact JDBC binding (implemented, awaiting local acceptance); P8-N02 NESO exact decimal path (implemented, awaiting local verification); P8-N03 OpenMeteo precision/domain validation (implemented, awaiting local verification); P8-N04 Octopus exact-fit validation (accepted by owner); P8-N05 Ofgem workbook precision investigation and typed audit alignment (implemented, awaiting local verification); P8-N06 final database verification, documentation and regression testing. Findings N01–N08 above are not the same numbering as implementation batches. Do not apply schema migrations unless source profiling shows current types cannot represent required values. For any proposed widening/narrowing, document actual min/max, fractional scale, null/zero/signed counts, affected rows, indexes/FKs/views, fresh setup versus existing database upgrade, transaction/locking impact, verified backup and rollback. Use a disposable copy first. Never attempt to recover historic precision from rounded values without original sources.

Targeted tests already inspected: JdbcPreparedUpsertTest (currently asserts setDouble for nullable measures), NesoCsvTest and ElectricCsvIntegrationTest (Double expectations), ElectricDemandPipelineTest, OpenMeteoRepositoryTest, OfgemExcelIntegrationTest and OctopusStatementParserTest. Extend these and relevant provider tests for BigDecimal boundaries, scale 0/3/6, excess fractional digits, trailing zeros, signed values, NULL versus zero, NaN/infinity rejection, overflow and correct JDBC parameter types/order. Test actual SQL Server inserts and reads using getBigDecimal, preserving metrics, rollback and dry-run (no writes). Run reactor quality gates, Javadoc and end-to-end acceptance. No tests were executed for this documentation-only inventory.

## 6. Decisions awaiting owner approval

1. P8-N01 approved and implemented; review the shared helper contract and local test results. For provider batches, confirm how to handle actual source values exceeding existing precision rather than rejecting/rounding them silently.
2. Confirm source precision of NESO and OpenMeteo and whether Ofgem's displayed or raw cell value is authoritative.
3. Retain all reviewed SQL types until evidence supports a change; monetary display and any settled-amount policy remain section 2.5.
4. Live datatype/nullability evidence is reconciled. Approve code-only batches separately; authorise any future migration only if source profiling demonstrates a need.

P8-N01 and P8-N02 implementation evidence and test limitations are recorded in ADR-0075. The column rows retain the reviewed baseline Java mapping for traceability. After P8-N02, all 19 listed electricity decimal columns use NesoCsv BigDecimal → immutable nullable List<BigDecimal> → validated setBigDecimal/setNull(DECIMAL); existing DECIMAL(18,3) and MW units are unchanged. Three fractional MW digits allow kW resolution, not an assertion of source accuracy. Excess precision/scale fails before load, including dry run. Five API sample records fit; the complete historic CSV corpus and local SQL Server execution remain unverified. Remaining provider rows reflect the reviewed baseline.

### P8-N03 implementation reconciliation

The baseline OpenMeteo column and staging rows above are retained for traceability. P8-N03 now parses configured coordinates directly as BigDecimal at exact scale six, retains the configured (not response-grid) coordinates, and binds both location insert/update statements with setBigDecimal. Daily temperature JSON arrays and the domain record use BigDecimal at exact scale two, with minimum <= maximum, and staging uses setBigDecimal. Daylight JSON seconds are exact BigDecimal validated from 0 to 86400 and converted explicitly to nearest whole minutes using HALF_UP, with int/setInt; weather codes are parsed as BigDecimal then validated as exact integers 0–999 before int/setInt. Unknown integral weather codes in range preserve the existing fallback description. SQL types and staging DDL are unchanged. The strict scale choice may reveal historical input precision requiring a separately approved policy. See ADR-0075 P8-N03 for source units, verification results and outstanding acceptance gates.

### P8-N04 implementation reconciliation

The original column rows remain for traceability. All 30 persistent decimal columns across the ordinary and adjustment electricity/gas tables now use the shared ElectricityRecord/GasRecord exact-fit validation through BillingRecordValidation and DataValues. Existing DECIMAL(18,6) readings/quantities, DECIMAL(12,6) rates and DECIMAL(19,6) monetary totals remain unchanged, all required, at scale six without rounding. Readings and rates are non-negative; consumption and totals remain signed as permitted by DDL. Both shared adapters already use setBigDecimal, with unchanged SQL and transaction ownership. The parser now validates UK grouping, retains signed consumption/amounts and captures complete total charge tokens. No historical PDF corpus or live database values were profiled for this batch. The source grammar corrections and strict scale contract need local dry-run and real-load acceptance. See ADR-0075 P8-N04 for the test evidence and limitations.

### P8-N05 implementation reconciliation

The Ofgem column inventory retains baseline mappings for traceability. The OfgemPriceCapLevel amount now validates DECIMAL(19,6) and non-negative values before persistence; exact six-place storage and existing setBigDecimal binding remain. The workbook extractor retains its previous displayed-value policy, compares available unformatted numeric representations via the shared ExcelSheet.numericValue API, and logs differences or hidden numeric cells. It validates grouping and identifies invalid values by worksheet and cell. Underlying Excel/POI double values are diagnostic only; no claim of exact original formula precision. The actual Annex 9 binary was unavailable during this review, so authoritative source-value policy remains provisional pending representative real-workbook comparison and owner review. Dataset_id is now int/getInt/setInt; BIGINT extracted and loaded counts use long/setLong and executeLong. Component values and all SQL definitions remain unchanged. See ADR-0075 P8-N05 for acceptance limitations.
