# ADR-0075: Shared constants, formatting and foundation utility enhancements

- Status: Accepted; functional implementation accepted; P11 documentation and release acceptance in progress
- Date: 2026-12-20
- Decision owners: OpenData maintainers
- Project: OpenData
- Implementation: Owner authorised 22 December 2026; start with section 2.7, then proceed through sections 2.1–2.6 in order
- Target version: 4.6.0
- Related decisions: ADR-0065 (generic utilities), ADR-0069 (centralised metadata, defaults and constants), ADR-0071 (module simplification and generic framework services), ADR-0003 (java.util.logging), ADR-0041 (contextual JUL)

## 1. Context

OpenData has four Maven modules: `opendata-api`, `opendata-core`, `opendata-plugins` and `opendata-launcher`. The former common module is no longer part of the reactor. The exported, JDK-only `com.towermarsh.opendata.foundation` package in API is the appropriate home for generally reusable duration utilities.

The existing `HttpTimeoutProperty` enum defines a connection default of 30 seconds and a request default of three minutes using `Duration.ofSeconds(30)` and `Duration.ofMinutes(3)`. Similar fixed values may occur elsewhere. A shared immutable duration constant can express these intervals without duplicating definitions. A `static final Duration` is not a Java compile-time constant; declaring it in a separate utility class also avoids enum initialisation/forward-reference problems.

Java supplies ISO-8601 duration parsing and rendering via `Duration.parse()` and `Duration.toString()`, but no standard pattern-based formatter for elapsed durations equivalent to `DateTimeFormatter`. OpenData already has a JDK-only `DurationFormatter.formatElapsed(Duration)` that renders non-negative elapsed times as total hours, minutes and seconds.

This record remains open for further related foundation improvements. The owner authorised phased implementation on 22 December 2026, beginning with section 2.7.

## 2. Proposed decision

### 2.1 Shared duration constants

Introduce a final, non-instantiable `DurationConstants` utility class in `com.towermarsh.opendata.foundation` within `opendata-api`. Expose immutable `public static final Duration` values with descriptive names, for example:

| Candidate constant | Value |
|---|---|
| ONE_MILLISECOND | 1 ms |
| ONE_HUNDRED_MILLISECONDS | 100 ms |
| FIVE_HUNDRED_MILLISECONDS | 500 ms |
| ONE_SECOND | 1 s |
| FIVE_SECONDS | 5 s |
| TEN_SECONDS | 10 s |
| FIFTEEN_SECONDS | 15 s |
| THIRTY_SECONDS | 30 s |
| ONE_MINUTE | 1 min |
| TWO_MINUTES | 2 min |
| THREE_MINUTES | 3 min |
| FIVE_MINUTES | 5 min |
| TEN_MINUTES | 10 min |
| FIFTEEN_MINUTES | 15 min |
| THIRTY_MINUTES | 30 min |
| ONE_HOUR | 1 h |
| ONE_DAY | 24 h |
| ONE_WEEK | 7 x 24 h |

The list is illustrative, not a requirement to introduce unused constants. Inventory actual fixed intervals across all modules before choosing the initial set. Reuse `Duration.ZERO`. Preserve dynamic duration construction and semantically named business defaults, which may refer to the shared values. A duration day or week is a fixed elapsed interval, not a calendar period.

For example, `HttpTimeoutProperty.CONNECT_TIMEOUT` may use `THIRTY_SECONDS` and `REQUEST_TIMEOUT` may use `THREE_MINUTES` via explicit static imports. Preserve existing timeout defaults, canonical keys, legacy keys, precedence, parsing, validation and configuration overrides. Do not conflate identical numeric values that have independent business meanings or require coupled future changes.

#### Section 2.1 implementation — 22 December 2026

The owner accepted the section 2.7 changes for progression and requested that all remaining work take place on `feature/4.6.0-adr-0075-foundation`, branched from main at `00d1ba19d685d5cc397c8ab859b901fd76199c70`. Section 2.7's previously documented runtime/bridge verification remains a release gate unless evidence is supplied.

Implemented in `ae35801f009187b4027777611d11e4598d4f5a28`: the JDK-only API `DurationConstants` class with six initial constants found in production call sites.

| Constant | Fixed value | Migrated consumer |
|---|---|---|
| ONE_SECOND | PT1S | HttpRetryPolicy default initial delay |
| TWENTY_SECONDS | PT20S | HttpDownloadOptions default connection timeout |
| THIRTY_SECONDS | PT30S | HttpTimeoutProperty, HttpRetryPolicy delay cap, JsoupHtmlLinkDiscoverer |
| ONE_MINUTE | PT1M | OpenMeteoConfiguration request default |
| TWO_MINUTES | PT2M | OfgemConfiguration request default |
| THREE_MINUTES | PT3M | HttpTimeoutProperty request default |

The source search covered Duration factory calls for seconds, minutes, milliseconds, hours, days and nanoseconds in the indexed Java source. Dynamic configuration conversions, legacy timeout keys, numeric configuration defaults, provider override semantics, retry bounds and jitter logic were deliberately preserved. Test literals remain independent expected values. No unused candidate constants or new dependencies were introduced. Foundation package Javadoc and module-owned DurationConstantsTest were added/updated. All changed Java files have version 4.6.0; existing since tags are retained.

Static diff review confirms the six production consumer changes preserve their previous fixed values. Maven reactor verification, Checkstyle, SpotBugs, Javadoc generation and runtime acceptance are not executed in this environment (JDK 21, no Maven; project compiler release 24). Section 2.1 source implementation was completed for owner review. On 22 December 2026 the owner reported fixing Checkstyle long lines (commit `a753d1afddb0bf1b411fcb4f8f70a2f8ddfbd4fa`), confirmed the changes looked good and authorised progression to section 2.2. The corrections are retained. No database or configuration changes.

### 2.2 Duration formatting

Extend the existing `DurationFormatter`; do not create a competing formatter. Retain the existing public `formatElapsed(Duration)` contract (including its non-negative input constraint, null handling and total-hours output) and delegate internally only if equivalent behaviour is demonstrated.

Evaluate a `DurationFormat` enum of predefined formats and an overload such as `DurationFormatter.format(duration, DurationFormat.HH_MM_SS)`. Candidate formats, illustrated for 27 hours, 15 minutes and 30 seconds:

| Format | Example output |
|---|---|
| ISO_8601 | PT27H15M30S |
| HH_MM_SS | 27:15:30 |
| HH_MM_SS_SSS | 27:15:30.000 |
| DD_HH_MM_SS | 01:03:15:30 |
| COMPACT | 1d 3h 15m 30s |
| SHORT | 1 day, 3 hrs, 15 mins, 30 secs |
| LONG | 1 day, 3 hours, 15 minutes, 30 seconds |
| TOTAL_SECONDS | 98130 |
| TOTAL_MILLISECONDS | 98130000 |

Use native ISO-8601 methods for machine-readable configuration; display formats must not silently replace persisted formats. Specify total versus component units, zero padding, truncation or rounding, negative durations, null behaviour, overflow, locale, pluralisation and fractional precision before implementing the new public API. Human-readable examples above are illustrative; final display conventions require review. Preserve existing logging and display behaviour unless a change is specifically approved.

Evaluate a pattern-based API inspired by `DateTimeFormatter`, e.g. `DurationFormatter.ofPattern("HH:mm:ss.SSS").format(duration)`. This is optional and not yet an accepted requirement. If selected, define supported tokens, total versus remainder hours, literal quoting, invalid patterns, precision, immutability and thread safety explicitly. Do not misuse local date/time types to represent an elapsed interval.

#### Section 2.2 implementation — 22 December 2026

Implemented in `2b02fcfec4b80e4643d29aedc047f3883c01b79d` on the existing feature branch. Added the public `DurationFormat` enum and extended `DurationFormatter` with `format(Duration, DurationFormat)`. All nine formats in the table above are supported. No competing formatter, dependencies, module-descriptor changes, persisted format changes or existing caller migrations were introduced.

The new overload uses the following explicit contracts:

- Non-negative elapsed durations only; negative values produce IllegalArgumentException and null arguments produce NullPointerException. Signed machine-readable durations may continue to use native Duration methods directly.
- ISO_8601 delegates to Duration.toString and preserves nanosecond precision. All other formats truncate towards zero (never round up); millisecond styles retain three fractional digits where displayed, and whole-second styles omit fractions.
- HH_MM_SS and HH_MM_SS_SSS use total hours without a 24-hour wrap. DD_HH_MM_SS uses total days and component hours. Numeric fields are padded to their stated minimum width, never truncated to that width.
- New presentation uses explicit Locale.UK / ASCII digits with fixed separators and English unit names, independent of the JVM default. Word styles omit zero components, handle singular/plural, and show 0s, 0 secs or 0 seconds for zero/sub-second durations.
- TOTAL_SECONDS and TOTAL_MILLISECONDS return ungrouped decimal strings. Total milliseconds use BigInteger arithmetic to avoid overflow across the full positive Duration range.
- All formatting is stateless and thread-safe. The legacy formatElapsed method is unchanged, including its existing JVM-default locale behaviour, null/negative rejection and total-hours output. Existing logs and GUI callers therefore retain their output. The optional custom pattern API is deferred: the predefined styles satisfy the current scope without a new parser.

Foundation package Javadoc and DurationFormatterTest were updated. The new JUnit cases cover all nine styles, zero/sub-second values, fractional precision, day boundaries, singular/plural forms, maximum positive Duration, null/negative handling and a non-UK default locale. All four Java files use version 4.6.0; existing since tags remain unchanged. A static line-length scan found no lines exceeding the configured 140-character limit in these files.

Focused verification: compiled the exact committed DurationFormat and DurationFormatter source blobs with JDK 21 and javac -Xlint:all (no diagnostics), then executed a standalone smoke harness with 49 passing assertions. Blob hashes were compared with GitHub to verify source identity. This is not a Maven reactor or JUnit run: JDK 24+ and Maven are unavailable in the execution environment. The full configured Maven, Checkstyle, SpotBugs, Javadoc and runtime checks remain local acceptance requirements. Section 2.2 source implementation was completed for owner validation. The owner accepted the changes and reformatted new code in commit `9f7cd2178b3eeb8e10f2eca5bf88e560e390db5e`, which is retained as the base for section 2.3.

### 2.3 Standard numeric presentation

Introduce or consolidate a JDK-only, thread-safe numeric formatting utility in the existing exported `com.towermarsh.opendata.foundation` package in `opendata-api` (candidate name: `NumberFormatter`, aligned with `DurationFormatter`; confirm naming and existing functionality during inventory). All consuming modules should share its conventions for human-readable logs, CLI, GUI and reports.

