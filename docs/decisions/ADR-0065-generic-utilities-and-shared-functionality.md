# ADR-0065: Generic Utilities and Consolidation of Shared Functionality

| Attribute | Value |
|---|---|
| Status | Proposed |
| Date | 2026-12-05 |
| Project | OpenData |
| Scope | Core, API, Common and Plugins |
| Decision type | Architecture and code refactoring |

## 1. Context

OpenData contains utility functions and local private methods that perform similar operations across its modules. Examples identified during review include date/time parsing and required-field validation, including methods such as `requiredText`.

Some of these methods can be replaced by existing Java standard library functionality. Others could be consolidated using generic methods, functional interfaces and shared implementations. The objective is to reduce duplication without obscuring domain-specific behaviour or compromising module boundaries.

The existing `DateTimeParsers` utility in `opendata-common` is a candidate for this refactoring. Core may also require similar utilities, so their placement must be reviewed rather than assuming that all reusable code belongs in Common.

## 2. Decision drivers

- Reduce duplicated implementations and unnecessary private helper methods.
- Prefer standard Java functionality over custom equivalents.
- Use generics to provide compile-time type safety and reusable algorithms.
- Preserve established module dependency rules and avoid circular dependencies.
- Prefer JDK 27 for development and verification; retain JavaFX 26.x and the existing Maven release configuration until explicitly revised.
- Preserve existing processing behaviour and exception contracts.
- Improve testability, maintainability and consistency across plugins.
- Avoid unnecessary abstractions and additional third-party dependencies.

## 3. Proposed decision

Review reusable functionality throughout OpenData and consolidate equivalent implementations at the lowest appropriate dependency level shared by their consumers.

Prefer generic methods over generic classes when the operation is stateless and does not require a persistent type parameter. Use standard functional interfaces such as `Predicate<T>`, `Function<T, R>`, `Supplier<T>` and `TemporalQuery<T>` where appropriate.

Retain strongly typed convenience methods where they improve readability or preserve compatibility. Such methods should delegate to the shared implementation rather than duplicate its algorithm.

### 3.1 Module ownership

| Module | Responsibility |
|---|---|
| `opendata-api` | Public contracts, shared types and carefully selected dependency-free utilities required by multiple architectural layers. |
| `opendata-core` | Utilities specific to application orchestration, bootstrap, runtime configuration, logging and core infrastructure. |
| `opendata-common` | Reusable implementation support for plugins and other permitted consumers, including utilities that depend on shared implementation services. |
| Individual plugins | Provider-specific formats, mappings, validation rules and business logic. |

Where a utility is required by Core and plugins, the preferred location is API if it is already a permitted dependency of both and the utility is independent of implementation services. A dedicated utility package within API should distinguish these classes from interface and model contracts.

If Common is already a permitted lower-level dependency of all consumers, retaining the utility there may be preferable. Core should not acquire a new dependency on Common merely to access a utility if that dependency conflicts with the established architecture. Plugins should not acquire a dependency on Core merely to access utility methods.

The current Maven POMs, module descriptors (where present), package exports and documented dependency rules must be checked before relocation. No dependency reversal or change to the Maven reactor order is authorised by this ADR alone. Build order must follow actual module dependencies.

API must not become a general dumping ground for implementation code. If placing a substantial body of utility code in API would weaken its architectural purpose, consider a separate foundational utility module under a subsequent ADR.

### 3.2 Date and time parsing and formatting

Refactor `DateTimeParsers` to use a generic parsing algorithm based on `java.time.format.DateTimeFormatter` and `java.time.temporal.TemporalQuery<T>`.

Illustrative public signatures:

```java
public static <T> T parse(
        String value,
        TemporalQuery<T> query,
        List<DateTimeFormatter> formatters);

public static String format(
        TemporalAccessor value,
        DateTimeFormatter formatter);
```

The parsing operation should try the configured formatters in their declared order and return the first successful result. Use the standard `DateTimeFormatter.parse(value, query)` operation rather than reflection, unchecked casts or type-switching logic.

