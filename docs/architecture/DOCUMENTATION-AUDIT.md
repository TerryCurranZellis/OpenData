# Documentation Audit — OpenData 4.6.0

**Document ID:** REVIEW-DOC-AUDIT-001  
**Application baseline:** 4.0.0  
**Review target:** 4.6.0  
**Updated:** 23 December 2026

## Current 4.6.0 review — ADR-0075 P11

The original declaration audit reported 772 missing comments; the owner
subsequently reported zero findings across 527 source files and 3,738
explicit declarations. Following the next 47-warning correction batch,
the owner reported a successful strict root aggregate invocation.
The subsequent owner commit `1d1ad69` contains a fresh source audit of
527 files and 3,760 declarations with zero findings, an aggregate BUILD SUCCESS
in 38.607 seconds and regenerated Javadoc/SVG output. The known filename-based
commons-math3 compiler warning is distinct from Javadoc. Final candidate
verification and visual manual inspection remain release checks.
The canonical architecture is API, Core, Plugins and Launcher (no Common).
P11-D03 reconciled active architecture pages and canonical PlantUML sources;
the owner committed all 20 refreshed SVGs in `1d1ad69`. Visual/link validation
remains part of P11-D06. P11-D04 delivers Developer Guide source reconciliation,
API reference and release gates, updated example/template code and separate
API-only compilation/DocLint instructions in CI and local documentation.
The updated examples have passed static import/metadata/package-path checks,
but compilation on JDK 27 and generation of the complete manuals remain
outstanding. P11-D05 covers the Technical User Guide.

The original 4.0/4.1 audit below is retained as historical evidence; its
module names, runtime baseline and open findings are not current guidance.

## Historical 4.0/4.1 review

## Current source of truth

The Maven reactor and Java sources govern implemented behaviour. The
[code inventory](CURRENT-CODE-INVENTORY.md) covers the active modules and
the [4.1.0 module-boundary review](031-module-boundaries-4.1-review.md)
records the architectural changes on the review branch.

The active documentation describes:
- Java 24+ and the JavaFX GUI/CLI application;
- `init=true` first-run database, credential and AES key configuration;
- application properties as the source of the AES key path;
- plugin registration, enable/disable, execution and non-writing dry-run;
- six independent Ofgem, OpenMeteo, Octopus, Octopus Adjustment, Electric
  Demand and Electric Supply plugins;
- separate Core, Common, API, plugin and executable launcher modules.

The Version 3.0.0 audit is historical and should not override the 4.0.0
first-run guide or current module-boundary documentation.

## Review status

| Review area | Finding / next action |
|---|---|
| Architecture documents | Core, Common, API and launcher boundaries documented for 4.1.0; run `ModuleBoundariesTest` on each change |
| GUI guide | First-run initialisation added; verify screens on Windows |
| Screenshot inventory | Twenty mandatory PNG captures and one conditional dry-run capture; all actual screenshots pending |
| PlantUML | Component and package diagrams updated; first-run sequence added; regenerate SVGs where required by publication |
| User, developer and operations manuals | Current entry-point descriptions updated to 4.0.0; verify individual plugin and SQL details against deployed builds |
| JavaDocs | Package inventory and author/version checks are automated; manual description/contract review is ongoing |
| Documentation build | Manifest, links and HTML manual generation validated by GitHub Actions after replacing the Chocolatey Pandoc step |
| Historical releases and ADRs | Preserve as archival records; do not rewrite older decisions as current behaviour |
| SQL Server acceptance | Clean installation, failed setup and retry, and live provider runs still require environment testing |
| Retired material | Remove only after checking links, manifests, release history and external references |

## High-priority acceptance evidence

1. Strict Maven `clean verify`, including JUnit, Checkstyle, SpotBugs and dependency checks.
2. Javadoc generation on the supported Java toolchain.
3. PlantUML SVG regeneration and source consistency.
4. Windows JavaFX first-run wizard screenshots and controls.
5. Disposable SQL Server provisioning, disabled plugin registration and retry.
6. Real execution and dry-run tests for each provider, including exit/log status.
7. Full current manual generation and review of source/data notices.

The documentation build is a structural validation, not a claim that
interactive screenshots or live database acceptance have been completed.
