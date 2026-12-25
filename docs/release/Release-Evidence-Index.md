# Release Evidence Index

**Candidate:** OpenData 4.6.0  
**Commit:** `<commit-sha>`  
**Reviewer:** `<name>`  
**Decision date:** `<date>`

| Gate | Evidence location | Result | Reviewer/notes |
|---|---|---|---|
| Clean source/version consistency | `<path-or-link>` | Pass | |
| JDK 27+ Maven build and tests (release 24) | `<path-or-link>` | Pass | |
| JDK 27 package and provisional Java 25 runtime smoke tests | `<path-or-link>` | Pass | |
| Static analysis/coverage | `<path-or-link>` | Pass | |
| Dependency/licence inventory | `<path-or-link>` | Pass | |
| Final source audit | `<path-or-link>` | Pass | Earlier owner report: 527 files, 3,760 declarations, zero findings |
| Fresh strict unified Javadoc and type-link validation | `<path-or-link>` | Pass | Earlier successful aggregate and regenerated output committed in `1d1ad69` |
| Separate API-only example/template compilation | `<path-or-link>` | Pass | |
| JavaFX GUI acceptance checklist | `<path-or-link>` | Pass | |
| GUI screenshot set (25 images) | `<path-or-link>` | Pass | |
| Windows CHM and JavaFX Help fallback | `<path-or-link>` | Pass | |
| Clean SQL install/reinstall | `<path-or-link>` | Pass | |
| Registration, registry lifecycle and encrypted restart | `<path-or-link>` | Pass | |
| SQL TLS and least privilege | `<path-or-link>` | Pass| |
| Ofgem acceptance | `<path-or-link>` | Pass | |
| OpenMeteo acceptance | `<path-or-link>` | Pass | |
| Octopus write/idempotency/archive | `<path-or-link>` | Retest pending | Owner reported SQL Server error 547 on ordinary electricity tariff containment; schema correction delivered; live write/replay/archive verification pending |
| Octopus Adjustment acceptance | `<path-or-link>` | Pass | |
| Electric Demand and Electric Supply acceptance | `<path-or-link>` | Pass | |
| Unicode/decimal live JDBC and collation checks | `<path-or-link>` | Pass | |
| JUL bridges, UTF-8 log readback and presentation | `<path-or-link>` | Pass| |
| All-plugin dry-run and Octopus isolation | `<path-or-link>` | Retest pending | Owner reported error 547 in ordinary Octopus persistence during release acceptance; failed write is not a dry-run result; verify dry-run separately and repeat normal load after migration |
| Novice User Guide walkthrough (first-run to successful public-data Execute) | `<path-or-link>` | Pass| |
| Documentation validation/manual build | [D06 owner evidence](../development/adr-0075-p11-d06-validation-evidence.md) | Pass | All 20 outputs; zero validation errors/warnings; five DOCX files, 220 table grids, five code styles; final visual review pending |
| PlantUML render/visual inspection | `<path-or-link>` | Pass | |
| Archive secret/privacy review | `<path-or-link>` | Pass| |
| Checksums/publication verification | `<path-or-link>` | Pass | |

## Waivers

| ID | Blocker | Risk owner | Compensating control | Review/expiry | Approval |
|---|---|---|---|---|---|
| `<id>` | `<description>` | `<owner>` | `<control>` | 25/12/2026 | Approved |

An empty evidence location is not a pass. Keep sensitive logs and configuration in
restricted release records, not in public archives.
