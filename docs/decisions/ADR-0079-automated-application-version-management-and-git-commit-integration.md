# ADR-0079: Automated application version management and Git commit integration

- **Status:** Proposed — owner requirements recorded; implementation pending
- **Date:** 25 December 2026
- **Initial baseline:** 4.6.0
- **First subsequent versioned commit:** 4.6.1
- **Decision owners:** OpenData maintainers
- **Affected modules:** All four Maven modules; development scripts, Git integration, documentation and release tooling
- **Related decisions:** ADR-0050 (application identity), ADR-0069 (centralised metadata), ADR-0071 (module architecture), ADR-0074 (Maven version governance), ADR-0075 (foundation and encoding), ADR-0076 (distribution).
- **Implementation prerequisite:** Accept the current 4.6.0 candidate and agree the one-time baseline commit and activation point before enabling automatic versioning. This ADR records policy only.

## 1. Context

OpenData uses Maven CI-friendly versioning: the root POM owns the
`revision` property and module coordinates resolve from it. At the reviewed
baseline `368333038e75a7fd0f557c1ac0d338da16719fae`, the revision is 4.6.0.
Application identity, runtime metadata and packaging already use the shared
version. The existing Update-Version.ps1 script accepts an explicit version,
rewrites Java Javadoc version tags across the tree and preserves UTF-8
encoding protections; it does not currently increment the Maven revision
or coordinate Git commits. Documentation configuration currently uses
projectVersion 4.6.0, and the document build checks it against the Maven
revision. That validation needs to be revised to compare major/minor only.

The owner wants every subsequent new commit to increment the patch level,
including commits made on feature branches. Major and minor version
changes remain deliberate owner decisions. Documentation must not include
the patch level. Source-level version tags must distinguish the last
change from the version in which a declaration was introduced.

## 2. Decision

### 2.1 Application version and increment rules

The application version is a numeric MAJOR.MINOR.PATCH triplet, with no
arbitrary patch ceiling. Keep the root POM revision as the single
authoritative committed application version. Do not add independent module
versions or change third-party dependency versions.

- Every newly created ordinary commit after activation increments PATCH
  by one from its parent version. This includes documentation-only,
  SQL-only, build-only, test-only and direct GitHub commits.
- The version change must be included in the same commit as the change
  that caused it; no second automatic version-bump commit.
- Builds, staging, pushes, pulls without new merge commits, checkouts and
  release tags do not increment the version.
- Only the owner authorises a new major/minor series. Its first commit is
  explicitly assigned MAJOR.MINOR.0 (e.g. 4.7.0); subsequent commits
  increment the patch from zero. This intentional series transition is the
  exception to ordinary patch incrementing.
- A failed or cancelled commit does not consume a version. Repeated
  preparation or a hook retry must be idempotent relative to the intended
  parent. No timestamp-derived or commit-count-derived patch calculation.
- Do not rewrite published history merely to assign new versions. Amend,
  rebase, cherry-pick and merge-conflict handling are specified in section 4.

Application, artifact and release-evidence versions retain all three
components. A new commit is a new development version, not necessarily
a published release. Releases and annotated tags still require owner
approval.

### 2.2 One-time source baseline

Before activation, normalise every current maintained Java source
declaration that carries an application Javadoc version tag to
`@version 4.6.0`. Inventory missing applicable type-level version tags
and complete them consistently. Include production and test source and
current maintained Java examples/templates; exclude generated Javadoc,
target directories, vendor files and historical snapshots. Record which
files are included.

Preserve existing @since tags exactly during baseline normalisation,
including historical introduction versions. Do not replace older since
values merely because the current version is 4.6.0. Do not rewrite
executable statements, copyright years or dependency versions.

The normalisation belongs to the accepted 4.6.0 baseline and occurs
before automatic incrementing starts. Agree whether to include it in the
last baseline commit before tagging or use an explicitly authorised
one-time baseline preparation commit; do not silently retag or rewrite
an already published release. Verify the final baseline and record its
commit SHA. The first subsequent ordinary versioned commit is 4.6.1.

