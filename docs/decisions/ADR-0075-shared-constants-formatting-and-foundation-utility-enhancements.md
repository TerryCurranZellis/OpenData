# ADR-0075: Shared constants, formatting and foundation utility enhancements

- Status: Proposed
- Date: 2026-12-20
- Decision owners: OpenData maintainers
- Project: OpenData
- Implementation: Deferred pending completion of the scope and explicit owner approval
- Target version: To be agreed
- Related decisions: ADR-0065 (generic utilities), ADR-0069 (centralised metadata, defaults and constants), ADR-0071 (module simplification and generic framework services)

## 1. Context

OpenData has four Maven modules: `opendata-api`, `opendata-core`, `opendata-plugins` and `opendata-launcher`. The former common module is no longer part of the reactor. The exported, JDK-only `com.towermarsh.opendata.foundation` package in API is the appropriate home for generally reusable duration utilities.

The existing `HttpTimeoutProperty` enum defines a connection default of 30 seconds and a request default of three minutes using `Duration.ofSeconds(30)` and `Duration.ofMinutes(3)`. Similar fixed values may occur elsewhere. A shared immutable duration constant can express these intervals without duplicating definitions. A `static final Duration` is not a Java compile-time constant; declaring it in a separate utility class also avoids enum initialisation/forward-reference problems.

Java supplies ISO-8601 duration parsing and rendering via `Duration.parse()` and `Duration.toString()`, but no standard pattern-based formatter for elapsed durations equivalent to `DateTimeFormatter`. OpenData already has a JDK-only `DurationFormatter.formatElapsed(Duration)` that renders non-negative elapsed times as total hours, minutes and seconds.

This record is intentionally open for further related foundation improvements before the scope is approved. It records proposals, not authorisation to change production code.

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

### 2.3 Additional foundation improvements

Reserved for additional proposals from the project owner. Each proposed addition should state its purpose, existing code affected, intended ownership, compatibility constraints and acceptance criteria. Review overlap with existing decisions rather than creating duplicate utilities. Unrelated changes require a separate decision where appropriate.

## 3. Consequences

### Positive

- Consistent, readable definitions and formatting of elapsed intervals.
- Reuse of the existing exported foundation package without resurrecting the Common module.
- Reduced duplication and a common basis for future formatting and utility improvements.
- Existing public contracts and configuration representations remain stable.

### Negative or limiting

- A public utility API creates an ongoing compatibility and documentation obligation.
- A custom pattern formatter introduces additional complexity and edge cases; justify it against simpler predefined formats.
- Over-centralisation can obscure business intent or couple independent defaults.
- The changes are not yet implemented or tested; the actual inventory and API design remain open.

## 4. Alternatives considered

- Keep inline duration factory calls: valid for isolated or dynamic values, but less helpful for repeatedly used standard intervals.
- Define enum-local constants in nested holder classes: avoids the initialisation issue but does not provide framework-wide reuse.
- Use `DateTimeFormatter` and local date/time objects: unsuitable for elapsed time that can exceed 24 hours.
- Use Apache Commons Lang `DurationFormatUtils`: evaluate only if needed; its millisecond-based interface and an additional API production dependency conflict with the current JDK-only foundation boundary. No dependency addition is authorised.
- Retain only predefined formatting options: a viable simpler alternative to a pattern language, to be decided during design review.

## 5. Implementation notes

No implementation is authorised at present. After the owner finalises the scope and explicitly approves implementation, undertake these proposed phases:

| Phase | Work |
|---|---|
| 1 | Inventory fixed durations, existing constants, formatters and call sites across all four modules, including tests; review overlaps and ownership. |
| 2 | Finalise the constant names, formatter contracts and optional pattern API; obtain approval of the design and target version. |
| 3 | Implement shared constants and approved formatter extensions in API; retain compatibility. |
| 4 | Migrate appropriate production call sites, preserving configuration, timeout and retry semantics, and remove only verified redundant definitions. |
| 5 | Add module-owned unit and regression tests; verify legacy output, ISO round trips, zero, large values, day boundaries, fractions, nulls, negative values, overflow and locale behaviour according to the approved contract. |
| 6 | Complete class, field, method and package Javadoc; update developer and technical user documentation, examples and decision register as appropriate. |
| 7 | Run full Maven reactor verification, including existing quality gates and SpotBugs, and review CLI/GUI and provider acceptance evidence before closure. |

Keep API JDK-only, preserve the four-module dependency direction and existing JPMS exports, and introduce no new module. Do not change source, tests, POMs, module descriptors, database schemas, configuration or application versions while the decision remains deferred.

## 6. Open decisions and approval

- Additional foundation improvements to include.
- Initial constant inventory and exact public naming.
- Predefined formats, their detailed semantics and whether a custom pattern API is justified.
- Migration scope and target version.
- Owner approval to commence implementation.

Current delivery state: proposed documentation only; implementation intentionally deferred.
