# Plugin Package Architecture

**Document ID:** STD-PLUGIN-PACKAGE-001
**Version:** 4.6.0  
**Status:** Current version 4 documentation
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

Every provider plugin belongs below:

```text
com.towermarsh.opendata.plugin.<plugin-id>
```

![Plugin development lifecycle](../diagrams/generated/plugin-development-lifecycle.svg)

## Required ownership

| Location | Responsibility |
|---|---|
| plugin root | `OpenDataPlugin` facade, stable plugin ID, registration, typed configuration, initialisation, stage orchestration and finalisation |
| `extract` | Obtain source files/responses and decode source representation |
| `transform` | Convert extracted values into immutable provider records and validate responses and record sets |
| `load` | Provider SQL, natural keys, idempotency, locks and load counts |

The root class exposes a public constructor accepting
`com.towermarsh.opendata.config.model.PluginDefinition` because
`ReflectionPluginFactory` tries that constructor first. A public no-argument
constructor is only appropriate for a genuinely configuration-free plugin.

## Shared framework ownership

Provider packages use, rather than duplicate, framework mechanics:

| Shared package | Permitted responsibility |
|---|---|
| API `validation`, `foundation` | Typed property conversion, reusable value rules, SQL identifiers, formatting and Unicode handling |
| API `database` | Transaction, cleanup, batching and typed upsert execution |
| API `parsing`, `transport` | Service contracts; Core supplies library-backed implementations |
| API `plugin` | Execution contracts, context, audit contract and metrics; Core owns registry and orchestration |

A provider must not create local general-purpose string, number, boolean, date,
duration or path parsers when the shared validation package already provides the
behaviour. Provider-specific formats may use `DataValues.Parser<T>`.

The `load` package owns provider SQL and policy but normally delegates connection
and transaction mechanics to `JdbcTransactionTemplate`. It may use
`JdbcBatchExecutor` or typed `JdbcUpsertAdapter` implementations when those
patterns match the data. Set-based and replacement repositories remain explicit.

## Stage rules

- The root initialisation class controls stage order and calls the root finalisation class from a `finally` block
  when cleanup must occur after both success and failure.
- `extract` may use shared download and parser infrastructure but owns
  provider-specific source interpretation.
- `transform` has no database side effects.
- `load` is the only stage that writes provider data.
- Finalisation must not conceal the primary failure. If archive movement follows a
  committed database transaction, the operational consequence must be
  documented.
- dry run returns accurate read/skipped metrics; a load stage may count rows
  but must not perform provider persistence or archive movement.

## Dependencies

Provider packages may depend on shared framework packages. Shared framework
packages must not depend on a provider. One provider plugin must not directly
depend on another provider plugin.

Shared JDBC classes must not infer provider table names, columns, natural keys or
mappings from reflection. Configured SQL identifiers must pass
`SqlNames`; data values use prepared-statement parameters.

## Public API lifecycle

Preserve the introduction release in `@since`. New 4.6.0 APIs use
`@since 4.6.0` and changed types use `@version 4.6.0`. Follow the
[documentation standard](documentation-standard.md) for all declarations.

A retained obsolete public procedure uses both Java `@Deprecated` and Javadoc
`@deprecated`, with a named replacement. Private helpers with no external
callers are removed rather than retained as deprecated dead code.

## Exceptions

Plugins do not create an unrelated parallel exception hierarchy. Provider code
may throw meaningful Java or shared OpenData exceptions; the framework
`PluginExceptionHandler` adds plugin identity at the execution boundary.

## Package boundaries

Do not create separate `initialise`, `finalise`, `config` or `download` packages. Put configuration and lifecycle classes in the provider root, source acquisition in `extract`, data manipulation in `transform`, and persistence in `load`. Keep the existing shared `plugin.electric` and `plugin.octopus.common` package hierarchies intact. Tests mirror their production owners. See [ADR-0068](../decisions/ADR-0068-simplified-plugin-package-structure.md).