The electric-demand execution on 21 December 2026 exposed inconsistent record counts: transform, load and finalise messages reported `298032`, whereas the coordinator and GUI gateway reported `298,032`. Review all plugins and framework stages, not just this example.

Use explicit UK presentation conventions (comma thousands grouping, decimal point, groups of three digits), independent of the JVM default locale. Use JDK `NumberFormat`, `DecimalFormat` or explicit-locale formatting without sharing mutable formatter instances unsafely between concurrent plugin threads. Accept at least integral Java `int` and `long` (a long overload can serve both), and exact decimal values via `BigDecimal`. Evaluate floating-point overloads for genuinely approximate measurements. Define explicit scale/precision, trailing-zero, rounding, null and non-finite policies; never silently truncate fractional data. Candidate decimal modes include variable fractional digits and explicitly fixed fractional digits, with limits determined by domain and use case. Display rounding must not alter the stored or calculated value.

| Semantic type | Input | Example display |
|---|---|---|
| Integer count | 298032 | 298,032 |
| Signed count | -1234567 | -1,234,567 |
| Decimal, variable scale | 12345.0 | 12,345 |
| Decimal, variable scale | 12345.6789 | 12,345.6789 |
| Decimal, fixed scale 2 | 12345 | 12,345.00 |
| Monetary amount, GBP | 12345.6 | £12,345.60 |
| Monetary amount, USD | 12345.6 | USD 12,345.60 |
| Monetary amount, EUR | 12345.6 | €12,345.60 |

Examples are proposed display conventions, not database representations. Do not apply thousands grouping to identifiers, years, port numbers, version components, codes, machine-readable configuration, raw source files, SQL parameters, JSON numbers or machine-readable exports. Keep any structured numeric log fields numeric; review compatibility of consumers of existing text logs. Formatting is a presentation boundary, not an ETL transformation.

#### Section 2.3 implementation — 22 December 2026

Introduced `NumberFormatter` and `NumberFormatterTest` in the exported API foundation package. The utility is JDK-only, stateless and thread-safe. The chosen public contracts are:

- `formatInteger(long)`: comma grouping in threes, ASCII digits and a minus sign, for the full signed long range (including int arguments).
- `formatDecimal(BigDecimal)`: exact plain decimal, no rounding, no exponential notation and insignificant trailing fractional zeros removed.
- `formatDecimal(BigDecimal, int, RoundingMode)`: explicit non-negative display scale and caller-selected rounding; trailing zeros preserved. Null arguments rejected, negative scales rejected and rounding prohibited by UNNECESSARY raises ArithmeticException. A rounded zero is displayed without a negative sign.
- UK separators and grouping are independent of the JVM formatting locale. Decimal values retain their original precision; the displayed result is a string only. Very large requested scales require corresponding output memory; callers select sensible domain-specific scales.
- No floating-point overload is introduced: approximate measurements require an explicit conversion decision by the caller (e.g. BigDecimal.valueOf for a finite double), and non-finite inputs are not representable as BigDecimal. Currency conventions and any global monetary rounding policy remain section 2.5 decisions.

Migrated identified numeric presentation boundaries in JDBC upsert diagnostics (including dry runs), the coordinator and summary, CLI/GUI selection and execution summaries, GUI configuration counts, wizard, SQL connection pool diagnostics, download byte counts, discovery link counts and retry diagnostics. Migrated electric-demand, electric-supply, NESO, Octopus, Octopus adjustment, Ofgem and OpenMeteo numeric diagnostics. Existing lazy logging, identifiers, SQL/JDBC values, configuration keys, source formats, calculations and persisted types are preserved. Preformatted string arguments avoid JUL MessageFormat reformatting numeric counts using the JVM default locale. Example: electric-demand transform, load, finalise and execution summaries now use 298,032 for the same record count.

Inventory was based on indexed production source searches for existing numeric formatter usage, printf patterns, count and metrics expressions, followed by inspection of actual feature-branch files. No claim of exhaustive coverage of every possible future diagnostic or runtime output is made; full runtime acceptance remains necessary. No new dependencies, module descriptors, database changes or currency formatting are introduced.

Verification: the exact committed NumberFormatter.java blob (24fe8d707b4c63c1b4047adb2d62dc5fc3ae6fbb) was compiled with JDK 21 javac -Xlint:all; Javadoc was generated using -Xdoclint:all without diagnostics. A standalone smoke harness passed 1,071 assertions covering integer extrema, exact and fixed decimals, explicit rounding, null/invalid input, UK/German/Arabic default formatting locales, JUL-style MessageFormat substitution and 500 concurrent formatting iterations. Module-owned JUnit tests cover the same principal contracts. This is focused utility verification only, not a Maven reactor build or live plugin run. The full Maven, Checkstyle, SpotBugs, Javadoc and end-to-end checks remain for the owner's configured environment. Section 2.3 source implementation was accepted by the owner on 22 December 2026, authorising the section 2.4 review.

### 2.4 Numeric datatypes and SQL Server schema consistency

Database records are outside the scope of presentation formatting. However, the scope explicitly includes a review of numeric datatype suitability and consistency across source interpretation, typed extraction/transformation, Java models, JDBC bindings, SQL Server storage and downstream retrieval. Select types by the meaning, range, precision, scale and units of the field, not by whether an individual input happens to contain a decimal point. An integral-looking observation in a fractional measurement column remains a decimal or floating-point value. SQL Server `REAL` is an approximate floating-point type, not a generic term for all real numbers.

| Data category | Java representation | SQL Server representation (candidate) |
|---|---|---|
| Whole-number values and counts | int/Integer, long/Long | INT or BIGINT; smaller integer types where justified |
| Exact fractional quantities, percentages or rates | BigDecimal | DECIMAL(p,s) / NUMERIC(p,s) |
| Approximate scientific or statistical measurements | float/Float or double/Double | REAL or FLOAT(53), only when approximation is appropriate |
| Settled monetary amounts | BigDecimal | DECIMAL(19,2) as a candidate for GBP/USD/EUR; validate range |
| Higher-precision monetary rates, unit prices or intermediate results | BigDecimal | DECIMAL(p,s) with domain-specific scale, e.g. DECIMAL(19,6) |
| Currency identifier, where required | java.util.Currency or validated ISO 4217 code | CHAR(3) or equivalent constrained code |

Do not impose a single precision or scale across all plugins. Document units, allowed ranges, precision, scale, nullability, source accuracy and rounding rules for each numeric column. Avoid text storage of genuine numeric quantities, binary floating point for exact financial values, and new use of MONEY/SMALLMONEY in preference to explicitly scaled DECIMAL. Retain identifiers as identifiers, including leading zeros where meaningful. Use typed JDBC bindings (e.g. setInt, setLong and setBigDecimal) and corresponding reads; preserve NULL distinctly from zero. Reject or explicitly handle overflow, unexpected fractions, invalid numeric input and precision loss; never silently truncate or round source data during ingestion.

Inventory existing DDL, schema setup/migration resources, models, parsers, loaders, JDBC bindings, constraints, views and tests. Produce a column-level report with current type, proposed type, rationale, source/unit, compatibility and migration risk. Existing exact or approximate types may remain where justified. Any migration requires approval and a plan for existing values, precision/range checks, dependent objects, backups/rollback, fresh setup and upgrade testing; no schema change is authorised by this proposal.

#### Section 2.4 static review — 22 December 2026

The owner accepted section 2.3 and authorised progression. The [column-level inventory](../development/adr-0075-section-2-4-numeric-datatype-inventory.md) documents 104 numeric and BIT columns across 25 permanent tables (including one computed duration column), five staging columns, source/model/binding mappings and migration risks. The [read-only metadata audit](../../sql/diagnostics/adr-0075-numeric-schema-audit.sql) compares the live installation with the reviewed DDL. The owner supplied the original audit exports; the corrected inventory reconciles them as described below.

Principal findings: NESO and OpenMeteo use binary floating point for exact SQL decimals; the generic nullable decimal binder always calls setDouble. Octopus and Ofgem already use BigDecimal but require review of exact-fit validation and, for Ofgem, formatted workbook cell precision. Ofgem ID and audit-count JDBC widths can be aligned. Retain current numeric SQL types provisionally, preserve six-decimal monetary storage, and validate source precision before approving any changes. No schema, Java, configuration, dependency or stored data changes in this review. Section 2.4 remains open for owner approval of proposed code-only changes, live checks, tests and any separately authorised migrations.

#### Section 2.4 live metadata reconciliation — 22 December 2026

The owner supplied Results.csv and Columns.csv from the read-only SQL audit. Database OpenData and collation Latin1_General_CI_AS were confirmed. The second result set contains 104 rows: all 103 originally expected columns MATCH, no DIFFERENT or MISSING rows, and one UNLISTED row (core.ingestion_run.duration_ms, nullable BIGINT, not identity). Both repository core-schema scripts already define this column using DATEDIFF_BIG(MILLISECOND, started_at, finished_at), returning NULL until finished_at is present. It was omitted from the initial inventory because it is a computed column without an explicit datatype declaration. Its type/nullability match the exported metadata; the live expression and persistence flag were not examined by the original audit.

The inventory and diagnostic script now include 104 expected columns, and the script adds a separate optional computed-column metadata check. The revised script has not been executed against SQL Server. No database migration is required by the supplied metadata. Retain the existing SQL datatypes, precision/scale and default collation. Source precision profiling, Java exact decimal/typed JDBC changes and tests remain outstanding. The owner has supplied verification evidence, not yet explicit approval of the proposed code implementation batches. No production source, setup DDL, dependencies or configuration changes were made.

#### P8-N01 — Shared numeric validation and exact JDBC decimal bindings

Owner authorised P8-N01 on 22 December 2026. Source implementation committed in `9173bf2667964f204ba13ecfc54b499b9470c447` on the existing feature branch. Extend the existing API foundation DataValues class rather than introduce a competing NumericValidation utility. Added inclusive long range validation (existing int method delegates without changing its contract), finite-double validation (existing double range validation delegates), SQL Server decimal definition validation (precision 1–38, scale 0–precision) and requirePrecisionAndScale(BigDecimal, int, int, String). Exact fitting returns a BigDecimal at the destination scale, accepts signed values and insignificant trailing zeros, rejects null, excess integral width and non-zero discarded fractional digits with contextual IllegalArgumentException. No rounding policy or domain-specific sign restriction is imposed. Integral width is checked using long arithmetic before scaling; extreme exponents are rejected without attempting enormous decimal expansion. Zero is handled explicitly.

