# Compact Example Plugin

**Document ID:** EXAMPLE-PLUGIN-001  
**Version:** 4.6.0  
**Status:** Copyable API example; not compiled by Maven  
**Baseline date:** 15 August 2026  

---

This directory is a compact example of the Version 3.0.0 plugin API,
registration properties and safe dry-run behaviour. It deliberately keeps helper
classes in one package so the reflection/configuration contract is easy to see.

For a production plugin, use the
[structural Java template](../../templates/plugin-java/README.md), which shows
the required five-stage package architecture.

## Use

1. Copy the Java package into `opendata-plugins/src/main/java`.
2. Copy `example.properties` into `opendata-plugins/src/main/resources/config/plugins`.
3. Append `example` to the existing consolidated `index.properties`.
4. Keep the launcher as the runtime assembly; do not add a provider dependency to Core.
5. replace the placeholder endpoint and transformation;
6. implement a real transactional repository before write mode;
7. add tests and SQL; and
8. register the plugin before ordinary execution.

The example repository deliberately throws in write mode. Dry run can exercise
configuration, extraction and transformation without reporting false database
success.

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
