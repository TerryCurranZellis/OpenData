# OpenData Documentation Index

**Documentation version:** 4.5.0, aligned with the Maven release.
Historical reviews and release records retain their original release references.

## Start here

- [Project README](../README.md)
- [User Guide — first-time and everyday users](end-user-guide/README.md)
- [Quick start](guides/quick-start.md)
- [Technical user guide](user-guide/README.md)
- [Administrator operations](operations/README.md)
- [Architecture](architecture/ARCHITECTURE.md)
- [Developer guide](development/README.md)
- [API and configuration reference](reference/README.md)
- [Governance and compliance](governance/README.md)
- [Release process](release/Release-Process.md)
- [Version 4.5.0 release status](release/Release-4.5.0.md)
- [Historical Version 4.0.0 release status](release/Release-4.0.0.md)

## OpenData 4.0.0 — initialisation

- [First-run GUI wizard and recovery](guides/first-run-initialisation.md)
- [First-run architecture and failure boundaries](architecture/030-first-run-initialisation.md)
- [ADR-0063: Configured GUI initialization](decisions/ADR-0063-first-run-gui-initialisation.md)
- [First-run sequence diagram source](diagrams/source/first-run-initialisation-sequence.puml)
- [GUI screenshot capture plan for 4.5.0](development/gui-screenshot-plan.md)
- [4.1.0 dependency-boundary review and acceptance criteria](architecture/031-module-boundaries-4.1-review.md)

## Generated manuals

Use `scripts/Build-Documentation.ps1 -Document All -Format All -RenderDiagrams`
from Windows PowerShell with Pandoc, Java/PlantUML, XeLaTeX and Microsoft
HTML Help Workshop installed. See [build instructions](../scripts/README.md)
and [screenshot placeholders](screenshots/README.md).

| Manifest | Audience |
|---|---|
| `manifests/UserGuide.json` | First-time and everyday users |
| `manifests/TechnicalUserGuide.json` | Operators and technical users |
| `manifests/AdministratorGuide.json` | Database/platform administrators |
| `manifests/DeveloperGuide.json` | Maintainers and plugin developers |
| `manifests/APIReference.json` | Integrators and support engineers |

## Historical Version 3.0.0 GUI implementation

- [JavaFX GUI architecture](development/javafx-gui-architecture.md)
- [Graphical interface user guide](user-guide/12-graphical-interface.md)
- [Version 4.0.0 GUI screenshot plan](development/gui-screenshot-plan.md)
- [ADR-0051: JavaFX graphical interface](decisions/ADR-0051-javafx-graphical-interface.md)
- [ADR-0052: Java 24, JavaFX lifecycle and Swing retirement](decisions/ADR-0052-java-24-javafx-lifecycle-and-swing-retirement.md)
- [ADR-0053: JavaFX controller/service boundary](decisions/ADR-0053-javafx-controller-service-boundary.md)
- [ADR-0054: GUI plugin registration discovery](decisions/ADR-0054-gui-plugin-registration-discovery.md)
- [ADR-0055: JavaFX information dialogs and sensitive display](decisions/ADR-0055-javafx-information-dialogs-and-sensitive-display.md)
- [ADR-0056: Scoped JUL live execution logging](decisions/ADR-0056-javafx-live-execution-logging.md)
- [Historical Batch 2 GUI branch notes](reviews/Batch-2-Version-3.1.0-GUI.md)
- [Historical Batch 3 GUI branch notes](reviews/Batch-3-Version-3.1.0-GUI.md)
- [Historical Batch 4 GUI branch notes](reviews/Batch-4-Version-3.1.0-GUI.md)
- [Historical Batch 5 GUI branch notes](reviews/Batch-5-Version-3.1.0-GUI.md)
- [Historical Batch 6 GUI branch notes](reviews/Batch-6-Version-3.1.0-GUI.md)

- [ADR-0057: Final JavaFX migration and Windows packaging](decisions/ADR-0057-final-javafx-migration-and-windows-packaging.md)
- [Historical Batch 7 GUI branch notes](reviews/Batch-7-Version-3.1.0-GUI.md)
- [GUI 3.0 final acceptance checklist](development/gui-v3.0-final-acceptance-checklist.md)
## Current processing-refactor baseline

- [Shared validation and JDBC architecture](architecture/028-shared-validation-and-jdbc-infrastructure.md)
- [Shared validation and JDBC API reference](reference/shared-validation-and-jdbc-reference.md)
- [Ofgem architecture](architecture/021-ofgem-price-cap-architecture.md)
- [OpenMeteo architecture](architecture/026-openmeteo-historical-weather-architecture.md)
- [Octopus architecture](architecture/027-octopus-energy-statement-architecture.md)
- [Final processing-refactor documentation audit](review/FINAL-DOCUMENTATION-AUDIT-2026-08-04.md)

## Evidence and history

- [Historical 3.0.0 release readiness](review/RELEASE-READINESS-STATUS-3.0.0.md)
- [Version 3.0.0 release record](release/Release-3.0.0.md)
- [Version 3.0.0 documentation update record](review/VERSION-3.0.0-DOCUMENTATION-UPDATE-2026-08-15.md)
- [Current documentation review (23 November 2026)](review/DOCUMENTATION-REVIEW-2026-11-23.md)
- [Final release checklist](release/Final-Release-Checklist.md)
- [Release evidence index](release/Release-Evidence-Index.md)
- [ADR register](decisions/ADR-REGISTER.md)
- [ADR-0077: Bounded asynchronous resource acquisition and concurrent ETL](decisions/ADR-0077-bounded-asynchronous-resource-acquisition-and-concurrent-etl.md)
- [ADR-0078: Semantic constant consolidation and shared resource ownership](decisions/ADR-0078-semantic-constant-consolidation-and-shared-resource-ownership.md)
- [ADR-0079: Automated application version management and Git commit integration](decisions/ADR-0079-automated-application-version-management-and-git-commit-integration.md)
- [ADR-0074: Centralised Maven version management](decisions/ADR-0074-centralised-maven-dependency-and-build-plugin-version-management.md)
- [ADR-0074 Phase 1 dependency inventory](development/adr-0074-phase-1-dependency-inventory.md)
- [ADR-0074 Phase 2 version properties](development/adr-0074-phase-2-version-properties.md)
- [ADR-0074 Phase 3 dependency management](development/adr-0074-phase-3-dependency-management.md)
- [ADR-0074 Phase 4 build plugin management](development/adr-0074-phase-4-build-plugin-management.md)
- [ADR-0074 Phase 5 module POM simplification](development/adr-0074-phase-5-module-pom-simplification.md)
- [ADR-0074 Phase 6 dependency enforcement](development/adr-0074-phase-6-dependency-enforcement.md)
- [ADR-0074 Phase 7 implementation closure](development/adr-0074-phase-7-closure.md)
- [ADR-0073: UK data centre electricity data acquisition and deferred demand analysis](decisions/ADR-0073-uk-data-centre-electricity-data-and-deferred-analysis.md)
- [Batch implementation notes](reviews/)
- [Historical Version 1.0.0 record](release/Release-1.0.0.md)

## Authority order

When documents conflict, use this order:

1. tested release evidence and current source;
2. current release/readiness and architecture documentation;
3. current user, operations, developer and reference guides;
4. accepted ADRs; and
5. dated reviews and historical release records.


## Historic electricity plugins (NESO)

See [Historical electricity plugins](electricity-plugins.md) for independent GB demand and generation mix ingestion.
