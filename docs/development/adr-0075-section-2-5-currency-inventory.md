# ADR-0075 section 2.5 — P9-C01 currency and monetary inventory

- Review date: 22 December 2026.
- Reviewed baseline: `c7ef2d618560147f0655e5c9e1086b1a7687101f` on `feature/4.6.0-adr-0075-foundation`.
- Target version: 4.6.0.
- Status: source inventory and proposed design for owner review; no production implementation in this batch.
- Owner reported that the preceding work checks out and authorised the next task. Record section 2.4 acceptance for progression here; final ADR/register, user/developer guides, coding standards and generated documentation updates are deferred until sections 2.5 and 2.6 are complete, as requested. This does not replace evidence of a complete historical source corpus or fresh-install database test.

## 1. Scope and evidence

Reviewed the actual feature-branch ADR section 2.5, API foundation NumberFormatter and DataValues, API module exports, Core ExcelDataParser, the shared Octopus statement parser, billing models and validation, both JDBC upsert adapters and billing target enum, Ofgem workbook extraction, output column classifications, level model and validation, repository and the three provider SQL definitions. Reviewed relevant provider configuration types. Supplementary GitHub indexed searches for Currency, getCurrencyInstance, RoundingMode, currency_code and setBigDecimal were used to locate candidates, not as proof of absence across the feature branch: the index reflects the default branch and missed known feature-branch changes. No live SQL connection or real workbook/PDF corpus was used. The reconciled section 2.4 metadata export is prior evidence, not a new audit. No exchange-rate research or legal/accounting rounding policy determination is implied.

## 2. Monetary column inventory

The reviewed persistent schema contains 18 columns with monetary units, comprising eight rates and ten amounts, distributed across six tables. Physical energy quantities, meter readings, consumption, identifiers, VAT flags and counts are not monetary amounts. A count of columns is not a count of records.

| Table | Column(s) | Java mapping | SQL type | Unit and sign |
|---|---|---|---|---|
| octopus.electric_data | unit_rate_p_kwh, standing_charge_rate_p_day | ElectricityRecord.unitRatePKwh, standingChargeRatePDay | DECIMAL(12,6) NOT NULL | pence/kWh, pence/day; non-negative |
| octopus.electric_data | standing_charge_total_gbp, total_cost_gbp | ElectricityRecord.standingChargeTotalGbp, totalCostGbp | DECIMAL(19,6) NOT NULL | GBP; signed |
| octopus.gas_data | unit_rate_p_kwh, standing_charge_rate_p_day | GasRecord.unitRatePKwh, standingChargeRatePDay | DECIMAL(12,6) NOT NULL | pence/kWh, pence/day; non-negative |
| octopus.gas_data | standing_charge_total_gbp, total_cost_gbp | GasRecord.standingChargeTotalGbp, totalCostGbp | DECIMAL(19,6) NOT NULL | GBP; signed |
| octopus.adjustment_electric_data | unit_rate_p_kwh, standing_charge_rate_p_day | shared ElectricityRecord | DECIMAL(12,6) NOT NULL | pence/kWh, pence/day; non-negative |
| octopus.adjustment_electric_data | standing_charge_total_gbp, total_cost_gbp | shared ElectricityRecord | DECIMAL(19,6) NOT NULL | GBP; signed |
| octopus.adjustment_gas_data | unit_rate_p_kwh, standing_charge_rate_p_day | shared GasRecord | DECIMAL(12,6) NOT NULL | pence/kWh, pence/day; non-negative |
| octopus.adjustment_gas_data | standing_charge_total_gbp, total_cost_gbp | shared GasRecord | DECIMAL(19,6) NOT NULL | GBP; signed |
| ofgem.price_cap_level | amount_gbp | OfgemPriceCapLevel.amountGbp | DECIMAL(19,6) NOT NULL | GBP annual cap, non-negative |
| ofgem.price_cap_component_value | amount_gbp | no active writer identified in reviewed code | DECIMAL(19,6) NULL | GBP component; nullable, do not invent model or sign rule |

The reviewed DDL uses currency-specific field names and pence-based rate units, rather than per-row ISO currency codes. Retain existing definitions, precision and scale, sign rules and nullability. No MONEY, SMALLMONEY, approximate currency types, foreign-currency columns or exchange-rate persistence is introduced.

## 3. Current code paths

