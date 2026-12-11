# OpenData 4.5.0 release record

**Date:** 11 December 2026  
**Status:** Release baseline prepared; verification pending.  
**Target tag:** v4.5.0 (not created).

All five Maven subprojects and parent are version 4.5.0. Full build requires JDK 27 and Maven 3.9+; compiler release 24. Six independently executable providers in the Plugins JAR; executable launcher JAR assembles Core, Common and Plugins. No new dependency edges.

## Changes
- ADR-0069: shared application identity, retry/timeout configuration, parsing, filesystem operations, persistence counts, SQL identifier validation and four-package provider layout.
- ADR-0070: configuration catalogue, export, synchronisation, backup/recovery and supported Settings operations; verify against a disposable database before use.
- Core inherits parent jsoup 1.24.1, SpotBugs 4.10.5.0, Enforcer 3.7.0 and JaCoCo 0.8.16.
- Removed or relocated public helpers require external callers to update imports and rebuild; provider registration IDs and implementation entry points remain stable.

## Acceptance
- [ ] Strict clean Maven verify and install; review Surefire, JaCoCo, Checkstyle, SpotBugs and dependency analysis.
- [ ] Review [test ownership inventory](../development/test-ownership-4.5.0.md), add missing behavioural tests where appropriate and record justified exemptions.
- [ ] Generate and inspect aggregate and module Javadoc, refresh checked-in Javadoc.
- [ ] Validate documentation, render diagrams, build all five manuals and replace outstanding screenshot placeholders.
- [ ] Review resolved dependency licences and approve or replace preview JDBC driver.
- [ ] Exercise all six provider dry runs, representative write runs, rollback, idempotency, disposable database setup and configuration backup/recovery.
- [ ] Verify GUI, Help, launcher and version in About, logs and HTTP User-Agent.
- [ ] Inspect secrets and release artefacts; merge reviewed branch to main, then tag verified commit.

No executed acceptance result is asserted by this record.