JdbcUpsertExecutor now exposes bindNullableExactDecimals(PreparedStatement, int, List<? extends BigDecimal>, int, int). It validates the destination definition, one-based parameter positions and all non-null values before invoking any JDBC setter, then uses setBigDecimal or setNull(Types.DECIMAL) at consecutive positions. It preserves zero distinctly from NULL, destination scale and original numeric value. JDBC failures propagate; the caller still owns statement and transaction lifecycle. Existing bindNullableDecimals retains setDouble for non-BigDecimal Number inputs for compatibility with current electricity consumers, but now preserves BigDecimal inputs directly using setBigDecimal. This legacy method lacks destination precision/scale validation; new exact SQL decimal callers must use the validated method or equivalent explicit single-value validation. No provider callers have been migrated in this batch.

Added module-owned DataValuesNumericTest and JdbcExactDecimalBindingTest (four and five test methods respectively, using JDK PreparedStatement proxies, no new dependencies). Updated API foundation and database package Javadoc. Changed/new Java types and package documents use version 4.6.0, existing since tags are unchanged (unchanged nested Parser interface retains its own metadata). Static diff review found no added lines violating the configured 140-character limit. A standalone JDK 21 smoke harness of the changed method bodies (not the complete module sources) compiled with javac -Xlint:all and passed 10,017 assertions: 10,000 deterministic generated decimal cases compared against BigDecimal.setScale(UNNECESSARY) and precision checking (642 accepted, 9,358 rejected), plus boundaries, extreme exponents, nulls, finite/range checks, exact JDBC setter sequence, validation before binding, legacy compatibility and JDBC exception propagation. This does not establish a complete Java 24/Maven build, JUnit execution, SpotBugs, Checkstyle, Javadoc or SQL Server integration result. Local Maven verification is required.

P8-N01 source implementation complete; owner authorised progression to P8-N02, with local verification still outstanding unless separately evidenced. P8-N02 will address NESO CSV decimal parsing, nullable BigDecimal models, typed binding, source precision and tests; do not activate strict validation of real provider data until representative source tokens and over-scale handling are reviewed. Existing DDL, database values, POM version, configuration, dependencies and main remain unchanged. Sections 2.5–2.6 and ADR-0077 remain outside this batch.

#### P8-N02 — Electric Demand and Supply exact decimal conversion — 22 December 2026

Owner authorised progression from P8-N01 to P8-N02. This authorisation does not establish that the earlier local Maven tests were executed. Implemented in commits `587f3345aa23b381ba561d0f0c49db3bed48a26f` and `f3fbc9599be280f7c0cab57c5762ae722a66114a` on the existing feature branch.

