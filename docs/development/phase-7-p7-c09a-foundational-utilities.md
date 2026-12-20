# ADR-0071 — P7-C09A: Foundational date/time and file utilities

Target Java source documentation version: 4.5.1. Maven reactor version remains 4.5.0.

## Ownership

Move DateTimeParsers and FileOperations and their three existing regression test classes from Common to the already exported API foundation package, as prescribed by ADR-0071 Phase 7.1. Both are JDK-only and are used by API, Core and providers; locating them in Core would violate the existing dependency boundary. Remove the old util descriptor and update the API descriptor. No third-party dependencies are introduced.

## Temporal conversion

Retain flexible strict UK/NESO formats and UTC fallback for local NESO timestamps. Add ISO-only date, time, local date-time and instant entry points without trimming or accepting other formats; these preserve configuration and authenticated backup contracts. Add year-month and HTTP RFC 1123 parsing and generic formatting with an explicit formatter. Centralise log timestamp, log filename timestamp and GUI last-run display formats, preserving the existing precision, UK GUI locale and explicit zone conversion. API property validation, HTTP Retry-After dates, Core logging/GUI, configuration backup/catalogue timestamps, OpenMeteo request dates and daily values, Ofgem month ranges, Octopus statement dates and NESO transforms/settings use the shared utility. Provider-specific patterns remain provider-owned; native temporal arithmetic, Clock usage, typed JDBC values, duration formatting and ordinary diagnostic rendering are not replaced with strings or forced into one global format. Historical source/documentation examples are not rewritten wholesale.

## File operations

Preserve fileName, SHA-256, file listing/counting and moveAll archive behaviour. Add generic directory-entry listing, encounter-order regular-file listing, completed-path publication with atomic overwrite fallback and no-replace mode, and child-before-parent deletion of caller-owned temporary trees without following symbolic links. Core configuration scanning, log selection, parser filename extraction, download staging, bootstrap writes, backup/catalogue publication and export cleanup use the shared helpers. Ofgem's duplicate localFileName helper is retired. Octopus source scans/archives and NESO temporary-tree cleanup share API operations. Octopus's legacy statement discovery retains its filename-based entry-selection rule and stable date ordering. Do not wrap every low-level Files call: resource ownership and specialized streaming, atomic CREATE_NEW writers, file existence checks, security-sensitive backup staging and error translation remain with their existing callers.

## Verification and next step

Existing tests are relocated to API (JUnit only), with additional strict ISO, RFC date, time-zone/display formatting, overwrite protection and tree cleanup tests. Module boundary test checks single API ownership and empty Common source. Plugin compile dependency on Common is removed; Common's POM has no dependencies. A tracked empty source-directory marker permits existing boundary tests to traverse it on clean checkouts. Parent reactor and launcher runtime assembly still retain the empty module temporarily; removal and active packaging/documentation reconciliation are deliberately P7-C09B. Empty-module packaging may report a harmless empty JAR/no sources notice until retirement. No schema or artifact-version changes.

Default-branch code search identified candidate callers; the identified production files were read at the actual ADR branch revision before editing. No exhaustive branch-wide source grep, Maven, Checkstyle, SpotBugs or live tests were executed in the editing environment. Local clean install, logging/GUI, configuration backup/recovery, plugin dry runs and filesystem regression tests are acceptance gates. Review any remaining explicit date/time conversions or file-operation duplication during final regression. Generated Javadoc remains pending reconciliation.
