# First-run initialisation architecture

**Document ID:** ARCH-030  
**Version:** 4.6.0  
**Status:** Implemented source, environment verification pending  
**Baseline date:** 10 November 2026  
**Compiler release:** 24; build JDK 27+; provisional runtime minimum 25

## Flow and boundaries

`OpenData.main` reads `init` from `ApplicationBootstrapPropertiesLoader`
**before** accessing secrets or SQL Server. With `init=true` it launches JavaFX for ordinary invocations; configuration-management commands are dispatched separately. `OpenDataGuiApplication.start` then
shows `InitialisationWizard` instead of the normal splash/main window.

JavaFX form validation produces immutable `InitialisationRequest`. A background
JavaFX `Task` calls `InitialisationService.initialise`, which performs:

1. `PluginRegistrationResolver` + `PluginConfigurationDirectoryScanner`:
   resolve/validate packaged and external plugin definitions before network I/O.
2. `InitialisationService.prepareKey`: create or validate a 32-byte Base64 key
   file. No overwrite is permitted.
3. `SqlServerInitialiser.initialise`: use temporary administrator SQL connections
   to create the database, SQL login, and core tables from resource copies of
   `sql/setup/002-create-core-schema.sql`,
   `003-create-configuration-store.sql`, `003a-create-plugin-registry.sql`
   and `006-create-plugin-run-audit.sql`, using the API `SqlScriptExecutor` resource loader and executor (which delegates GO
   splitting to `SqlBatchParser`). Core alone replaces the original literal `USE [OpenData];`
   directive for a custom database name. Fresh creation explicitly retains
   `Latin1_General_CI_AS`; existing databases are not migrated by ADR-0075.
   The administrator connection remains caller-owned.
4. The shared registration service captures SQL configuration and plans insert-only
   seeding from the release catalogue; existing configuration is retained and
   backed up before any changes.
5. The administrator installs schemas for new plugins only. The guarded snapshot
   store locks, compares and verifies the captured baseline and inserts missing
   application settings and new disabled registry definitions in one transaction.
6. The service reads committed configuration and publishes a verified encrypted
   initial backup, including on a no-change retry. Only then does
   `ApplicationBootstrapPropertiesLoader.completeInitialisation` write the
   bootstrap and clear `init`.
7. JavaFX **Finish** loads the main application view; no plugin execution.

The `setup` package is in `opendata-core`; no plugin depends on it. API owns
shared plugin, database and exception contracts. Core does **not** depend on provider implementations. The retired Common
module is absent. The `opendata-launcher` assembles Core and Plugins with
API transitively and supplies packaged plugin resources at runtime. The Core
JPMS descriptor declares JavaFX requirements and opens the GUI package to
`javafx.fxml` for controller injection.

## Failure semantics

Database DDL is idempotent where possible, but creation of server principals,
core tables and individual plugin schemas is not a single transaction. On any
failure, the writable flag remains `init=true` and the user can retry after
examining the SQL state. Administrator credentials are not persisted.

## Compatibility and planned hardening

`ApplicationBootstrapPropertiesLoader` is the active bootstrap loader. ADR-0069 removes the superseded Phase-1 configuration service and bootstrap model.
The old AES key file JVM/environment locations are deprecated and should be
replaced by the file setting `security.aes-key-file`.

The current compiler release is 24 and the build JDK is 27+. Strict release
verification and fresh installation remain acceptance gates.
Live SQL Server and JavaFX integration still need a supported Windows desktop
verification. See [first-run screenshot list](../development/gui-screenshot-plan.md)
and [initialisation sequence PUML](../diagrams/source/first-run-initialisation-sequence.puml).
