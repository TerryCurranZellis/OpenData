# ADR-0071 — P7-C09B: Retire OpenData Common

Target Java documentation version: 4.5.1. Maven artifact version remains 4.5.0.
Owner accepted the P7-C09A utility relocation and authorised Common retirement.

## Implementation

Remove the two remaining tracked Common files (POM and empty source marker), the root reactor module and managed dependency, and the Launcher's runtime dependency. Plugins already ceased depending on Common in P7-C09A. The remaining four modules are API, Core, Plugins and Launcher. API depends on no sibling module; Core and Plugins each depend only on API; Launcher may assemble the other three. Core's module descriptor retains its existing API requirement. No provider logic, SQL, third-party dependency versions, schema or quality-gate changes.

Release workflow collects the four current production JARs, including the Launcher, instead of the retired Common JAR. The Windows packaging script already resolves runtime dependencies from Launcher into a cleaned staging directory, so it needs no change. Documentation scripts and manifests checked for explicit Common references contain no such build references. CI Javadoc checks now include relocated foundational and transaction classes. Apache Commons libraries are unaffected.

ModuleBoundariesTest checks exactly four reactor modules, rejects the retired POM, uses explicit internal dependency allowlists for all four projects, checks API/Core JPMS requirements and keeps existing parser, transport and JDBC ownership checks. It no longer traverses a removed source directory. The retired package import checks remain, including static imports. The test deliberately permits an untracked old Common directory containing only build outputs, since Git does not delete ignored target directories.

README, current architecture/dependency guidance, repository and development documentation, selected diagram sources, migration plan and ADR register updated. Baseline inventories and historical ADRs remain evidence of earlier architecture. Generated Javadoc, SVG diagrams and any additional stale historical/current prose will be reconciled during final documentation validation. The current changes were reviewed by reading identified build, script and documentation files; no exhaustive branch-wide text search or Maven execution was performed.

## Acceptance

Run `git pull --ff-only`, then `mvn clean install` and verify the reactor lists only API, Core, Plugins and Launcher (plus the parent). Confirm launcher runtime dependency tree contains no opendata-common and run provider smoke tests and Windows packaging when appropriate. Remove the old NetBeans project from the workspace; optionally delete only its verified obsolete local build-output directory and cached artifact. Root Maven clean cannot clean the retired module because it is no longer part of the reactor. No need to purge the entire Maven cache.

Local Maven, quality gates, runtime/packaging and documentation generation remain acceptance steps. P7-C10 PDF and P7-C11 validation follow C09B; full regression and documentation reconciliation remain Phase 7.11.
