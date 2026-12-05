# ADR-0064 — Consolidate provider implementations in one JAR

**Documentation version:** 4.0.0  
**Status:** Accepted for implementation; build acceptance pending  
**Date:** 5 December 2026

## Context

The previous ADR-0062 layout produced eight provider artifacts for six executable
plugins. NESO and Octopus each had a separate support artifact. Distribution and
release management were unnecessarily fragmented.

## Decision

Use one `opendata-plugins` JAR, with separate provider Java packages and unchanged
stable IDs, configuration, registrar classes and SQL. Shared family-specific code
remains in `plugin.neso` and `plugin.octopus.common`. Cross-provider generic
processing belongs in API (contracts, validation) or Common (CSV, file and JDBC
utilities). Core retains its API-only dependency. The POM-only launcher assembles
the four JARs and executes integration tests. Supersedes ADR-0062.

The artifact release is 4.4.0. Documentation remains 4.0.0 until the version 5
major release. Explicit method/constructor parameters are final, local variables
are not final, and classes are final only where non-extension is intentional.

## Consequences

All six plugin definitions must be present in one catalogue resource. Packaging,
classpath discovery and GUI source discovery must be validated. Legacy provider
artifact directories must be removed when replacing the source tree. Live SQL
Server and Windows GUI acceptance remain mandatory.
