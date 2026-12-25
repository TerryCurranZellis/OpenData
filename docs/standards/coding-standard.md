# Coding Standard

**Document ID:** STD-CODE-001  
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 15 August 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

---

## Java language and structure

- Code MUST compile with the Java release configured in the parent Maven POM (currently 24).
- Method, constructor and lambda parameters MUST NOT be explicitly declared `final`.
- Prefer effectively final local variables; retain `final` fields, constants and classes where justified.
- Packages MUST remain below `com.towermarsh.opendata`.
- Immutable data SHOULD use records or final fields with defensive copies.
- Dependencies MUST be passed through constructors or explicit execution
  context; OpenData does not use a dependency-injection framework.
- Application logging MUST use `java.util.logging`.
- Lower layers MUST NOT call `System.exit`.
- Interrupt handling MUST restore the interrupted flag.
- Shared acquisition, parser and database packages MUST NOT depend on a provider
  plugin package.

## Logging conventions (ADR-0075)

- Use `LOGGER` for class-owned JUL loggers, declared `protected static final` in extensible classes where inheritance is appropriate, and `private static final` in final classes, records, enums and non-extensible utilities. Avoid unused loggers. Use `Logger.getLogger(DeclaringClass.class.getName())`.
- Inherited static loggers retain the base category; keep class-specific loggers when attribution requires it. Preserve injected loggers and specialised bootstrap, routing and third-party categories as documented exceptions.
- Prefer `LOGGER.log(Level.INFO, "Processed {0}", value)` (indexed JUL placeholders); use an `Object[]` for multiple arguments and the throwable overload for exceptions. Preserve lazy suppliers/guards for expensive messages and intentional formatting such as aligned CLI output. Do not change severity or log context as part of style migration.
- Use the API foundation `NumberFormatter` for human-readable numeric counts and exact decimals; preserve machine-readable values. Fixed-scale display requires an explicit rounding mode. Do not format identifiers, source data, SQL parameters or persisted numeric values. Preserve redaction, thread/plugin/run attribution and stack traces. Do not replace legitimate console UI output with logging.
- For exact SQL DECIMAL/NUMERIC values, preserve source precision with `BigDecimal`, validate destination precision/scale using `DataValues.requirePrecisionAndScale`, and bind via `setBigDecimal` or `JdbcUpsertExecutor.bindNullableExactDecimals`. Preserve SQL NULL separately from zero; never round silently. Approximate floating-point values require a deliberate conversion policy. The legacy nullable numeric binder remains for compatibility until provider migration.

- JUL is the sole backend: route required third-party logging APIs into JUL using compatible inbound bridges, preserve existing categories and avoid reverse bridges, duplicate providers and circular routing. Verify each route in the runtime dependency audit and tests.

## Plugin boundaries

The root plugin class implements `OpenDataPlugin` and remains a thin facade.
Provider configuration and orchestration belong in the provider root; acquisition in `extract`;
normalisation and validation in `transform`; SQL and transactions in `load`;
cleanup and post-processing in the root finalisation class.

A plugin execution object and its mutable working state are thread-confined.
Plugins MUST NOT share a JDBC connection or mutable run state across tasks.

## JDBC and files

- Connections, statements, result sets and streams MUST use deterministic
  cleanup.
- The repository or load component that borrows a connection owns commit,
  rollback and restoration of connection state.
- Data values MUST use prepared-statement parameters.
- SQL identifiers derived from configuration MUST be allow-list validated before
  interpolation.
- Downloads MUST use explicit timeouts, bounded sizes where practical and
  temporary files before atomic or replacement moves.

## Errors and metrics

Provider failures propagate to the framework boundary for contextual logging and
audit. Do not catch an exception merely to log and rethrow without adding useful
context.

`PluginMetrics` values MUST be non-negative and accurately distinguish records
read, inserted, updated and skipped. A dry run MUST avoid persistent side effects
and database access unless the contract explicitly provides a read-only
resource.

## Source documentation

Every production package MUST include `package-info.java`. All named types,
fields, constants, methods and constructors, including non-public and test
source declarations, MUST follow the [documentation standard](documentation-standard.md).
Explicit documented constructors preserve the existing accessibility and
construction behaviour. Record components and generic parameters require
applicable tags. Do not copy obsolete version text into new class comments.

## Formatting and automated checks

Use UTF-8, four spaces and no tab characters. Keep methods focused, use
descriptive names and prefer explicit control flow over hidden side effects.
Checkstyle, SpotBugs and dependency analysis are strict Maven verification
gates. PMD rules exist but are not bound to the active verify lifecycle.
The source documentation audit and strict aggregate Javadoc are separate
mandatory documentation gates.