Supported result types may include `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `OffsetTime`, `ZonedDateTime`, `Year`, `YearMonth` and `Instant`, provided the input and formatter supply the required temporal information.

Example:

```java
var date = DateTimeParsers.parse(value, LocalDate::from, formatters);
var dateTime = DateTimeParsers.parse(value, LocalDateTime::from, formatters);
```

Formatting already accepts `TemporalAccessor` through the Java API. A generic type parameter is therefore unnecessary unless a future operation genuinely needs to preserve or relate types. Prefer direct calls to `formatter.format(value)` unless a shared wrapper adds useful behaviour, such as a documented null-handling policy.

Consider a combined name such as `DateTimeUtils` only if the resulting class has meaningful responsibilities beyond parsing. Avoid renaming the existing class without a clear benefit and migration plan.

Common formatters should be immutable static constants. Provider-specific formats and formatter priority should remain in the relevant plugin. Explicitly preserve locale, chronology, resolver style, case sensitivity, time zone, offset, two-digit-year interpretation, trimming and failure behaviour. Do not silently substitute a default time zone or change invalid-date handling.

Retain existing convenience methods where needed and delegate them to the generic implementation. Migrate remaining plugins incrementally.

### 3.3 Required-field and value validation

Review local validation methods including `requiredText`, `requiredString`, `requiredDate`, `requiredNumber`, `requiredValue` and equivalent methods, where present.

Use `java.util.Objects.requireNonNull` for null-only checks. Use `Objects.requireNonNullElse` or `Objects.requireNonNullElseGet` for appropriate default-value operations. Do not replace a non-blank, range or domain validation check with a null-only check.

For additional reusable validation, consider a utility named `ValidationUtils` with a generic method:

```java
public static <T> T require(
        T value,
        Predicate<? super T> predicate,
        String message);
```

The proposed contract rejects null values and values that fail the predicate, returning the original validated value on success. Null predicates represent programming errors. The precise exception policy must be aligned with existing OpenData contracts; a change from `IllegalArgumentException` to `NullPointerException`, or vice versa, must not occur accidentally during migration.

Potential convenience methods include:

```java
public static String requireText(String value, String message);

public static <T extends Collection<?>> T requireNonEmpty(
        T value, String message);

public static <T extends Comparable<? super T>> T requireRange(
        T value, T minimum, T maximum, String message);
