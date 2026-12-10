# Refactoring plan and approval register

**Baseline:** `367e96019035017e22206ef9fd1c966d3b4e3561` (main)  
**Target:** 4.5.0 — ADR-0069 Phase 6.0  
**Status:** Approved by maintainer (except P6-008); staged implementation in progress.  
**Date:** 10 December 2026

Review each row independently. Set decision to Approved, Rejected, Deferred or Amend; blank/Proposed is not approval. Retain rejected entries and reasons. Implemented/Verified are subsequent states, never implied by approval. No Java change until approval AND source/call-site/test verification. Amendments require renewed approval.

| ID | Proposal | Evidence / risk | Recommendation | Decision | Reviewer notes |
|---|---|---|---|---|---|
| P6-001 | Consolidate compatible text validation via API ValidationRules | Source confirmed; medium: null, trim/strip, messages | Approve only behaviour-preserving subset | Approved | Approved |
| P6-002 | Common three-count persistence result | Source confirmed; medium: Octopus negative counts, public type changes | Amend/assess caller compatibility | Approved | Approved |
| P6-003 | API SHA-256 validation primitive | Source confirmed; medium: exception contract | Approve preserving behaviour | Approved | Approved |
| P6-004 | Retain thin processed-file repositories | Already shared SQL; low | Retain | Approved | Approved |
| P6-005 | Retain distinct metadata records | Source confirmed; domain distinctions | Retain | Approved | Approved |
| P6-006 | Compare SQL identifier validation | Candidate; security-sensitive | Investigate only | Approved | Approved |
| P6-007 | Retain application identity facade | ADR documents delegation | Retain; test packaging | Approved | Approved |
| P6-008 | Audit remaining timeout/directory/default literals | Historical implementation documented | Investigate only | Deferred | Deferred |
| P6-009 | Review Ofgem payment enum mapping | Candidate; domain semantics | Investigate only | Approved | Approved |
| P6-010 | Audit Maven metadata | POM paths confirmed; contents not reviewed | Investigate only | Approved | Approved |
| P6-011 | Flatten provider-local model/validate subpackages | Tree confirms remaining nested packages; ADR protects shared family hierarchies | Assess move impact first | Approved | Approved |

## Implementation sequence after approval
1. Establish tests for current semantics (including null, Unicode whitespace, invalid hashes, negative and overflow counts).
2. Apply P6-001/003 as isolated changes if approved; verify exact exceptions and messages.
3. Assess caller references for P6-002 before replacing any record; no accidental change to counts.
4. Review P6-006–011 individually; produce detailed evidence and renewed approval for any actual change.
5. Run strict Maven verification, Javadoc and documentation builds, provider dry-runs and maintainer live integration checks. No database migration without independent approval.

## Coverage gate
This is a first review pack, not a completed exhaustive semantic audit. Source inventory and exact Javadoc signature groups are complete for retrieved inputs; full source bodies, private methods, literals, resources, imports, POM contents and caller graphs remain to be audited. No proposal is represented as implemented or verified.

## Batch allocation (10 December 2026)

| Batch | Proposals | Status |
|---|---|---|
| 6.1 | P6-001, P6-003; parsing review | Implemented subset; verification pending |
| 6.2 | P6-002, P6-004, P6-005 | Approved, pending |
| 6.3 | P6-006 | Approved investigation |
| 6.4 | P6-009 | Approved investigation |
| 6.5 | P6-007, P6-010 | Approved, pending |
| 6.6 | P6-011 | Approved assessment |
| 6.7 | Final regression, dependencies, docs and Javadoc | Pending |
| Deferred | P6-008 | No implementation |

### Batch 6.1 implementation
API ValidationRules owns two explicit legacy text contracts and SHA-256 normalisation. Core SourceFileMetadata, API PluginDescriptor and four provider records delegate while preserving caller messages, null behaviour, trim order and digest requirements. ConfigurationValidation already delegates; InitialisationRequest retains strip and password rules. ExtractedOctopusStatement does not gain stricter hash validation. Regression tests cover null, Unicode whitespace, control characters and SHA-256. Core and Common remain independent.

Parsing review: ApplicationPropertyValues returns typed defaults without conversion and catches RuntimeException; PluginPropertyValues parses textual defaults, supports checked ValueParser exceptions and uses different missing-value/diagnostic rules. Both already use API PropertyParsers for booleans. CsvFields and NesoCsv already share generic nullable conversion; NESO comma/null rules are local. No new single-caller abstraction or parser behavioural change in this batch. Further source/call-site review needed to identify safe parsing consolidation.

Maven, SpotBugs, Checkstyle and Javadoc generation have not been run. Batch 6.1 is not verified; regenerate Javadoc after successful build. Maintainer approval recorded in ea5d544.
