# ADR-0071 — P7-C08: Consolidate SQL script execution

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0. P7-C01 through P7-C07 have been validated by the owner.

## Ownership and resource lifecycle

API owns SqlScriptExecutor in com.towermarsh.opendata.database. The shared readResource method reads UTF-8 SQL resources using the caller-supplied class loader and closes the stream. Missing resources use FileNotFoundException; other I/O failures propagate as IOException. The existing executeResource method translates resource and JDBC errors to DatabaseAccessException and borrows one connection after successfully reading the resource. It closes that borrowed connection even on failure.

The execute(Connection, String, String) entry point uses the existing SqlBatchParser, runs each executable batch in order with a separately scoped Statement, stops on the first failure, and preserves the batch number, script name, SQL state, vendor code and original SQLException. It never closes the caller's connection or commits, rolls back or changes auto-commit. Earlier successfully executed batches are not implicitly undone; the caller's transaction policy governs them. No retry or database schema changes.

## Administrative setup

SqlServerInitialiser delegates resource loading and script execution to the shared API utility, retaining its ordered core scripts, temporary administrative connections, custom database-name substitution of the exact original USE [OpenData]; directive, exception translation and independent database/login/user creation and grants. Core setup batch diagnostics now use the shared format with a Core SQL resource label and retain the driver SQL state and error code. No administrative password is persisted or passed to the script executor. The setup connection remains open across all four scripts until Core closes it.

## Plugin registration

SqlResourcePluginRegistrar is relocated from Common into the API database package and changed from an abstract base class to an interface extending PluginRegistrar with a default register method. The six existing public RegisterPlugin classes retain their public no-argument constructors, plugin identifiers and resource paths, and now supply pluginId and scriptResource methods. The default method uses the implementing class's class loader, logs via java.util.logging, and retains provider-specific error translation. API adds the JDK java.logging module requirement, not a third-party dependency. This intentionally avoids carrying the old extensible constructor's SpotBugs suppression into API. External extensions of the former Common class must migrate their source and recompile. No third-party library or Maven module dependency changes.

The old two Common classes and parent package descriptor are removed; common.database.jdbc remains for P7-C09. The CI aggregate Javadoc page check now expects the API locations. Current registration guidance, first-run architecture and registration sequence diagram source are updated; historic inventories remain unchanged.

## Acceptance

Core SqlScriptExecutorTest retains the earlier parser regression and adds mocked JDBC execution order, fail-fast diagnostics, UTF-8 resource loading, missing/unreadable resource handling, statement/connection ownership and failure cleanup tests. Launcher SqlResourceRegistrationTest checks all six conventional hooks, resource resolution and actual shared script execution with JDK-only JDBC proxy test doubles (no new Launcher Mockito dependency). ModuleBoundariesTest confirms sole API ownership. Existing SqlBatchParser tests are unchanged; standalone GO only is supported (no GO repeat counts or SQLCMD commands).

Local Maven clean install, Checkstyle, SpotBugs, Javadoc generation and documentation validation remain required. Validate first-run setup against a disposable blank SQL Server database (including a non-default database name), then verify re-running schema registration is safe and idempotent. Dry runs do not verify DDL. Generated Javadoc and rendered diagrams will be reconciled later.