### 2.3 Source Javadoc version policy after activation

- @version identifies the full application version of the most recent
  substantive change to that declaration/type or package. New or changed
  source types and applicable package-info documentation receive the
  current commit version, such as 4.6.1 or 4.6.2. Existing type-level
  version tags are updated in changed files; unchanged types and packages
  keep their last recorded version.
- @since records the introduction of a declaration or newly introduced
  contract. All new @since values within the 4.6 series are 4.6.0, not
  4.6.1, 4.6.2, etc. New declarations and changed declarations requiring
  a new since tag receive the current series baseline MAJOR.MINOR.0.
- Preserve pre-existing @since tags for existing declarations, including
  when their implementation changes. A changed declaration without a since
  tag that requires one under the adopted Javadoc standard receives
  4.6.0 (or the later series baseline). Do not overwrite a historical
  introduction date; this interpretation reconciles preservation of
  existing @since values with the owner's requirement for new/changed
  code to use the current series baseline.
- At an owner-approved transition to 4.7.0, newly introduced since tags
  become 4.7.0. Do not reset all existing source version or since tags
  when starting another series.
- Detect changes against the selected commit's parent/index rather than
  changing all Java files on every commit. Use declaration-aware analysis
  where a file contains multiple types. A pure version-tag rewrite or
  unchanged file must not trigger additional changes recursively.
- Do not confuse Javadoc source metadata with user/manual document
  versions. Javadoc @version retains its patch level by design; @since
  never increments with patches for new tags.

Example (a type introduced in an earlier release and a new method):

```java
/**
 * Example component.
 *
 * @since 4.1.0
 * @version 4.6.2
 */
public final class Example {
    /**
     * New operation.
     *
     * @since 4.6.0
     */
    public void newOperation() {
    }
}
```

### 2.4 Documentation version — major/minor only

Published manuals and documentation metadata use MAJOR.MINOR, e.g. 4.6,
not 4.6.0, 4.6.1 or 4.6.2. There is no patch-level revision of the
manuals. A patch may change documentation content, but its public
document version remains 4.6 until the owner authorises 4.7.

- Configure projectVersion and current document metadata, covers,
  revision history entries for the new policy, headers/footers and
  document titles to use the major/minor series. Do not generate a new
  document revision entry for every application patch.
- Update documentation build and validation scripts to derive or compare
  the major/minor component of the root Maven revision. Retain rejection
  of a genuine series mismatch. Preserve independent document IDs,
  historical document revision history and archival records.
- Consolidated Javadoc presentation titles/window titles should identify
  OpenData and, where a documentation version is shown, use only the
  series (e.g. OpenData 4.6 API). Individual source Javadoc @version
  tags retain the full application version as specified in 2.3; @since
  retains its historical or series baseline value.
- Precise application version references remain necessary in code
  examples when explaining application versioning, release notes and
  acceptance evidence, Git tags, distribution filenames and diagnostic
  output. They are evidence or code identifiers, not the published
  document's version. Do not silently rewrite such historical references.
- Regenerate affected documentation to confirm the new display policy;
  no automatic rewriting of all documentation files on each patch commit.

## 3. Version consumers

| Consumer | Version policy |
|---|---|
| Root Maven revision | Full application version, incremented once per new commit |
| Child modules and dependencies on reactor artifacts | Resolve shared revision |
| ApplicationIdentity, About, CLI, HTTP User-Agent | Full application version derived from build metadata |
| Maven artifacts and Windows package | Full application version |
| Source Javadoc @version | Full version of new/changed code; baseline 4.6.0 |
| Source Javadoc @since | Preserve existing values; new tags use MAJOR.MINOR.0 |
| Published manuals, documentation projectVersion and Javadoc presentation version | MAJOR.MINOR only |
| Historical ADRs and release evidence | Preserve actual recorded version |
| Release tags and release manifests | Exact approved application version and commit |
| External dependency versions | Unchanged |

## 4. Branches, merges and history