| Owner | Observed contract | Follow-up |
|---|---|---|
| API foundation DataValues | parseGroupedDecimal constructs BigDecimal from exact text; requirePrecisionAndScale enforces SQL fit without rounding | Reuse; keep provider symbols, missing tokens and currency-resolution rules outside numeric parser |
| API foundation NumberFormatter | formatInteger and formatDecimal; UK grouping; explicit scale/rounding overload for display only | Reuse formatDecimal rather than duplicate grouping |
| OctopusStatementParser | Unit Rate and Energy Used patterns capture p/kWh; standing rate p/day; standing and total charge tokens require pound sign; primary rate then fallback; parsed decimals directly | Preserve currency/unit and source context; check conflicting or unsupported explicit currency instead of allowing fallback to mask a conflict |
| ElectricityRecord and GasRecord | BigDecimal; shared BillingRecordValidation normalises six places; non-negative readings/rates; signed quantities and totals | Preserve models, validation and signed adjustments; do not force scale two |
| BillingRecordValidation | reading/quantity DECIMAL(18,6); rate DECIMAL(12,6); amount DECIMAL(19,6); shared DataValues | Remains provider-specific storage contract, not general currency policy |
| ElectricityRecordUpsertAdapter and GasRecordUpsertAdapter | setBigDecimal for every numeric field; both ordinary and adjustment target tables | No numeric conversion or schema change needed |
| OfgemPriceCapWorkbookExtractor | Reads 1a Levelised DTC, payment method, region, tariff, NIL/BENCHMARK, VAT status and cell address; displayed value accepted with optional pound sign; numeric comparison diagnostics; validates exact amount | GBP default justified by UK GBP dataset contract for bare amounts; explicit non-GBP or ambiguous currency must be rejected from GBP-only path; retain provisional displayed-value policy |
| Core ExcelDataParser | UK DataFormatter, formula evaluation/cached policy and optional diagnostic numeric BigDecimal.valueOf(double) | Does not recover exact original decimal formula precision; do not infer currency from numeric representation or host locale |
| OfgemPriceCapLevel | exact non-negative DECIMAL(19,6); source sheet/cell and VAT flag | Preserve annual cap amounts, not settled bill amounts; no rate derivation |
| OfgemPersistenceRepository | setBigDecimal amount, setBoolean VAT, existing lineage; no identified component writer | Retain schema and binding; do not add currency columns without multi-currency dataset design |
| Provider configurations | No reviewed configuration-level currency override | Avoid global default that can relabel explicit source currency |

Octopus parsing extracts billed amounts rather than recalculating them from consumption, rates and days. Preserve the existing interpretation of total charge including VAT documented in models; verify actual historical statements before making any tax-inclusive/exclusive arithmetic claim. Ofgem cap level is an annual benchmark or nil-consumption level classified by payment method/tariff/region/VAT, not a universal bill ceiling or a tariff in p/kWh. No monetary aggregation, FX conversion or independent VAT/settlement calculation was found in the reviewed ingestion paths. The inventory does not assert that every generated report or external SQL query has been inspected.

## 4. Findings and proposed decisions

| ID | Finding | Proposed action |
|---|---|---|
| C01 | No shared currency facility identified; numeric display already centralised | Introduce JDK-only Currency constants and resolution contract in API foundation |
| C02 | Currency implicit in provider dataset and field units; pound sign can be optional for Ofgem | Document invariant GBP on existing providers; accept absent currency only for verified fixed-currency contract, never global fallback |
| C03 | Currency symbols alone may be ambiguous; explicit source currency conflicts with GBP-only storage | Preserve explicit currency identity; reject conflicting/unsupported input for existing schemas with safe diagnostics; never relabel or convert silently |
| C04 | Minor-unit precision is not SQL storage precision or rate precision | Separate amount display from exact rate/unit display; preserve all six SQL fractional digits |
| C05 | Rounding has no approved universal monetary policy | Require explicit RoundingMode at presentation/calculation boundaries; consider HALF_EVEN only for fallback after owner approval; UNNECESSARY where exactness is required |
| C06 | Existing shared NumberFormatter already groups exact decimals | Dedicated CurrencyFormatter delegates numeric portion to NumberFormatter; no duplicate decimal formatting |
| C07 | Ofgem workbook precision remains provisional | Retain displayed-value contract and diagnostics until actual workbooks resolve source authority |
| C08 | No identified current multi-currency ETL or FX arithmetic requirement | No new SQL currency column, dependency, exchange-rate service or general Money arithmetic model in this batch; require future multi-currency design to associate ISO code with each amount or invariant dataset |

### Proposed foundation contract (not implemented)

