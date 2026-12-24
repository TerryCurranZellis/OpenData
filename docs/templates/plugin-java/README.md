# Java Plugin Template

**Document ID:** TEMPLATE-PLUGIN-JAVA-001
**Version:** 4.6.0  
**Status:** Current 4.6.0 documentation
**Baseline date:** 15 August 2026  

---

Copy the `example` package into
`src/main/java/com/towermarsh/opendata/plugin`, rename it to the provider ID and
replace every `Example` symbol.

## Required framework use

New plugins must begin with the shared 4.6.0 infrastructure:

- `PluginPropertyValues` for typed registered properties;
- `DataValues` for domain-independent rules;
- `SqlNames` when configuration controls SQL identifiers;
- `JdbcTransactionTemplate` for write transactions;
- `JdbcBatchExecutor` for parameterised batches; and
- `JdbcUpsertExecutor` only when record-by-record exists/insert/update is the
  correct provider strategy.

Do not copy private parsing or transaction helpers from an existing provider.
Keep provider defaults, business validation, SQL and natural keys in the new
plugin.

## Template stages

- `ExamplePlugin` is the thin framework entry point;
- the root owns typed configuration, initialisation, orchestration and finalisation;
- `extract` downloads and obtains the source representation;
- `transform` creates immutable records and enforces provider and cross-record rules;
- `load` applies dry-run policy and delegates to the repository;
- root finalisation owns cleanup/archive/reporting.

`ExampleConfiguration` demonstrates shared URI/path/duration/long parsing.
`ExampleLoader` demonstrates a transaction and insert batch. Replace the example
schema/table/columns and decide whether insert-only, set-based staging or typed
upsert is correct for the provider.

## API documentation rule

Document all types, fields, constructors, methods and package descriptors;
preserve `@since`, use the introduction release for new APIs and `@version 4.6.0`
for changed code. A retained obsolete public API must also include Java
`@Deprecated` and Javadoc `@deprecated`. Do not retain unused private methods as
deprecated wrappers.

## Completion checklist

1. add complete registration properties and registry index entry;
2. add ordered SQL, constraints, indexes and least-privilege grants;
3. replace placeholder source/transform/load logic;
4. add unit and live SQL Server tests;
5. add plugin/user/reference documentation, diagrams and source notices;
6. register the plugin before ordinary database-backed execution; and
7. run Maven and documentation validation.

See [Adding a plugin](../../guides/adding-a-plugin.md) and the
[shared validation/JDBC reference](../../reference/shared-validation-and-jdbc-reference.md).

## Compilation and scope

This is documentation-only source, not a registered production provider.
Compile it separately against the API module alone using the commands in
[Local Build, Test and Run](../../development/local-build-test-run.md).
Do not compile the compact example and structural template together: they
intentionally share the example package and class names. The structural
template uses the provider root plus extract, transform and load packages.
Supply a documented `RegisterPlugin`, complete properties and actual SQL
schema before registration; the placeholder endpoint and SQL are not a live
installation. The template illustrates an NVARCHAR(200) Value column and
national JDBC binding; adapt validation to the real provider schema. The
compact in-memory text example is for small synthetic responses only. Use
bounded staged downloads for larger sources. No new provider is installed by
copying or compiling these documentation examples.