```

For range validation, document inclusive or exclusive boundaries and reject invalid range definitions. Non-blank validation must distinguish validation from normalisation: trimming or stripping is only performed when the existing contract requires it.

Provider-specific rules should be expressed as predicates or local domain methods where they remain clearer. Validation of a complete configuration or cross-field business rules should not be reduced to unrelated single-field checks.

### 3.4 Other candidates for consolidation

The following areas are candidates for investigation, not a mandate to create new utility classes.

| Area | Proposed approach |
|---|---|
| Numeric parsing | Prefer standard parsers and `BigDecimal` for exact decimal values. Consider a generic `Function<String, T>` conversion method where common preprocessing or failure handling is duplicated. Preserve locale, precision and rounding. |
| Enum parsing | Prefer `Enum.valueOf` for exact names. Consider `<E extends Enum<E>>` helpers for consistent case handling, aliases or lookup policies where duplication exists. Keep provider-specific mappings local. |
| Configuration values | Consolidate repeated required/optional property retrieval and typed conversion. Preserve distinctions between missing, blank, malformed and defaulted values. Keep database and bootstrap access in their owning layer. |
| Collections | Prefer standard Collections, List, Set, Map and Stream operations. Introduce helpers only for genuinely repeated operations. Preserve ordering, mutability and duplicate-handling contracts. |
| Text normalisation | Prefer `String.isBlank`, `strip`, `trim` and other standard methods. Consolidate repeated normalisation only where the semantics are equivalent. |
| Resource, URI and path validation | Prefer Java NIO and URI APIs. Share pure validation only where policies agree; retain network, security and resource-management rules in the responsible implementation layer. |
| Repeated conversion and extraction | Consider generic functions, method references or small shared algorithms where multiple extractors or transformers follow the same procedure. Preserve source-specific error context. |
| Data/Record Parsing | The core module already contains methods for parsing, Excel, CSV, and JSON file, I don't think it can be extended to PDF as all PDF files are different, but sometimes they do contains recognisable tables and there is an interface available for their parsing available in core|
| Validation, etc | This is possibly related to other items already looked at but even core reimplements functions |

No universal parser, validator or utility superclass should be introduced solely to reduce the number of methods. Similar-looking methods must be demonstrated to have equivalent semantics before consolidation.

## 4. Alternatives considered

### 4.1 Retain existing local implementations

Avoids migration risk, but leaves duplicated behaviour, inconsistent validation and repeated maintenance.

### 4.2 Place all shared utilities in Common

Provides a straightforward location for plugin support, but may be unsuitable for utilities required by Core or API. It could introduce dependency conflicts or require unnecessary duplication.

### 4.3 Place all shared utilities in Core

Makes utilities readily available to Core but risks coupling plugins and API to application implementation. Rejected as a general policy.

### 4.4 Place selected foundational utilities in API

Preferred for dependency-free cross-layer utilities when the existing dependency graph permits it. Increases API surface and therefore requires careful package ownership and compatibility management.

### 4.5 Create a dedicated foundational utility module

Provides a clean separation from API contracts, but adds Maven/module configuration, packaging and maintenance overhead. Defer unless the inventory demonstrates that a separate module is justified.

## 5. Consequences

### Positive

- Reduced duplicated parsing, validation and conversion logic.
- Consistent handling of shared operations.
- Strongly typed implementations without unnecessary casting.
- Smaller and more focused plugin classes.
- Centralised testing of reusable algorithms.
- Improved architectural ownership of utility functionality.

### Negative and risks

- Public utility methods may expand the API compatibility surface.
- Incorrect consolidation could alter exception types, default values or parsing behaviour.
- Shared utility changes may affect multiple modules and plugins simultaneously.
- Package relocation may require changes to imports, exports, module descriptors and external consumers.
- Excessive use of generics may reduce readability or conceal domain-specific requirements.

Mitigate these risks through dependency analysis, behavioural tests, incremental migration and review of each utility's contract.

## 6. Implementation plan

Implementation is deferred until this proposal is accepted.

1. Inventory existing utility classes and repeated local helper methods across Core, API, Common and all plugins.
2. Record each candidate's callers, existing behaviour, exception contract and module dependencies.
3. Verify the established dependency graph and determine the lowest permitted shared module for each utility.
4. Replace exact standard-library equivalents before introducing custom utilities.
5. Implement and test the generic date/time parsing and validation operations as the initial refactoring candidates.
6. Preserve compatibility through delegating methods where required; avoid duplicate implementations.
7. Migrate existing callers incrementally, beginning with existing consumers of `DateTimeParsers` and confirmed duplicated validation methods.
8. Assess other conversion and utility candidates based on demonstrated reuse.
9. Remove obsolete private methods after all their callers have been migrated. Handle changes to public methods under the project's compatibility policy.
10. Update package documentation, Javadoc, module exports, architecture diagrams and relevant ADR references as required.

Use `var` for suitable local variables, avoid unnecessary `final` on parameters and local variables, and retain `final` for utility classes that are not intended to be extended. Immutable static constants should remain `static final`.

## 7. Verification and acceptance criteria

- Every relocated utility has a documented owner and permitted dependency path.
- No circular dependencies or unintended plugin-to-Core dependencies are introduced.
- Java 17 or another available older JDK may be used for limited compatible non-GUI checks only; it is not an architectural compatibility requirement.
- Existing callers preserve their expected behaviour, including exception types and diagnostic context.
- Unit tests cover successful parsing, formatter fallback, invalid input, null/blank values, locale and case handling, ambiguous dates, two-digit years, leap dates and temporal offsets where applicable.
- Validation tests cover valid values, nulls, empty and blank strings, range boundaries, invalid range definitions and predicate failures.
- Conversion tests preserve defaults, numeric precision and enum lookup semantics where applicable.
- Existing plugin tests and integration tests continue to pass; run the Maven reactor build and existing quality checks.
- No redundant private helper remains among the methods selected for migration unless its retention is justified.
- Public API changes, package documentation and dependency changes are reviewed before acceptance.

## 8. Related decisions and open questions

- Confirm the current module dependency rules and existing ADR references.
- Confirm the actual signatures and consumers of `DateTimeParsers` and local validation helpers.
- Confirm whether foundational utilities in API fit its established architectural purpose.
- Determine whether package relocation requires compatibility forwarding methods.
- Decide the final ADR number after checking the existing ADR index.

## 9. Status and scope of approval

This ADR records a proposed architectural direction only. It does not authorise immediate code changes, dependency changes, package moves or bulk plugin migration. Concrete implementation decisions remain subject to repository inspection and approval of this ADR.

## 10. Implementation progress (4.5.0)

Phase 1: generic temporal queries in Common, predicate validation in API, and removal of the NESO date wrappers. Phase 1 was locally validated by the project owner before Phase 2 began.

Phase 2: shared property boolean conversion and trimmed non-empty text in the existing API foundation package; Core configuration exception adaptation; consolidation of duplicate boolean parsing in application properties, plugin definitions and classpath registration. Missing versus blank policies and caller-specific exception messages remain local. The Common property reader will migrate in Phase 3. No dependency or module export changes are needed. Phase 2 was locally validated by the project owner before Phase 3 began.

Phase 3: Common property parsing delegates boolean aliases and trimmed text to API; generic optional conversion preserves checked parser exceptions and textual defaults. JDBC batch and transaction argument checks use predicate validation; the unused nested validation class is removed. Completed-file SQL uses API SqlNames directly. The Common SqlIdentifiers facade remains until its OpenMeteo consumers migrate. Prepared upserts and the transaction template retain separate transaction orchestration because their checked exception and cleanup contracts differ. SHA-256 streaming uses DigestInputStream and transferTo. Four foundational test classes move to API; Common retains a facade test and gains property and digest regression coverage. No module dependencies changed. Phase 3 was locally validated by the project owner before Phase 4 began.

Phase 4a (NESO and OpenMeteo): removed unused deprecated decimal binding methods from both NESO load steps and the obsolete OpenMeteo requireValue delegate. OpenMeteo configuration and repository now use API SqlNames directly. WmoWeatherCode is already an enum with an immutable lookup and unknown-code handling; retained unchanged. NESO header aliases, nullable numeric handling, date formats and SQL parameter ordering remain unchanged. OpenMeteo ISO-only date parsing and pooled-session cleanup remain unchanged. Phase 4a reactor verification pending; Ofgem and Octopus remain for subsequent batches.

Phase 4b: shared domain packages in API expose PaymentMethod, TariffType and the simplified WmoWeatherCode subset. Ofgem workbook payment headings remain in an adapter enum that delegates persisted codes to PaymentMethod; Ofgem region labels and Annex 9 consumption bases remain provider-specific, including the GB-average VAT label rule. Tariff and weather enum copies are removed and callers migrated; weather tests move to API. Existing persisted strings and workbook section order are unchanged. Ofgem persistence uses Common PathDigestSupport instead of a duplicate SHA-256 loop; price-cap validation reuses the generic predicate rule. API module exports the two domain packages. Generic enum indexing is deferred until another equivalent lookup requires it. Phase 4b was locally validated by the project owner before Phase 4c began.

Phase 4c: removed four deprecated Octopus file-count and completion-key wrappers. Consolidated duplicate JDBC control flow into Common AbstractJdbcUpsertAdapter<T,C>; shared electricity and gas bindings now live in the Octopus family common.load package, using the fixed OctopusBillingTarget enum to retain statement/adjustment table isolation. SQL templates and binding sequences were compared before migration. Billing record text and date validation consolidated, as were required ISO-date and text extraction. PDFBox extraction was already shared; provider-specific PDF date normalisation and raw reading descriptions retained pending parsing review. No database schema changes. Phase 4c and its SpotBugs SQL-template fix were locally validated by the project owner.

Phase 5: Octopus bill dates now use cached strict java.time formatters through Common DateTimeParsers; ordinal and month normalisation stays provider-local, and malformed trailing text is now rejected. Common CsvFields supports ordered header aliases and generic nullable conversion; NESO retains its specific missing-token and grouping rules. Ofgem duplicate row-label scanning is consolidated without changing diagnostics. Core CSV/Excel and provider extraction remain separate to preserve module boundaries; JSON delegates directly to Jackson and PDF extraction already shares PDFBox within the Octopus family. No new dependencies. Regression tests added; the ambiguous JUnit assertion was corrected in c73ccf4.

Phase 6: the project owner removed remaining Checkstyle-reported final parameter declarations after the initial cleanup. Checkstyle MatchXpath and the coding standard prohibit explicit final parameters. Removed the Common SqlIdentifiers facade and its test, transferring assertions to API SqlNamesTest; removed the identical unused OpenMeteo extraction response record. Common JdbcTransactions now owns transaction execution, rollback and state restoration for both JdbcTransactionTemplate and JdbcUpsertExecutor, preserving their public checked/unchecked exception contracts. Added unchecked rollback failure regression coverage. The existing generic adapter, typed binders and fixed Octopus table enum remain in their respective layers; no new dependencies or schema changes. Targeted source and POM inspection completed; full repository-wide unused-code and deprecation verification, local Maven quality checks and documentation reconciliation remain for release verification. No independent reactor build was available.