**Units and source evidence.** The owner raised the distinction between GW and MW. The [NESO 2025 historic demand metadata](https://www.neso.energy/data-portal/historic-demand-data/historic_demand_data_2025) documents power measures in MW, with national demand and other selected measures described as integers. The [historic GB generation mix metadata](https://www.neso.energy/data-portal/historic-generation-mix/historic_gb_generation_mix) describes the dataset's power and percentage fields as MW and percent respectively; the selected generation fields are numeric, and CarbonIntensity is a separate emissions-per-kWh measure, not MW or GW. Individual generation field unit entries are blank, so preserve the existing MW interpretation from the resource description and SQL column names. NESO describes carbon intensity in grams of CO2 per kWh in its [general carbon intensity explanation](https://www.neso.energy/energy-101/net-zero-explained/what-carbon-intensity); the specific dataset's mass-unit entry is blank. No carbon unit conversion is introduced.

A small [DataStore sample](https://api.neso.energy/api/3/action/datastore_search?resource_id=f93d1835-75bc-43e5-84ad-12472b180a98&limit=5) checked on 22 December 2026 contained five May 2026 generation observations, whose 13 selected numeric fields fit DECIMAL(18,3), including total generation examples of 30,302 and 32,878 MW. This is only a small API sample, not a profile of the 2009–2025 historical CSV files or evidence that every historic token has at most three fractional digits. Source power values stay in MW without multiplying or dividing: 21.043 GW equals 21,043 MW; 21,043.125 MW equals 21,043,125 kW. Three decimal places in MW permit kW resolution without asserting that measurements are accurate to that resolution. GW conversion belongs in a reporting boundary if required. No MWh/energy conversion is performed.

**Implementation.** NesoCsv.number returns nullable BigDecimal constructed directly from the source token. Preserve header alias priority, trimmed blanks, case-insensitive NULL, valid comma grouping, scientific notation and signed values. Reject malformed grouping rather than stripping arbitrary commas; reject NaN, infinity and non-decimal Java floating-point syntax. DemandRecord and GenerationMixRecord now hold unmodifiable nullable List<BigDecimal> measures. Shared provider utility NesoMeasures centralises precision 18, scale 3 and exact-fit validation using DataValues. Normalise scale only when no significant digit is lost. Preserve six demand and thirteen supply measures in their existing order, date/period/timestamp semantics, signed values, NULL versus zero, source resource order, transaction boundaries, and dry-run no-write semantics. Both loaders use bindNullableExactDecimals at their existing parameter offsets, with no change to SQL keys or statements. Transform-time validation covers dry runs too. Invalid values cause an explicit transform failure (source file and record context from Core CSV service; measure ordinal for range/scale errors) before loading; no silent rounding or substitution. Existing parser maps before date filtering, so an invalid out-of-window row can also fail a resource. This fail-closed choice must be checked on the full historic dataset before acceptance; investigate source contract or propose a separate approved scale/rounding decision if valid source values exceed storage precision.

**Verification.** Sixteen Java files changed, including five package descriptors and three test classes. New/updated tests cover real CSV transformations, exact fractional and signed values, nullable values, rejection of excess scale, immutable record validation, both loaders' insert/update JDBC parameters and keys, and dry-run isolation. Static comparison confirms no existing @since tags removed and no added lines exceeding the configured 140-character limit (subject to configured exclusions); changed Java classes and package documents use 4.6.0. Compiled the four exact GitHub source blobs (NesoCsv, NesoMeasures, DemandRecord, GenerationMixRecord) with JDK 21 javac -Xlint:all using isolated copies of the required DataRow and DataValues methods. Their Git blob hashes were checked before compilation. Standalone smoke harness passed 1,037 assertions, including 1,000 generated signed decimal round trips, exact boundaries, missing values, grouping/exponents, immutable copies and rejection of invalid precision/scale. The initial harness assertion for grouped scientific notation expected a different BigDecimal scale; corrected the expected value to match the documented source-scale preservation (no production change). This is not a complete module compilation, Maven/JUnit run, actual JDBC driver or SQL Server integration test. Full historical source profiling, dry runs, reactor verification and live persistence comparison remain open. No schema, configuration, dependencies or main changes; no previously stored values rewritten. P8-N02 implemented for owner validation; owner subsequently authorised P8-N03.

#### P8-N03 — OpenMeteo numeric consistency — 22 December 2026

Owner authorised progression to P8-N03; previous local build and full historical electricity verification are not implied by that authorisation. Implemented on the existing feature branch in `5b702a0a3a64adc61a2eaffea3bb0431ad6b55b8` and `9d53bd24c5cbaa39255d3c0438b63d3a27dcd3f4`.

The [Open-Meteo Historical Weather API documentation](https://open-meteo.com/en/docs/historical-weather-api), reviewed 22 December 2026, identifies daily temperature, daylight duration in seconds and numeric WMO weather interpretation codes. The existing OpenData query uses the Celsius default. The full historical response corpus has not been profiled for fractional precision. No conversion between temperature units is introduced.

| Data | Implemented Java contract | Existing SQL contract |
|---|---|---|
| Configured latitude and longitude | Parse original property text directly to BigDecimal; exact six-place scale; latitude -90 to 90, longitude -180 to 180; plain decimal HTTP query text | DECIMAL(9,6), setBigDecimal on location insert/update |
| API response grid coordinates | BigDecimal, not substituted for the configured location | Not persisted |
| Daily min/max/mean Celsius temperatures | Typed JSON List<BigDecimal>, exact two-place scale; minimum must not exceed maximum | DECIMAL(6,2), setBigDecimal in staging |
| Daylight duration | Source BigDecimal seconds, 0–86400 inclusive; divide by 60 with scale 0 and HALF_UP; intValueExact | SMALLINT 0–1440, setInt |
| Weather code | Source BigDecimal (prevent fractional truncation by default Jackson integer coercion); exact integer 0–999 | SMALLINT, setInt |
| Location identity | Unchanged long | BIGINT |

New provider-owned OpenMeteoNumbers delegates exact decimal fitting to DataValues and centralises geographic, daylight and weather constraints. Both OpenMeteoConfiguration and DailyWeatherRecord use the same coordinate validation. Strict exact fitting is the conservative choice pending full source profiling: extra significant fractional digits fail rather than round; insignificant trailing zeros may be removed, and missing digits padded. Coordinates with more than six significant fractional digits now fail configuration validation instead of being implicitly rounded at persistence. Daily temperatures with more than two significant fractional digits fail transformation, including dry runs. Invalid or non-finite JSON numerics cannot become valid BigDecimal observations; existing immutable list copying rejects null elements and the parallel-array validator retains length checks. Numeric JSON strings may still be coerced by the existing Jackson defaults; this batch does not introduce a global mapper change or strict JSON token-type policy. Response grid coordinates are not subject to the configured location storage-scale requirement and remain unused for persistence. Unknown but integral weather codes in the database range retain the existing Unknown description. No broader physical temperature constraints or mean-temperature order rule is introduced beyond the existing SQL minimum/maximum constraint.

Daylight rounding intentionally retains the previous nearest-minute definition, explicitly rounding a half-minute upwards for nonnegative seconds, without binary floating-point conversion or accidental conversion of NaN to zero. This is a domain conversion, not a general decimal or currency rounding policy. The 0–86400 limit corresponds to the existing SQL maximum of 1440 minutes. Existing date-window behaviour, staged persistence, transaction locks, keys, audit, dry-run behaviour and database constraints remain unchanged. Provider record constructor/accessor types have changed; indexed source references and known module test callers were reviewed and fixtures migrated. No new dependencies or shared Jackson configuration changes.

Verification: eighteen Java files changed (ten production files including three package descriptors, eight test files). Existing tests updated for exact typed properties, request URI coordinates, actual Core JSON transformation, model bounds and JDBC parameter types; new OpenMeteoNumbersTest covers coordinates, temperatures, daylight rounding and weather codes. Static comparison found no existing @since removed; modified/new Java types and package descriptors use @version 4.6.0. No new lines exceeding 140 characters outside configured exclusions were found by static scan. The exact committed OpenMeteoNumbers.java blob `d61c7f376d68b76df71048b5f59b3eebe806b2cf` was copied into a standalone JDK 21 harness, Git blob hash checked, and compiled with isolated copies of the required DataValues methods using javac -Xlint:all. The harness passed 87,423 assertions (all 86,401 whole-second daylight inputs, all 1,000 integral weather codes, and 22 additional decimal, fractional and invalid-input checks). This is focused helper verification, not full module compilation, execution of the added JUnit tests, actual JDBC-driver testing or live SQL Server verification. JDK 21 and no Maven in the execution environment; full local reactor, Checkstyle, SpotBugs, Javadoc, historical weather precision profiling and dry-run/real-load comparisons remain acceptance gates.

No schema, configuration property definitions, Maven dependencies, stored records or main changes. P8-N03 source implementation complete; the owner subsequently confirmed the build corrections and authorised P8-N04.

#### P8-N02 SpotBugs follow-up — 22 December 2026

The owner's Maven build reported two EI_EXPOSE_REP findings in DemandRecord.values() and GenerationMixRecord.values(). Constructor validation already creates a private unmodifiable list through NesoMeasures; the generated record accessor returns that field directly and SpotBugs cannot establish the helper's defensive-copy contract. Both records now explicitly return an unmodifiable fresh ArrayList snapshot. This preserves nullable BigDecimal elements (List.copyOf rejects null elements), order, scale and existing public signatures. No suppression or exclusion was introduced. ElectricDecimalPersistenceTest now checks independent immutable snapshots, source-list mutation and missing values for both models. The small per-access copy is a deliberate trade-off for clear defensive ownership and static analysis, with lists containing only six or thirteen measures. No database, dependency, configuration or main changes. The owner subsequently reported all good and authorised P8-N04; the two findings are accepted as resolved for progression.

#### P8-N04 — Octopus and Octopus Adjustment exact decimal validation — 22 December 2026

The owner confirmed the preceding corrections were satisfactory and authorised progression. The two electricity EI_EXPOSE_REP findings are accepted as resolved by the owner's report; this does not establish complete historical source profiling or database end-to-end verification. P8-N04 is implemented on the existing feature branch in commits `9d35ea029d40c6d14aa7f1b6386fcf1a43d12578`, `4ae38c4033d94c681d462f5a18b87e2c752afe54`, `d1e8c53c0b4ec376c4b81b8725e89a1319da5aeb` and `8518b7331c6d7540705024b2bca3fb5c2ad6073d`.

Both ordinary and adjustment table definitions were checked. They have identical numeric precision, scale, nullability and reading/rate sign constraints. Their existing shared immutable ElectricityRecord and GasRecord types and existing setBigDecimal adapters are retained; no new public validation class or duplicate provider implementation is necessary. Extend the existing package-private BillingRecordValidation with named precision/scale constants and four field-specific methods delegating to DataValues.requirePrecisionAndScale.

| Field group | Existing SQL type | Implemented contract |
|---|---|---|
| Opening and closing meter readings | DECIMAL(18,6) NOT NULL | Exact, non-negative |
| Energy used in kWh and gas consumption in m3 | DECIMAL(18,6) NOT NULL | Exact, signed |
| Unit rate in pence/kWh and standing charge rate in pence/day | DECIMAL(12,6) NOT NULL | Exact, non-negative |
| Standing charge total and total cost in GBP | DECIMAL(19,6) NOT NULL | Exact, signed |

The two record constructors validate every required numeric field before persistence or a successful dry-run result. Normalise to exactly six fractional digits; accept extra insignificant trailing zeros, reject fractional loss and integral overflow with field-specific diagnostics, retain NullPointerException for null required decimals, and reject negative readings/rates as the existing DDL does. Signed quantities and monetary adjustments are preserved, with no additional meter-reading ordering constraint on values. Zero is valid. No implicit rounding, currency conversion, tariff unit conversion, monetary two-decimal rule or changes to stored data. BigDecimal scale-sensitive equality now follows the normalised storage scale; parser test expectations updated accordingly. Corrected stale Javadoc referring to numeric record fields as strings. Both shared JDBC adapters already bind exact BigDecimal values in the correct existing SQL positions; their production code and transaction management are unchanged.

Parser review identified a related data-loss risk: the previous amount patterns could match only the prefix of a comma-grouped charge, and section extraction retained an arbitrary 30-character tail after the total label. The shared OctopusStatementParser now captures complete digit/comma/decimal sequences, validates UK thousands grouping before removing separators, supports signed gas consumption and signed standing/total charge amounts (minus immediately before or after the pound sign), and captures the entire total token following its label instead of a fixed-length tail. Monetary tokens require a whitespace or end-of-text boundary, so attached malformed suffixes are not silently accepted. Missing/malformed required amounts fail; no new fallback to zero. Existing sign restrictions on meter readings/rates, date parsing, statement identification and other PDF grammar remain unchanged. This is a targeted numeric parsing correction, not a comprehensive rewrite or proof that every historical PDF layout is supported. Historic PDF fixtures and actual adjustments must be exercised locally.

Verification: seven Java files changed (five production files including the model package descriptor, two test files). Existing parser tests updated and new regression cases added for grouped readings and charges, signed electricity/gas adjustments, invalid grouping, excess scale and section boundaries. New OctopusDecimalContractTest checks all 15 model decimal fields (seven electricity, eight gas) for scale, precision and required null handling, negative reading/rate rejection, signed corrections, and all insert/update decimal parameter positions in both table families. Static comparison found no existing @since removed or added lines exceeding 140 characters; new/changed Java files use version 4.6.0. Exact committed BillingRecordValidation source blob `c7031f1c797d49f93cc0eedf2518a3fe7315cd59` was copied and hash-verified, compiled with JDK 21 javac -Xlint:all against isolated copies of the required DataValues methods, and passed 10,027 focused assertions (10,000 deterministic generated decimal cases against independent BigDecimal.setScale(UNNECESSARY)/precision/sign checks plus 27 boundary and text-validation assertions). This is isolated helper verification only. The new parser/model/JDBC JUnit tests, full reactor, Checkstyle, SpotBugs, Javadoc and actual PDF/SQL Server runtime checks have not been executed here; Maven is unavailable and installed JDK 21 is below the project's release 24 requirement. Validate ordinary and adjustment statements, including historical signed and grouped values, in the local environment before acceptance.

P8-N04 source implementation accepted by the owner, who authorised P8-N05; P8-N06 remains final verification. No DDL, configuration, dependencies, POM version, previously stored records or main changes. Currency presentation and monetary policy remain section 2.5 decisions.

#### P8-N05 — Ofgem workbook precision and JDBC consistency — 22 December 2026

The owner explicitly confirmed P8-N04 was valid and correct and authorised P8-N05. Source, regression tests and package documentation implemented in `90626dbe6fdcbc2704d3d41f4b275b5ecca02f78`, `633a99909f38e01258f0636af9719cabde21a16a` and `3a0ee3ae03037bafed09ab5c2786cf35c217891f`.

**Source precision decision and limitation.** Ofgem's [published price-cap levels page](https://www.ofgem.gov.uk/energy-regulation/domestic-and-non-domestic/energy-pricing-rules/energy-price-cap/energy-price-cap-default-tariff-levels), checked on 22 December 2026, lists the final levelised cap rates model (Annex 9), including the January–March 2027 and October–December 2026 releases. The workbook binary could not be retrieved in this environment (web XLSX access failed and container network resolution was unavailable). No claim is made that the published display or underlying calculated value has been proven legally or analytically authoritative. To preserve compatibility, retain the existing displayed-value extraction policy provisionally, with the existing formula-evaluation policy, until representative actual workbooks and the owner confirm the desired precision. Do not silently substitute unformatted values, impose a new rounding rule or claim that extra digits are meaningful. Example fixture: numeric formula 1234.567891 displayed as GBP 1,234.57 is stored as 1234.570000, whereas an unrounded six-place display is retained in full.

**Shared Excel service.** Add a JDK-only default ExcelSheet.numericValue(int, int) returning Optional<BigDecimal>. The default is empty for text-only adapters to preserve source compatibility. Core's PoiSheet implementation returns the unformatted numeric cell representation, evaluates formulas when requested and uses cached numeric formula results otherwise, and does not coerce text, Boolean, blank, error or non-finite cells. BigDecimal.valueOf represents POI's double result, not an exact reconstruction of original XLSX decimal tokens or an arbitrary-precision formula calculation. Existing formatted text and other Excel parser contracts remain unchanged. Ofgem compares available numeric values to its chosen displayed amount with compareTo, reports the count of detected differences or hidden numeric cells at INFO and individual addresses and values at FINE. Blank or dash displays remain omitted; a displayed numeric zero remains a valid observation. Empty diagnostic optionals mean no comparable numeric value is available, not proof of equality. Actual workbook comparison results remain to be supplied by local execution. A zero detected count alone does not establish source precision or formula correctness.

**Amount validation.** OfgemPriceCapLevel validates required non-negative annual GBP amounts using DataValues.requirePrecisionAndScale with the existing DECIMAL(19,6). Accept only exact values, normalise insignificant zeroes to six fractional places, and reject integral overflow, excess significant fractional digits and negative amounts. Existing required-value null rejection is preserved. The extractor validates UK grouping rather than removing arbitrary commas, accepts an optional leading pound sign and reports invalid amounts with the original worksheet and cell address. It uses the same model validation for contextual errors; the record constructor continues enforcing its own invariant. No unit conversion or currency rounding is introduced. The component-value table has no identified write path and is unchanged. The optional source column reference remains the existing validated positive Integer mapping.

**JDBC consistency.** OfgemPersistenceRepository now reads dataset_id with getInt and binds it with setInt, matching INT. Ingestion-run, source-file and period identities remain long/getLong/setLong. Cumulative inserted rows use JdbcBatchExecutor.executeLong; completeRun accepts long extracted/loaded counts and uses setLong for both BIGINT audit columns. Existing setBigDecimal amount binding, source lineage, SQL statements, transaction and batch ownership are retained. The rows_rejected literal remains zero under the existing all-or-nothing policy.

**Verification and acceptance.** Four updated test classes: ExcelDataParserTest (formatted versus numeric, evaluated and cached formula results, zero, missing and nonnumeric values), OfgemExcelIntegrationTest (synthetic workbook, displayed and underlying differences, source cell lineage, zero/dash semantics, exact six-place amount, malformed grouping, scale and precision errors), OfgemModelTest (exact model boundaries), and OfgemPersistenceRepositoryTest (INT dataset retrieval/binding, BIGINT audit counts, exact decimal binding, existing transaction lifecycle). Five relevant package-info files updated; fourteen Java files changed in total. Static Git comparison confirmed no removed existing since tags and no added lines over 140 characters. Changed Java source and package documents use version 4.6.0. Tests were added but not executed here: no Maven installation and JDK 21 is below release 24. No actual Annex 9 workbook, POI test run, full reactor, Checkstyle, SpotBugs, Javadoc or SQL Server integration result is claimed. Run local Maven verification and Ofgem dry-run on representative workbooks, inspect INFO/FINE diagnostics, and review the source-authority decision before any change from display to underlying numeric values. No previously stored values rewritten, no DDL, dependencies, configuration or main changes.

P8-N05 source implementation complete for owner validation. P8-N06 final verification and documentation is next; workbook source precision/authority remains an explicit acceptance item. Sections 2.5 and 2.6 remain pending.

### 2.5 Currency and monetary precision

Use GBP as the default currency for monetary values only when the source does not specify a currency and the dataset contract permits that assumption; an explicit source currency always takes precedence. Record/document the default and preserve currency provenance. Ambiguous sources for which the default cannot be justified must be flagged rather than silently relabelled. Initially support GBP, USD and EUR and design for other ISO 4217 currencies using `java.util.Currency` instead of a closed hard-coded set.

- Display ordinary GBP, USD and EUR monetary amounts with two decimal places, including trailing zeros. Use explicit UK numeric grouping and unambiguous symbols or ISO codes (especially USD versus other dollar currencies); use a currency code where clarity requires it.
- Use the currency's defined minor-unit digits as a default for other supported currencies, not an unconditional two-decimal rule. Handle unknown/unsupported minor-unit metadata explicitly.
- Distinguish settled amounts (e.g. bill totals, credits and payments) from tariffs, standing charges, prices per kWh, exchange rates and intermediate calculations. Preserve source precision and unit (including pence versus pounds) for rates; convert units only under an explicit documented contract. Two-decimal presentation or storage must not destroy higher precision where needed.
- Use `BigDecimal` for exact monetary arithmetic, parsed from exact decimal text rather than binary floating point. Specify rounding mode and the stage at which rounding occurs according to source, contractual or applicable accounting rules. Evaluate HALF_EVEN as a fallback only where no governing rule applies; obtain approval of the final policy.
- Preserve original currency; formatting is not exchange-rate conversion. Do not sum unlike currencies without a separate, approved conversion policy. For multi-currency data store or otherwise unambiguously associate the ISO currency code with the amount; a dataset-level fixed currency is acceptable when documented and invariant.

Evaluate currency methods in the shared numeric formatter or a dedicated `CurrencyFormatter` if separation is justified. Keep domain-specific conversion, calculation and persistence logic with its proper owner; do not add SQL dependencies to API foundation.

### 2.6 Unicode text, character encodings and database text types

Adopt Unicode as the logical text repertoire and UTF-8 as the default encoding for OpenData-owned text files, source code, documentation, log files and text exports, subject to any explicit external format or interoperability contract. Java String is already Unicode text with UTF-16 code-unit semantics; a charset applies at the byte/text boundary, not to an in-memory String. Do not round-trip strings through UTF-8 merely to make them Unicode.

#### Source acquisition and decoding

- Preserve original downloaded bytes and existing source provenance. Decode using the correct source charset before transforming text; do not assume that every internet resource is UTF-8. Retain accents, diacritics, non-Latin scripts, supplementary characters, punctuation, mathematical symbols and currency symbols.
- Resolve charset using format-specific requirements, applicable HTTP Content-Type charset, byte-order mark (BOM), in-document encoding declarations (e.g. XML/HTML), and documented provider/plugin overrides. Define precedence and conflicts per format; reject or explicitly diagnose contradictory/unsupported declarations. JSON received over the internet normally uses UTF-8; allow native format parsers to handle binary Excel/PDF and their internal encodings rather than transcoding the file as plain text.
- Use explicit UTF-8 for sources without a declared charset where the source contract permits. Allow configurable, documented legacy encodings such as Windows-1252, ISO-8859-1, UTF-16LE/BE, Windows-1250 and other supported JDK charsets as required. Do not silently guess or use the host default; charset detection is heuristic and cannot reliably distinguish every legacy encoding. Review any detection/fallback need before introducing a dependency.
- Use explicit Charset/StandardCharsets and strict CharsetDecoder/CharsetEncoder error handling (CodingErrorAction.REPORT) where the application owns decoding/encoding. Do not silently replace or discard malformed/unmappable data. Record the effective charset, its provenance, conflicts and safe diagnostic context; follow the established ETL failure/quarantine policy. Avoid logging sensitive raw payloads. Handle BOMs at the appropriate format boundary, without stripping a legitimate embedded U+FEFF.
- Review streaming readers, HTTP clients, CSV, JSON, XML, HTML, PDF/Excel text extraction, configuration read/write contracts, logs, CSV export and Windows console interoperability. Keep binary payloads untouched; preserve format-specific contracts, including Java Properties byte-stream versus Reader behaviour. Prefer UTF-8 without BOM for owned text unless a consumer requires one. Large files must not require full-file buffering just for charset handling.

#### Unicode normalisation and text utilities

Evaluate a JDK-only shared text/charset utility in the existing API foundation package, reusing existing methods where suitable. Keep HTTP, parser, configuration and database policy in the appropriate owning module. Use java.text.Normalizer NFC only for explicitly approved canonical comparison or normalised fields; preserve the original source text and identifiers where fidelity matters. For example, a precomposed é and e followed by combining acute accent are canonically equivalent. Do not globally remove accents, transliterate, apply compatibility normalisation (NFKC), change case, collapse whitespace or strip control characters. Define field-specific rules and reject unsafe or invalid input as appropriate; consider code points and grapheme boundaries when measuring/truncating text, not only String.length(). Normalisation, character encoding, collation and presentation are separate concerns.

#### SQL Server Unicode storage

**Owner decision (21 December 2026): retain the existing database default collation `Latin1_General_CI_AS`.** This is the established UK-oriented database setup, with case-insensitive and accent-sensitive comparisons. Preserve it for existing databases and fresh installations. No database-wide collation migration, including a migration to a `_UTF8` or `_SC` default, is in scope. UTF-8 remains the default for OpenData-owned text files and interchange; external encoding is independent of SQL Server collation. Any exceptional column-level collation proposal requires separate explicit owner approval, supported by a demonstrated need and compatibility tests.

Inventory all text columns, Java/JDBC mappings, DDL, indexes, constraints and collation settings. Prefer NVARCHAR(n) for variable-length multilingual text and NCHAR(n) for fixed-length Unicode text where appropriate, under the existing collation by default. The retained legacy collation is not supplementary-character-aware: full supplementary-character storage, retrieval and SQL comparison/string-function semantics must not be assumed. Test and document its limitations; if full supplementary-character support is required, propose a separately approved column-specific solution without changing the database default. Existing VARCHAR/CHAR may remain for deliberately restricted ASCII/code fields. SQL Server 2019+ also supports Unicode VARCHAR/CHAR with a compatible _UTF8 collation; consider this only as a separately approved column-specific exception, not as the default storage approach. Confirm deployed SQL Server versions, current database and column collations, storage/index costs and query compatibility before choosing. NVARCHAR lengths are UTF-16 code units (byte-pairs); UTF-8 VARCHAR lengths are bytes, not guaranteed character counts. Size columns from real source requirements and worst-case encoding lengths. Use Unicode-safe JDBC bindings (e.g. setNString/getNString for national character columns where appropriate), matching SQL parameter types and N-prefixed Unicode SQL literals when literals are unavoidable; prefer prepared statements.

Review case/accent sensitivity and sorting separately from encoding; an accent-insensitive collation can consider café and cafe equal without removing the accent from the stored value. Select comparison rules according to field semantics, and assess uniqueness, joins, keys, indexes and potential collisions before any change. Do not change the database default collation. Any exceptional column-level collation or datatype conversion requires approval, lossless round-trip checks, a migration/rollback plan and both fresh-install and upgrade tests. Flag previously corrupted text for investigation; UTF-8 conversion cannot reliably restore already lost characters.

Acceptance tests include UTF-8 multilingual text (accented Latin, Welsh, Greek, CJK, supplementary characters and combining marks), Windows-1252 vs ISO-8859-1 (including euro/smart quotes), UTF-16 endianness/BOM, UTF-8 BOM, malformed and conflicting declarations, explicit overrides, streaming boundaries, NFC equivalence without raw-source mutation, SQL/JDBC round trips, length/overflow, collation-sensitive comparisons (including case-insensitive and accent-sensitive equality), verification of the unchanged database default on fresh setup and upgrade, GUI/CLI/log/export rendering and locale/platform independence. Use controlled fixtures and verify preservation of original bytes. No implementation or schema migration is authorised by this addition.

References: [Java Charset](https://docs.oracle.com/en/java/javase/26/docs/api/java.base/java/nio/charset/Charset.html), [CharsetDecoder](https://docs.oracle.com/en/java/javase/26/docs/api/java.base/java/nio/charset/CharsetDecoder.html), [Normalizer](https://docs.oracle.com/en/java/javase/26/docs/api/java.base/java/text/Normalizer.html), [SQL Server collation and Unicode support](https://learn.microsoft.com/en-us/sql/relational-databases/collations/collation-and-unicode-support).

### 2.7 Consistent JUL logger declarations and invocation conventions

The owner identified inconsistent logger field names (LOG, LOGGER and other variations) and logging invocation styles during source review on 21 December 2026. Standardise application-owned logging across all four modules, including plugin, GUI, CLI, launcher and relevant test code. Continue to use java.util.logging (JUL) under ADR-0003 and preserve the contextual logging requirements of ADR-0041. This is a coding-convention improvement, not a replacement of the logging infrastructure.

#### Logger declaration, visibility and inheritance

Use the following normal convention in extensible classes that need logging, including abstract base classes:

```java
/**
 * Logger for this class.
 */
protected static final Logger LOGGER =
        Logger.getLogger(ClassName.class.getName());
```

Use the actual declaring class literal and fully qualified class name returned by Class.getName(). Standardise field names to LOGGER; place declarations with static constants near the beginning of the class and complete Javadoc. Prefer the owner's convention of making a logger available in classes where logging is appropriate, including new classes, but avoid unused fields, unnecessary dependencies/JPMS changes and artificial log messages. Use private static final LOGGER for final classes, non-extensible utility classes, enums and records where needed; avoid logger declarations in interfaces and simple data-only classes. Document any legitimate exceptions (including injected loggers, test fixtures, and third-party interoperability).

Subclasses should normally reuse an accessible inherited LOGGER when the inherited logger category is appropriate. Static logger fields are not polymorphic: an inherited field retains the declaring superclass's logger name. Where a concrete class needs its own category for diagnostics, filtering or attribution, retain or introduce a class-specific LOGGER and document deliberate field hiding where applicable. Do not change logger categories indiscriminately or eliminate class-level attribution. Review compatibility with existing protected/public fields and consumers before renaming or changing visibility. Do not replace JUL loggers with a global logger or custom wrapper solely for naming consistency.

#### Standard logging calls

Use LOGGER.log(Level.<LEVEL>, message, parameters) as the ordinary invocation convention, with JUL's indexed MessageFormat placeholders {0}, {1}, etc., not SLF4J-style braces or printf placeholders:

```java
LOGGER.log(Level.INFO, "Plugin execution started");

LOGGER.log(Level.INFO, "Executing plugin {0}", pluginId);

LOGGER.log(Level.INFO,
        "Transform: files={0}, records={1}",
        new Object[] {formattedFiles, formattedRecords});

LOGGER.log(Level.SEVERE, "Plugin execution failed", exception);
```

Review convenience calls (info, warning, severe, fine, finer, finest, config), eager string concatenation and String.format calls and migrate appropriate cases to LOGGER.log. Preserve the existing severity, exception propagation, message meaning and timing. Use the single-parameter overload for one non-Throwable argument and the Object[] overload for multiple parameters; handle array-valued single arguments and ambiguous null explicitly. Preserve the Throwable overload and the thrown object/stack trace rather than treating exceptions as substitution parameters. JUL has no ordinary log overload that accepts both a parameter array and a Throwable; when both are essential, use a suitable lazy message supplier plus Throwable or an appropriately constructed LogRecord, preserving source, contextual metadata and exception handling. Do not drop the throwable just to conform to one call shape.

Use lazy Supplier<String> overloads or isLoggable guards when preparation is expensive; do not eagerly evaluate expensive expressions, including formatting where significant, at disabled levels. Account for JUL MessageFormat apostrophe quoting (literal apostrophes in parameterised templates generally require doubling), indexed placeholders and resource bundles. Do not mechanically replace calls without checking rendered messages. Supply preformatted strings using the approved numeric/currency/duration utilities for values requiring deterministic UK presentation; raw numeric MessageFormat arguments may use the default locale. Keep machine-readable fields typed where applicable. Avoid logging secrets, credentials, sensitive payloads and personal data; preserve existing redaction and contextual logging policy.

#### Third-party logging bridges

JUL is the sole application logging backend. Audit runtime and test dependency trees and packaged/classpath/module-path execution for Log4j API, Commons Logging (JCL), SLF4J and other logging APIs. Retain the existing centrally managed `org.apache.logging.log4j:log4j-to-jul` bridge (Core production, Plugins tests); confirm provider discovery and JUL delivery. Commons Logging 1.4.0 already supports JUL and can delegate via Log4j API; verify the actual selected route rather than adding redundant adapters. If a future dependency requires SLF4J, select the compatible `slf4j-jdk14` provider only after checking dependency versions and conflicting providers; do not add it speculatively. Assess legacy Log4j 1.x or other APIs only when present. Never install JUL-to-Log4j or JUL-to-SLF4J reverse bridges alongside the corresponding inbound route; avoid independent backends, multiple providers and circular routing. Keep bridges at the runtime assembly/owning module boundary and versions centrally managed. Test third-party events reaching JUL exactly once, preserving severity, category, exceptions and contextual output where applicable; root handlers receive external categories, whereas the existing scoped GUI application handler does not automatically receive external categories. Review any change to GUI routing separately to avoid unrelated external events or duplicates. Confirm dependency audit, actual Maven test runtime and packaged runtime; no claim of successful runtime verification until executed.

#### Inventory, compatibility and verification

Review all Java source and tests for JUL logger declarations, aliases, inheritance/hiding, category names, level selection, invocation overloads, placeholder syntax, eager construction, exception handling and unused fields. Inventory System.out/System.err and printStackTrace usage; distinguish legitimate CLI user output, launcher/bootstrap fallback and test diagnostics from application logging. Review existing custom handlers and formatters (including ContextualLogFormatter) to confirm parameterised records are rendered via Formatter.formatMessage or equivalent correctly, exceptions and stack traces are preserved, UTF-8 output and numeric presentation are consistent, and thread/plugin/run identifiers, levels, timestamps, rotation and routing are unchanged except for separately approved enhancements. Do not alter third-party code or bridge dependencies merely to enforce naming.

Update coding/developer guidance and class/field/method/package Javadoc as appropriate. Evaluate a lightweight existing-quality-gate-compatible convention check (e.g. source/AST-based check) with documented exceptions; no new dependency or enforcement mechanism is approved yet. Acceptance includes single/multiple/zero arguments, apostrophes, literal braces, null and arrays, disabled-level lazy evaluation, correct logger categories for inherited/class-specific loggers, preserved throwable stack traces, UK grouped numeric messages under different default locales, concurrent plugin context, console/file/GUI output and existing CLI behaviour. Run full reactor tests and SpotBugs; no new unused-field, visibility, or logging-related findings. Implementation was authorised on 22 December 2026; complete section 2.7 and its verification before proceeding to other sections.

### 2.8 Additional foundation improvements

Reserved for additional proposals from the project owner. Each proposed addition should state its purpose, existing code affected, intended ownership, compatibility constraints and acceptance criteria. Review overlap with existing decisions rather than creating duplicate utilities. Unrelated changes require a separate decision where appropriate.

## 3. Consequences

### Positive

- Consistent, readable definitions and formatting of elapsed intervals.
- Reuse of the existing exported foundation package without resurrecting the Common module.
- Reduced duplication and a common basis for future formatting and utility improvements.
- Consistent numeric output and clearer numeric, currency and unit contracts across ingestion and persistence.
- Reduced risk of monetary precision loss and ambiguity about currency.
- Preservation of multilingual source data and predictable text interchange across providers and modules.
- Consistent LOGGER declarations and JUL invocation style, with preserved diagnostic context and exception information.
- Existing public contracts and configuration representations remain stable.

### Negative or limiting

- A public utility API creates an ongoing compatibility and documentation obligation.
- A custom pattern formatter introduces additional complexity and edge cases; justify it against simpler predefined formats.
- Over-centralisation can obscure business intent or couple independent defaults.
- Existing log consumers and database schemas may require compatibility review; datatype changes can involve migration and precision/range risks.
- Source charset detection can be ambiguous; collation/type changes can alter equality, sorting, index size and uniqueness. Legacy encoding exceptions require explicit review.
- Logger inheritance and field renames can affect categories or compatibility; MessageFormat conversion can affect rendered messages and exception handling if done mechanically.
- The changes are not yet implemented or tested; the actual inventory and API design remain open.

## 4. Alternatives considered

- Keep inline duration factory calls: valid for isolated or dynamic values, but less helpful for repeatedly used standard intervals.
- Define enum-local constants in nested holder classes: avoids the initialisation issue but does not provide framework-wide reuse.
- Use `DateTimeFormatter` and local date/time objects: unsuitable for elapsed time that can exceed 24 hours.
- Use Apache Commons Lang `DurationFormatUtils`: evaluate only if needed; its millisecond-based interface and an additional API production dependency conflict with the current JDK-only foundation boundary. No dependency addition is authorised.
- Retain only predefined formatting options: a viable simpler alternative to a pattern language, to be decided during design review.
- Ad hoc numeric format strings or JVM-default locale: avoid as a framework-wide policy because output can diverge by call site or environment.
- Format data before persistence or use one numeric SQL type for all values: rejected in principle because storage must reflect semantics, precision and range, not display conventions.

## 5. Implementation notes

Implementation authorised on 22 December 2026 for 4.6.0. First implement section 2.7 across the reactor; after its completion work through sections 2.1–2.6 in order. Apply these phases to each batch as appropriate:

| Phase | Work |
|---|---|
| 1 | Inventory fixed durations, existing constants, formatters and call sites across all four modules, including tests; inventory numeric presentation call sites and existing numeric/currency utilities, SQL columns and Java/JDBC mappings; inventory charset boundaries, text utilities, text columns and collations; inventory logger fields, inheritance, categories, call styles, custom formatters and logging exceptions; review overlaps and ownership. |
| 2 | Finalise the constant names, formatter contracts and optional pattern API; finalise numeric/currency formats, precision and rounding policies and submit the column-level datatype report and any migration proposals; agree charset resolution, Unicode normalisation, text types and compatibility policies within the fixed database collation constraint; agree logger visibility/inheritance exceptions, call-site migration and convention verification; obtain approval of the design and target version. |
| 3 | Implement shared constants and approved duration, numeric, currency and text/charset formatter extensions/utilities in API; retain compatibility. |
| 4 | Migrate appropriate production call sites, preserving configuration, timeout and retry semantics, and remove only verified redundant definitions. Standardise logger declarations and invocations with preserved category, level, context, exception and rendered-message semantics. Apply any separately approved datatype and migration changes with typed JDBC and source precision preserved. |
| 5 | Add module-owned unit and regression tests; verify legacy output, ISO round trips, zero, large values, day boundaries, fractions, nulls, negative values, overflow and locale behaviour according to the approved contract. Test grouped integers (including int/long extrema), variable/fixed decimal scales, GBP/USD/EUR, other minor-unit scales, monetary rounding and high-precision rates, concurrent formatting, locale independence, numeric storage round trips, NULL/zero and migration regression where applicable. Include the Unicode, charset, source preservation and SQL text round-trip acceptance tests in section 2.6 and JUL conventions and compatibility tests in section 2.7. |
| 6 | Complete class, field, method and package Javadoc; update coding/logging conventions, developer and technical user documentation, examples and decision register as appropriate. |
| 7 | Run full Maven reactor verification, including existing quality gates and SpotBugs, and review CLI/GUI and provider acceptance evidence before closure. |

Keep API JDK-only, preserve the four-module dependency direction and existing JPMS exports, and introduce no new module. Use the central Maven revision 4.6.0; changed Java classes carry @version 4.6.0 and retain existing @since tags. New public contracts use @since 4.6.0 where appropriate. Database changes still require column-specific approval.

## 6. Open decisions and approval

- Additional foundation improvements to include.
- Initial constant inventory and exact public naming.
- Predefined formats, their detailed semantics and whether a custom pattern API is justified.
- Numeric and currency formatter naming, method contracts, decimal modes, currency notation, missing-currency handling and rounding rules.
- Column-specific datatype, precision and scale decisions, currency-code storage and approved migration scope.
- Source charset resolution and fallback, shared text utility boundaries, field-specific normalisation, Unicode text types, any exceptional column-level collation proposals, and any proposed text migrations. The database default collation is settled: retain `Latin1_General_CI_AS`.
- Logger visibility and inheritance exceptions, category compatibility, parameterised-message migration and suitable convention checks.
- Migration scope and target version.
- Local verification and explicit approval of any additional scope or schema migrations.

Current delivery state: section 2.7 accepted by owner for progression; Maven revision 4.6.0 set; bridge/runtime and remaining release checks require evidence. Sections 2.1 and 2.2 accepted by owner; formatting corrections retained. Section 2.3 accepted by owner for progression. Section 2.4 inventory and live datatype/nullability reconciliation completed (103 matches plus one known computed column omitted by original audit; corrected expected total 104); P8-N01 shared numeric validation and exact JDBC binding implemented; owner authorised progression. P8-N02 electricity BigDecimal migration implemented, MW units confirmed, five source observations sampled, 1,037 focused smoke assertions passed. Full historical precision checks and local reactor/runtime validation remain open. P8-N03 OpenMeteo exact decimal and bounded integer conversion implemented; 87,423 focused helper assertions passed; historical weather precision and local full verification pending. P8-N04 Octopus/adjustment exact decimal validation and targeted parser corrections implemented; 10,027 focused helper assertions passed; full PDF and local reactor/runtime verification pending. P8-N04 accepted by owner. P8-N05 Ofgem displayed-value precision validation, numeric comparison diagnostics and JDBC alignment implemented; actual workbook precision/authority and local validation pending. P8-N06 pending. No schema changes required by the audit. Sections 2.5–2.6 remain pending in sequence.


## 7. P11 finalisation — 23 December 2026

The owner accepted the functional implementation including P10-U07 and the
ADR-0071 architecture follow-up, and authorised ADR-0071 finalisation.
The preceding delivery-state paragraph is retained as historical progress,
not the current status. ADR-0071 implementation is completed; remaining
shared documentation and release acceptance are tracked here.

| Batch | Scope |
|---|---|
| P11-D01 | Comprehensive Java source and Javadoc audit |
| P11-D02 | Correct missing/incomplete declaration documentation |
| P11-D03 | Architecture and PlantUML diagram reconciliation |
| P11-D04 | Developer Guide review |
| P11-D05 | Technical User Guide review |
| P11-D06 | Documentation generation and validation |
| P11-D07 | Final strict reactor, dependency and packaged-runtime verification |
| P11-D08 | Approved merge, blank-database end-to-end acceptance and formal closure |

D01 started with the existing compiler-based JavaDocumentationAudit utility:
commit d43e7ab adds field and enum constant coverage and permits the absent
Launcher test directory. Record components are documented on their owning
record; parameter-tag completeness and semantic accuracy need separate
review. Run the audit on the complete local checkout using JDK 27.
No repository-wide executed audit findings are available yet; do not
claim D01 passed or begin bulk corrections based on guessed findings.
The existing SQL/JDBC and packaged-runtime acceptance evidence remains
required. Database default collation remains Latin1_General_CI_AS.
No merge or tag performed.


### P11-D01 and P11-D02A progress

The owner's compiler audit reported 527 sources, 3,709 declarations and 772
missing Javadoc comments (671 fields/constants, 92 methods/constructors and
9 named types), across 209 files. No parse errors or missing production
package descriptors were reported. D01 is completed. D02A covers 96 production
and five test findings across 31 API files. Source corrections have been
delivered, with the final seven findings addressed by commit 6f5dee3.
The source-level reconciliation is complete; confirmation by rerunning
the compiler-based audit and strict Javadoc generation is pending.
The owner's pre-change aggregated Javadoc is retained unchanged as a baseline.
Subsequent correction batches are limited to at most 50 source files,
with smaller independently committed groups where appropriate. Core
production (D02B) contains 332 original findings; Core tests 123,
Plugins production 168, Plugins tests 47, Launcher one.


### P11-D02B and P11-D02C progress

Core production source corrections (332 original findings) were delivered
in commits 914cd59, 85732fe, eca7524, bd7cdeb, 3e17fb7, 78a4958 and
276f74a. Core test source corrections (123 original findings across 40
files) were delivered in commits add8e34, de0c9a9, f8a0df9 and 0af3625.
New changes were checked against their original contents with Javadoc
removed to ensure no executable-source changes. The compiler audit
and strict Javadoc verification remain pending. Connector operation
limits required splitting the final Core test group into two nine-file
commits. The next source correction batch is D02D (168 Plugins production
findings), followed by D02E and D02F. The release acceptance gates remain
unchanged.


### P11 documentation acceptance standard (owner approved)

The following requirements apply to the entire reactor (API, Core, Plugins
and Launcher), including explicit source declarations in production and test
code where applicable:

- Document every named class, interface, record and enumeration, including
  nested and non-public types.
- Document every explicitly declared field and enum constant, regardless of
  visibility. Record components are documented on the enclosing record.
- Document every method and constructor, including private methods and
  overrides; use inheritDoc where the inherited contract is accurate.
- Declare and document otherwise implicit default constructors where
  appropriate. Preserve the existing accessibility and construction
  behaviour: public, protected or package-private as appropriate to the
  existing class contract. Non-instantiable utilities retain their private
  constructors. Do not change API accessibility merely to silence DocLint.
- Include meaningful main descriptions and all applicable parameter
  (including generic type parameters and record components), return and
  exception tags.
- Maintain production package-info.java files and valid Javadoc links and
  HTML. Preserve original since tags and set version 4.6.0 on changed types.
- Run the source audit across production and test sources, then generate
  one aggregate production Javadoc with private visibility and DocLint all.
  Both must report zero findings/warnings/errors. Do not suppress warnings
  or weaken documentation visibility to pass the gate.
- Review generated aggregate output and regenerate the documentation from
  the Java source; do not hand-edit generated HTML.

Use the root Maven invocation, not individual module reports:

```powershell
java .\scripts\JavaDocumentationAudit.java
mvn -DskipTests "-Dopendata.javadoc.doclint=all" "-Dopendata.javadoc.failOnWarnings=true" javadoc:aggregate
```

The initial strict aggregate run reported 100 warnings (the standard
reporting limit). Core tags/descriptions/HTML were corrected in 7e4796c,
eleven Core implicit constructors in 82edae1, and NESO demand/supply
and Octopus adapter documentation (including eight equivalent explicit
constructors) in 9d60e41. These are source corrections, not a successful
rerun of Javadoc. The warning display limit is raised to 1000 for subsequent
runs; strictness remains unchanged. D02D and later gates remain open.


### P11-D02D–F delivery and D02G validation

All correction batches for the original 772 source-audit findings have
been delivered. D02D: 32 original findings addressed by 9d60e41
(plus eight implicit constructors), 56 by d1fdcf7, 45 by 6a7fac5,
18 by 132a5ef6 and 17 by 8b03ef5. D02E: 24 test findings by ff2baf5
and 23 by f74efe9. D02F: one Launcher constructor finding by ff83725.
Note: the D02D batch subtotals must reconcile to the original 168
production findings; all original named declarations have been targeted,
but only a rerun of the compiler audit establishes the remaining count.
Additional descriptions, parameter tags and equivalent explicit
constructors were corrected during source review. No provider behavior,
SQL schema or dependency changes were intended.

D02G is active: pull the branch and run the compiler source audit and
strict aggregate Javadoc commands. The maximum reported warnings is now
1000, configured in the root POM by 13d913e. If any warnings remain,
correct them in additional independently committed batches, including
implicit constructors not previously reported. Do not mark the expanded
documentation standard verified until both checks succeed. The later
architecture, guide, packaging and live acceptance tasks remain open.


### P11-D02G first validation and remaining aggregate corrections

The owner supplied JavaDocumentationAudit(1).txt: 527 sources, 3,738
declarations, zero findings. This validates the original missing-comment
audit. The strict aggregate report Javadoc-Validation.txt dated
23 December 2026 19:12 UTC compiled the reactor and reported 47 Javadoc
warnings (37 Core, eight Plugins, two API), with no Launcher warnings.
The aggregate goal failed as intended.

The remaining reported issues were addressed in b84c4a6 (Core tags and
descriptions), 740b895 (15 Core default constructors), 32e27e7 (seven
API/Plugins default constructors and three missing descriptions), and
4ad65ab plus 57345d8 (six duplicate JavaFX property comments). The last
two commits distinguish the six private PluginRow backing-field names
from the public JavaFX property names, retain field and accessor
documentation, and consolidate redundant accessor comments. Public
methods, binding names, constructor parameters and values remain unchanged.
The naming strategy was checked using a small JDK 21 JavaFX-aware Javadoc
example; this is not a full build on the owner's JDK 27.

The compiler also reports the known filename-based commons-math3
automatic-module warning, separate from Javadoc. No dependency change
was made. Repeat the source audit, strict aggregate and Maven tests on the
updated checkout before recording the expanded documentation gate as passed.


### P11-D02G aggregate success — 23 December 2026

The owner reported BUILD SUCCESS for the parent javadoc:3.12.0:aggregate
goal at 19:33:03 UTC, with no Javadoc warnings in the supplied output.
The remaining reactor projects were skipped as expected for a successful
root aggregate invocation. This follows the 47-warning correction batch.
The original source audit has independently passed (527 files, 3,738
declarations, zero findings) before the final constructor corrections.
The supplied successful aggregate run took 4.124 seconds in total; the
excerpt does not establish whether generation reused existing output.
Record the successful invocation, with final fresh generation and
post-correction source-audit confirmation to be included in P11-D06/D07
release verification. No need to repeat the missing-comment correction
batches unless further findings are reported. Proceed with P11-D03
architecture and PlantUML reconciliation. No merge or release tag.


### P11-D03 architecture and diagram reconciliation; P11-D04 progress

The current four-module Maven/JPMS boundary and foundation, provider, runtime
and SQL architecture were reconciled in 2733e13, 6f0b9b7 and 14766a3.
Canonical PlantUML sources were updated in a06f087 and 4a09f7a.
The reviewed Ofgem implementation retains the published displayed amount as
authoritative and uses the native numeric cell value for diagnostics; the
architecture text explicitly preserves this accepted policy. The database
collation remains Latin1_General_CI_AS. Historical designs are labelled as
such rather than silently presented as current code.

D04 started in 9d6b93c and continued in 7d8c24e6: current documentation and
coding standards, local build and release guidance, plugin authoring and
format-specific guides, dependency management, shared foundation reference
and the Developer Guide manifest now reflect ADR-0075. CI now runs the
source audit and one strict aggregate Javadoc, rather than individual
module reports, and checks the Launcher and new foundation pages too.
This is a workflow source change; no successful execution of the changed
workflow is claimed. The updated Developer Guide manifest parses as JSON
and all explicitly listed source paths exist in the candidate tree.

The comparison from bd33650 through 4a09f7a confirms 68 distinct changed
files (27 architecture files, 20 canonical PUML sources and 21 other
documentation/workflow files), across seven commits. Only the build workflow
is outside docs; no Java, POM, SQL or dependency changes in these batches.
D03 source reconciliation is delivered; SVG regeneration, syntax/render
and visual/link validation remain pending in D06 because PlantUML and the
Windows PowerShell documentation toolchain are unavailable here. D04
remaining guide/reference/release reconciliation is open; D05 technical
user guide review, D06 document generation, D07 strict reactor and package
verification and D08 approved merge/live acceptance remain open.
No merge or release tag performed.


### P11-D04 Developer Guide source completion — 24 December 2026

Owner commit 1d1ad69 retains the final post-constructor audit (527 source
files, 3,760 explicit declarations, zero findings), aggregate Javadoc
BUILD SUCCESS (23 December 2026 21:12:37 UTC; total 38.607 seconds) and
updated aggregate HTML and all 20 modified diagram SVGs. The only warning
in that supplied build report is the known commons-math3 filename-based
automatic-module compiler warning; no Javadoc warnings were reported.
These are recorded validation results for the earlier code candidate,
not proof of final packaged or live SQL acceptance.

D04 source batches:
- d8ad6f1 — API references and current release checklist/evidence.
- 4e9ff58 — structural plugin template updated to injected API HTTP services,
  strict UTF-8, national JDBC binding with illustrative NVARCHAR(200)
  capacity, shared numeric formatting, and root/extract/transform/load packages.
- 404833e — compact documentation-only example uses injected transport and
  explicit UTF-8 decoding; both example readmes state placeholder limits.
- d62b2e7 — Developer Guide integration, current GUI/configuration and NESO
  guidance, strict API-only example compilation and DocLint CI/local commands;
  final field immutability retained.

The two example trees contain 23 Java files including package descriptors.
Static inspection verified package paths, author/version metadata, package
descriptors and that imports resolve to API-owned or same-example source
classes (no Core or Common imports). Developer Guide (77 sections) and API
Reference (45 sections) manifests parse and all listed paths exist, with
no duplicate section entries. The examples are not compiled by Maven and
share class names deliberately; check them separately on the installed
JDK 27+ API classpath with release 24, all compiler warnings and private
DocLint enabled. No claim of an executed example compile or updated CI run:
the available local environment has JDK 21 and no Maven. The source checks
are not equivalent to compilation. New example compilation is a separate
documentation acceptance requirement, not separate per-module Javadoc.

D04 source reconciliation is delivered; D06/D07 must verify the examples,
full documentation build, links, visual output and strict release build.
The comparison against owner commit 1d1ad69 shows no changes to reactor
Java code, SQL or Maven POMs. Owner-generated aggregate and SVG assets
remain intact. The next source task is P11-D05 (Technical User Guide).
No merge, release tag or release acceptance declared.


### P11-D05 Technical User Guide source completion — 24 December 2026

The technical operator manual has been reconciled with the 4.6.0 candidate:
- 0c60701 — installation, first-run setup, current CLI, insert-only
  registration, configuration maintenance and retained SQL collation.
- 1268b4e — provider-specific operating instructions, explicit enable/dry-run/
  execute sequence, current Octopus Adjustment registration, synthetic example
  account and location values, exact decimals, Unicode-safe diagnostics,
  UTF-8 logs and AES backup/recovery guidance.
- b6f0377 — GUI Settings recovery instructions, Help packaging filename,
  screenshot source paths and capture baseline, quick-start and backup
  guidance, glossary and Technical User Guide manifest metadata.

Static repository validation covered every one of the 23 TechnicalUserGuide
manifest sections: valid JSON, no duplicate entries, no missing section
sources. All 65 matched relative Markdown link/image occurrences (22 image
occurrences) resolve to paths in the candidate Git tree. This path check does
not prove fragment targets, external links, rendered layout, screenshot
authenticity or functional operation. All 25 existing PNG placeholder paths
are retained; 15 further ADR-0070 capture names remain reserved until real
reviewed images are supplied. No new screenshots were fabricated.

The three source commits change 25 distinct documentation files only.
No production code, SQL, POM, dependency, CI workflow or generated assets
were changed in D05. D05 source reconciliation is delivered; actual manual
generation and inspection (D06), example compilation and strict build/package
checks (D07), and approved merge/live acceptance (D08) remain open. The
novice User Guide and Administrator Guide have shared source corrections but
were not exhaustively reviewed as independent manuals in D05; include them
in D06 consistency and generation checks. No merge or release tag.


### P11-D06 documentation build readiness — 24 December 2026

Delivered three independently committed source batches:

- de73ce7: align documentation projectVersion and revision history with 4.6.0;
  reject root Maven revision mismatches; check required presentation assets;
  propagate wrapper failures, preserve explicit reference-document selection,
  allow disabling default diagram rendering, remove the artificial delay,
  prevent previous HTML/DOCX files from satisfying fresh-output checks,
  and enable clean strict HTML/DOCX CI on the current feature branch.
  Editing invalidates the previous Authenticode signature on the wrapper;
  the obsolete signature was removed. The owner must re-sign if required.
- 2c6d00e: add Test-DocumentationOutputs.ps1, verifying the basic HTML
  structure, essential DOCX ZIP/XML parts, PDF and CHM signatures, file
  sizes and SHA-256 hashes for every requested format of every manifest.
  CI invokes this check for HTML/DOCX; local all-format release validation
  checks all four formats. This does not prove full document conformance,
  visual quality, current content or valid navigation by itself.
- f9557e5: align the separate everyday User Guide and Administrator Guide
  operational chapters and metadata with current setup, insert-only
  registration, Settings, logging, provider handling and recovery.

Static inventory on the candidate found five valid manifests, 186 section
entries covering 143 unique Markdown source paths, zero missing sources
or duplicate manifest entries, 20 unique expected manual output names,
all required presentation/front-matter assets present, and 48 canonical
PlantUML sources with 48 matching SVG paths and index entries (no missing
or orphaned diagram filenames). The earlier Technical User Guide check
covered 65 relative link/image occurrences; D06 additionally checked
52 occurrences in the everyday guide and selected administrator operations
chapters with zero missing targets. This is not the full recursive
PowerShell validation or an external URL/fragment audit.

Three batches changed 23 distinct files. No reactor Java, SQL, POM or
dependency changes; documentation scripts, configuration, CI and Markdown
were changed. No new binary manuals were generated. The current execution
environment has JDK 21, Pandoc, Graphviz, XeLaTeX and Inkscape but no
PowerShell, Maven, PlantUML JAR or Windows HTML Help compiler. The updated
PowerShell scripts and CI workflow have not been executed; querying workflow
runs via the connector was rejected. The previous owner evidence for
aggregate Javadoc and the 20 refreshed SVGs remains valid for that earlier
candidate; a full fresh render and manual build is required here.

Owner validation from the repository root (retain prior outputs elsewhere
before cleaning, and re-sign the wrapper if local execution policy requires):

```powershell
git pull --ff-only
. .\scripts\Invoke-Documentation.ps1
Invoke-Documentation -ProjectRoot $PWD -Action Clean
.\scripts\Build-Documentation.ps1 -Document All -Format All -RenderDiagrams -FailOnWarning
.\scripts\Validate-Documentation.ps1 -FailOnWarning
.\scripts\Test-DocumentationOutputs.ps1
.\scripts\Test-DocumentationPresentation.ps1
```

Expected: five manuals in four formats (20 files) plus existing separate
aggregate Javadoc and 48 refreshed diagram SVGs. Retain complete logs and
verify Word/PDF layout, HTML links, CHM contents/search, Unicode display
and genuine screenshots. The 25 placeholders and 15 additional reserved
capture filenames remain publication gates; no images were fabricated.
D06 remains open pending actual generation and validation. D07 retains
strict Maven clean install, API-only example compilation, fresh source audit
and strict aggregate Javadoc, packaging/runtime checks, and D08 retains
approved merge and disposable-database live acceptance. No release tag.


### P11-D06 owner automated validation accepted — 24 December 2026

The owner reported a successful all-format build of five manifests, strict
documentation validation with zero errors and warnings, all 20 output checks
passing, and DOCX presentation validation of five files, 220 table grids and
five code styles. The reported file sizes and SHA-256 values are preserved
in [D06 validation evidence](../development/adr-0075-p11-d06-validation-evidence.md).
D06 automated generation and validation are accepted. Final manual visual
inspection, CHM navigation and genuine screenshot captures remain release
gates, not implied by structural tests. Proceed to D07 strict build, API-only
example verification, final source audit and aggregate Javadoc, dependency
evidence and packaged runtime. D08 merge and live acceptance remain pending.
The reviewed packaging script currently reads the literal root POM version
rather than resolving the Maven revision; review this in D07 before packaging.
No merge or release tag.


### P11-D07A build and packaging preparation

Commit d92a3f9 resolves the parent CI-friendly revision for Windows
packaging, rejects mismatched explicit versions, checks all four exact
reactor JARs against their local build hashes, includes the Launcher JAR,
rejects unexpected OpenData artifacts and writes BOM-free launcher
properties. Existing Core main-class routing is retained. The build CI
push filter includes the candidate branch. No dependency version change.

Commit f4083d5 adds Test-DocumentationExamples.ps1 for separate API-only
compilation with all compiler warnings, private DocLint and Werror;
five documentation-only record constructor comments now include parameter
tags. Public API calls used by the examples were checked against their
source signatures. No reactor Java source changes. The locally available
JDK 21 cannot execute the JDK 27 Maven/Windows acceptance suite.
PowerShell, Maven, jpackage on Windows and the changed CI have not been
run here. D07A source preparation is delivered. Follow the
[D07 verification procedure](../development/adr-0075-p11-d07-verification.md)
for B–G; D07 remains open pending owner results. The preview JDBC and
commons-math3 warning remain review items. No merge or tag.

### P11-D07F repeatable application-image generation

The owner requested automatic removal of the previous jpackage output to
avoid an existing-image error. For app-image builds, the packaging script
now removes `target/jpackage/OpenData` after staging and immediately before
jpackage, including when `-SkipBuild` is selected. The enclosing destination
and other installer outputs are preserved. Cleanup errors terminate the
script with a diagnostic; the owner should close running launchers and
retain any required files outside the generated image before rebuilding.
Windows execution and consecutive image-build verification remain pending.


### P11-D08 ordinary Octopus billing-period correction — 25 December 2026

The owner reviewed the release evidence and reported one remaining failure:
SQL Server error 547 (SQLState 23000) against
CK_octopus_electric_data_tariff_within_bill during normal Octopus load.
The batch contained 58 statements, 53 electricity records and 65 gas
records; the reported final counts were zero. Existing ElectricityRecord
and GasRecord Javadoc examples both have tariff start 4 December 2021,
before overall bill start 7 December 2021. The parser extracts the bill
and tariff periods separately; the record model checks date ordering,
not containment. The ordinary gas table had the same restrictive rule.

Remove the two ordinary tariff-within-bill checks from fresh schema DDL
and add guarded idempotent drops for existing provider registration.
Provide a standalone administrative migration at
sql/migrations/4.6.0-octopus-billing-periods.sql. All other checks, keys,
decimal definitions, ledger transaction and adjustment tables remain
unchanged. Add a registration-resource regression test. The actual failing
PDF dates have not been inspected; owner should reconcile them with
source statements and verify successful normal load, file ledger, archive,
replay and dry-run before closing ADR-0075. The release evidence index
records retest pending; no merge, release tag or successful live retest
is claimed.
