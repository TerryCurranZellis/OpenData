# Refactoring plan and approval register

**Baseline:** `367e96019035017e22206ef9fd1c966d3b4e3561` (main)  
**Target:** 4.5.0 — ADR-0069 Phase 6.0  
**Status:** Draft for review; no implementation authorised.  
**Date:** 10 December 2026

Review each row independently. Set decision to Approved, Rejected, Deferred or Amend; blank/Proposed is not approval. Retain rejected entries and reasons. Implemented/Verified are subsequent states, never implied by approval. No Java change until approval AND source/call-site/test verification. Amendments require renewed approval.

| ID | Proposal | Evidence / risk | Recommendation | Decision | Reviewer notes |
|---|---|---|---|---|---|
| P6-001 | Consolidate compatible text validation via API ValidationRules | Source confirmed; medium: null, trim/strip, messages | Approve only behaviour-preserving subset | Proposed | Approved |
| P6-002 | Common three-count persistence result | Source confirmed; medium: Octopus negative counts, public type changes | Amend/assess caller compatibility | Proposed | Approved |
| P6-003 | API SHA-256 validation primitive | Source confirmed; medium: exception contract | Approve preserving behaviour | Proposed | Approved |
| P6-004 | Retain thin processed-file repositories | Already shared SQL; low | Retain | Proposed | Approved |
| P6-005 | Retain distinct metadata records | Source confirmed; domain distinctions | Retain | Proposed | Approved |
| P6-006 | Compare SQL identifier validation | Candidate; security-sensitive | Investigate only | Proposed | Approved|
| P6-007 | Retain application identity facade | ADR documents delegation | Retain; test packaging | Proposed |Approved |
| P6-008 | Audit remaining timeout/directory/default literals | Historical implementation documented | Investigate only | Proposed | Deferred |
| P6-009 | Review Ofgem payment enum mapping | Candidate; domain semantics | Investigate only | Proposed | Approved |
| P6-010 | Audit Maven metadata | POM paths confirmed; contents not reviewed | Investigate only | Proposed | Approved |
| P6-011 | Flatten provider-local model/validate subpackages | Tree confirms remaining nested packages; ADR protects shared family hierarchies | Assess move impact first | Proposed | Approved |

## Implementation sequence after approval
1. Establish tests for current semantics (including null, Unicode whitespace, invalid hashes, negative and overflow counts).
2. Apply P6-001/003 as isolated changes if approved; verify exact exceptions and messages.
3. Assess caller references for P6-002 before replacing any record; no accidental change to counts.
4. Review P6-006–011 individually; produce detailed evidence and renewed approval for any actual change.
5. Run strict Maven verification, Javadoc and documentation builds, provider dry-runs and maintainer live integration checks. No database migration without independent approval.

## Coverage gate
This is a first review pack, not a completed exhaustive semantic audit. Source inventory and exact Javadoc signature groups are complete for retrieved inputs; full source bodies, private methods, literals, resources, imports, POM contents and caller graphs remain to be audited. No proposal is represented as implemented or verified.