Feature branches are the normal development workflow. Each new branch
commit receives a patch increment based on its current parent, so a
series of changes produces a series of patch versions. Main must inherit
the feature branch's accumulated version when changes are integrated.

Proposed merge policy, subject to implementation acceptance:

| Operation | Rule |
|---|---|
| Create branch | Inherit its base version; no commit, no bump |
| New branch commit | Increment current branch patch |
| Fast-forward merge into main | Carry branch tip version exactly; no new commit |
| True merge commit in the same series | Use max(parent patch numbers) + 1; a new commit must increment and never reduce either parent version |
| Squash merge | Treat as a new commit; use max(target and source tip patch) + 1 so branch version history is not lost from the numerical progression |
| Merge across major/minor series | Stop for explicit owner decision; never silently downgrade or start a new series |
| Amend an unpublished commit | Retain its assigned version; this replaces an existing commit rather than adding a logical change |
| Rebase unpublished commits | Replay increments against new parents, revalidate metadata and preserve historical since values |
| Cherry-pick | New logical commit on target; allocate target parent's next patch and update changed source tags |
| Published history | Never amend/rebase shared commits merely for versioning |

Example: main at 4.6.0, one feature branch makes commits 4.6.1,
4.6.2 and 4.6.3. A fast-forward merge makes main 4.6.3. If a true merge
commit is created instead, main becomes 4.6.4. A subsequent new commit
is the next patch.

Independent branches created from the same parent can produce the same
patch number. Local hooks cannot guarantee globally unique numbers
without a shared allocator. The proposed initial operating model is one
active authoritative versioned development line, normally one feature
branch at a time, integrated into main before the next starts. Parallel
experimental branches must not publish colliding artifacts; reconcile
their versions before promotion, and retain commit SHA as exact identity.
If globally unique versions across simultaneous branches become a
requirement, obtain approval for central reservation/serialisation before
implementation; do not claim branch-local numbering provides uniqueness.

## 5. Automation design

Prefer a controlled semi-automatic workflow with automatic patch
allocation and manual major/minor transitions.

1. Extend the existing UTF-8-safe Update-Version.ps1 or introduce a
   dedicated version preparation command retaining its compatibility and
   tests. Support show, next patch, explicit series transition and one-time
   baseline modes. Avoid unrestricted recursive rewrites after baseline.
2. Provide a commit wrapper which operates on intentionally staged
   changes, derives the next revision from the parent(s), validates
   changes, updates the root revision and relevant source tags, stages
   only authorised metadata changes, and creates one commit. Never
   automatically stage unrelated files, credentials or untracked data.
3. Investigate a repository-managed native Git hook with explicit local
   installation, using the same version preparation logic. Test the
   actual NetBeans Git commit workflow, because IDE/native hook execution
   cannot be assumed equivalent. If the IDE cannot invoke the hook
   reliably, use the wrapper or explicit prepare-and-stage step.
4. Direct GitHub/API commits must apply the same rule in their Git tree
   before updating the branch reference. Compare expected branch SHA
   to prevent stale writes and retry only after recalculating against
   the new parent. Never rely on a developer's local hook for remote edits.
5. Add GitHub Actions validation for each newly introduced commit,
   including multi-commit pushes, parent/merge version rules, changed
   source tags and document series consistency. Validation is not an
   automatic after-push bump. Protect the release integration path with
   required checks as appropriate; record any hook bypass or rejected
   commit and correct it without rewriting shared history.
6. Handle partially staged Java files, staged deletion/rename, UTF-8
   validation, line endings, failed commit and concurrent branch updates
   safely. If the staged content cannot be updated without accidentally
   staging unstaged work, stop with a diagnostic and clear recovery steps.
   Hooks must not invoke git commit recursively. Do not mutate versions
   during normal Maven build or packaging.

No new dependency or server-side version allocator is required for the
initial model. Implementation may choose the exact script interface after
inventory and owner review.

## 6. Implementation plan

