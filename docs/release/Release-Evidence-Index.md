# Release Evidence Index

**Candidate:** OpenData 4.6.0  
**Commit:** `<commit-sha>`  
**Reviewer:** `<name>`  
**Decision date:** `<date>`

| Gate | Evidence location | Result | Reviewer/notes |
|---|---|---|---|
| Clean source/version consistency | `<path-or-link>` | Not run | |
| JDK 27+ Maven build and tests (release 24) | `<path-or-link>` | Not run | |
| JDK 27 package and provisional Java 25 runtime smoke tests | `<path-or-link>` | Not run | |
| Static analysis/coverage | `<path-or-link>` | Not run | |
| Dependency/licence inventory | `<path-or-link>` | Not run | |
| Final source audit | `<path-or-link>` | Not run on final candidate | Earlier owner report: 527 files, 3,760 declarations, zero findings |
| Fresh strict unified Javadoc and type-link validation | `<path-or-link>` | Not run on final candidate | Earlier successful aggregate and regenerated output committed in `1d1ad69` |
| Separate API-only example/template compilation | `<path-or-link>` | Not run | |
| JavaFX GUI acceptance checklist | `<path-or-link>` | Not run | |
| GUI screenshot set (25 images) | `<path-or-link>` | Not run | |
| Windows CHM and JavaFX Help fallback | `<path-or-link>` | Not run | |
| Clean SQL install/reinstall | `<path-or-link>` | Not run | |
| Registration, registry lifecycle and encrypted restart | `<path-or-link>` | Not run | |
| SQL TLS and least privilege | `<path-or-link>` | Not run | |
| Ofgem acceptance | `<path-or-link>` | Not run | |
| OpenMeteo acceptance | `<path-or-link>` | Not run | |
| Octopus write/idempotency/archive | `<path-or-link>` | Not run | |
| Octopus Adjustment acceptance | `<path-or-link>` | Not run | |
| Electric Demand and Electric Supply acceptance | `<path-or-link>` | Not run | |
| Unicode/decimal live JDBC and collation checks | `<path-or-link>` | Not run | |
| JUL bridges, UTF-8 log readback and presentation | `<path-or-link>` | Not run | |
| All-plugin dry-run and Octopus isolation | `<path-or-link>` | Not run | |
| Novice User Guide walkthrough (first-run to successful public-data Execute) | `<path-or-link>` | Not run | |
| Documentation validation/manual build | [D06 owner evidence](../development/adr-0075-p11-d06-validation-evidence.md) | Passed (owner report) | All 20 outputs; zero validation errors/warnings; five DOCX files, 220 table grids, five code styles; final visual review pending |
| PlantUML render/visual inspection | `<path-or-link>` | Not run | |
| Archive secret/privacy review | `<path-or-link>` | Not run | |
| Checksums/publication verification | `<path-or-link>` | Not run | |

## Waivers

| ID | Blocker | Risk owner | Compensating control | Review/expiry | Approval |
|---|---|---|---|---|---|
| `<id>` | `<description>` | `<owner>` | `<control>` | `<date>` | `<decision>` |

An empty evidence location is not a pass. Keep sensitive logs and configuration in
restricted release records, not in public archives.