Use java.util.Currency for extensible ISO currency identity. A small CurrencyConstants or Currencies utility may expose GBP, USD and EUR as Currency instances, not a closed enum limiting future currencies. Prefer explicit Currency arguments; no global mutable locale, currency or rounding state. Resolve source code and optional dataset default separately; absent code without an authorised default is an error. Reject conflicting source code/symbol and dataset currency before persistence. A future multi-currency dataset must preserve code and source/default provenance, and must not combine unlike currencies. Currency formatting does not perform exchange.

Use a dedicated CurrencyFormatter because currency identity, minor-unit metadata, symbol/code choice and display policy differ from pure number formatting. Candidate signatures (subject to P9-C02/C03 review):

```java
public static String formatAmount(
        BigDecimal amount, Currency currency, RoundingMode roundingMode);

public static String formatAmountWithCode(
        BigDecimal amount, Currency currency, RoundingMode roundingMode);
```

Use currency.getDefaultFractionDigits() for ordinary monetary display; GBP/USD/EUR have two, JPY zero, and KWD three. Reject negative/unknown fraction-digit metadata explicitly, not assume two. Use a deterministic UK grouping style and unambiguous labels: GBP £, USD US$, EUR €, other currencies prefer ISO code. Examples only: £1,234.50, -£25.50, US$1,234.50, €1,234.50, JPY 1,235, KWD 1,234.500. Display of amounts with excess digits depends on caller-selected rounding; show a minus before symbol/code for signed values. All output-only; BigDecimal input immutable, original scale/value unaffected. No use for SQL parameters or machine-readable serialisation.

Rates are not settled amounts: preserve 24.123456 p/kWh or 53.245678 p/day using existing exact NumberFormatter. If an explicit GBP unit conversion is required later, movePointLeft(2) maps pence to pounds without rounding (24.123456 p/kWh = 0.24123456 GBP/kWh). Do not convert existing fields or persist converted rate in a scale-six column by default. No generalised minor-unit conversion assumes every currency has two digits.

### Rounding policy decision for P9-C04

For illustrative GBP 12.345, HALF_EVEN produces 12.34 and HALF_UP 12.35 at scale two; for -12.345, -12.34 and -12.35 respectively. Neither is automatically the correct supplier or accounting policy. Keep source amounts and tariff precision unchanged. Distinguish display rounding from settled monetary computation, per-line versus aggregate rounding, tax treatment and explicit conversion. Preserve original amounts and source provenance; use UNNECESSARY to fail when exact display is required, and require explicit approval before choosing a default for computation. No source recalculation or implicit rounding introduced.

## 5. Delivery plan

| Batch | Scope | Acceptance |
|---|---|---|
| P9-C01 | This source and storage inventory | Owner reviews findings and proposed design |
| P9-C02 | JDK currency constants and currency resolution | GBP/USD/EUR plus other supported ISO codes; authorised default only; conflicts/ambiguity rejected; no dependencies |
| P9-C03 | Shared CurrencyFormatter | Explicit currency/rounding, UK grouping, symbol/code policy, signed/zero amounts and trailing zeros; delegate NumberFormatter |
| P9-C04 | Monetary precision and rounding decisions | Owner agrees use cases, exact and explicit rounding boundaries; no storage reduction or historic rewriting |
| P9-C05 | Integrate Ofgem and shared Octopus paths where justified | Fixed GBP contract, preserve explicit source identity/units and diagnostics; no display formatting in persistence; regression fixtures |
| P9-C06 | Consolidated code and test review | Maven verify and dry-run checks locally; code Javadoc; defer final documentation/release pass until section 2.6 |

Proposed acceptance tests: explicit source/default/absent/conflicting codes, unsupported codes and unknown minor-unit metadata; GBP/USD/EUR, JPY/KWD; negative, zero and large exact amounts; signed credits; ties with explicit HALF_EVEN/HALF_UP/UNNECESSARY; no implicit conversions, locale independence, concurrency, unmodified input and storage scale; six-place rate precision, exact pence conversion, source £ tokens and bare GBP amounts, explicit non-GBP and contradictory metadata; Ofgem workbook display versus underlying numeric comparison; JDBC setBigDecimal preserving source unit and sign; dry-run and real-load comparisons. Historical source precision, actual Ofgem workbook authority, and live database regression tests from section 2.4 remain release acceptance items.

## 6. Boundaries

P9-C01 is review-only. No Java code, tests, database, dependencies, configuration, POM, main or final documentation changed. This focused development inventory is the review deliverable, not the deferred final documentation update. Owner approval requested for P9-C02 and the proposed direction; no new global rounding or currency-default policy is authorised by this inventory.