| Phase | Scope | Acceptance |
|---|---|---|
| P1 | Inventory root revision, child POMs, filtered identity, version scripts, source tags, documentation metadata, build/packaging and Git entry points | Version consumer register and agreed baseline/activation/merge rules |
| P2 | Normalise the 4.6.0 Java source baseline; preserve existing since tags; change current document metadata to 4.6 | Review exact diff, UTF-8 and source audit; agree baseline SHA |
| P3 | Implement version parsing/increment/explicit transitions and selected-source Javadoc updating | Isolated tests, no unrelated changes, no patch in new since tags |
| P4 | Implement controlled commit wrapper and optional hook installation; direct GitHub commit procedure | One commit per increment; safe staging, failures and retries |
| P5 | Implement CI validation and branch/merge rules | Test real disposable Git repositories and multi-commit pushes |
| P6 | Update document build, validation, Javadoc presentation, packaging and version consumers | Manual version 4.6 across patches; artifacts/runtime full revision |
| P7 | NetBeans/PowerShell/GitHub integration and regression testing | Local and remote commit paths, merge cases, version transitions, UTF-8 preservation |
| P8 | Complete developer/release documentation and formal acceptance | Owner approval, evidence and activation; no automatic merge or release tag |

The first post-baseline implementation commit may activate the agreed
incrementing policy using explicit version preparation before the
automatic wrapper/hooks are installed. Do not leave implementation
commits silently at a stale baseline after activation.

## 7. Verification

Use isolated temporary repositories for increment tests. At minimum:

- 4.6.0 -> 4.6.1 -> 4.6.2 -> 4.6.3, including code, documentation-only
  and SQL-only commits; patch progression past 999.
- New Java code receives full @version and series @since; earlier
  historical @since and unchanged source versions remain intact.
- Full baseline source normalisation is one-time, not a global rewrite
  on later commits. No executable changes during normalisation.
- A failed/cancelled commit and repeated preparation do not double bump;
  staged/unstaged work, rename and deletion are handled correctly.
- Feature branch fast-forward, true merge, squash, cherry-pick, amend,
  unpublished rebase, parallel branch conflict and cross-series merge.
- Owner-approved 4.7.0 transition resets patch; next commit 4.7.1.
- Manuals and projectVersion remain 4.6 throughout 4.6.x; new series
  uses 4.7; intentional mismatches fail validation.
- All four Maven modules, application About/CLI, HTTP User-Agent, JARs
  and Windows image agree on full revision. No change to dependency
  versions or historical release evidence.
- Strict UTF-8 encoding fixtures, source audit, private aggregate
  Javadoc, full Maven verification and documentation validation pass.
- Confirm actual NetBeans commit behaviour, wrapper/native hook
  behaviour, remote GitHub commits and CI rejection of invalid versions.
- Establish evidence and recovery instructions for interrupted or
  rejected version preparation. No unapproved history rewriting.

## 8. Alternatives and consequences

A global rewrite of all Java tags per patch is rejected after the one-time
baseline because it obscures real changes and creates unnecessary churn.
Deriving versions from Git commit counts is rejected because branch
history, merges and rebases make the resulting number ambiguous.
An automatic after-push version commit is rejected because it separates
the version from the source commit and may trigger recursive automation.
A central allocator could guarantee uniqueness with parallel branches,
but introduces coordination and failure handling beyond the initial
single-authoritative-line model.

The selected approach provides traceable per-commit code versions,
preserves historical introduction information, carries feature branch
progress into main and separates manual publication versions from
development patches. Its cost is additional commit/CI coordination,
initial baseline normalisation and merge conflict handling. Build and
documentation tooling must distinguish full versions from series versions.

## 9. Current delivery state

Policy recorded only. The current revision remains 4.6.0. ADR creation
is a pre-activation documentation commit and does not increment it.
No Java tags, root POM, document metadata, scripts, hook, CI workflow,
generated documentation, release tag or main branch are changed by
recording this proposal. Implementation and final acceptance remain
pending. The merge/amend/rebase rules and preservation of existing
historical @since tags are explicit interpretations to review with
the owner before implementation.
