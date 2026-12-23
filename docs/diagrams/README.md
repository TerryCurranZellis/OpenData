# PlantUML Diagram Index

**Document ID:** DIAG-INDEX-001
**Version:** 4.6.0  
**Status:** Current 4.6.0 source index; rendered output verification pending
**Baseline date:** 15 August 2026  

---

All canonical PlantUML files are stored in [source](source/). Rendered SVG or PNG
files are written to `generated/`. No `.puml` file should be maintained directly
under `docs/diagrams` or another legacy subdirectory.

| Diagram | Canonical source file | Rendered SVG |
|---|---|---|
| Project overview | `project-overview.puml` | [image](generated/project-overview.svg) |
| Repository structure | `repository-structure.puml` | [image](generated/repository-structure.svg) |
| Version evolution | `version-evolution.puml` | [image](generated/version-evolution.svg) |
| Documentation hierarchy | `documentation-hierarchy.puml` | [image](generated/documentation-hierarchy.svg) |
| Architecture overview | `architecture-overview.puml` | [image](generated/architecture-overview.svg) |
| System context | `system-context.puml` | [image](generated/system-context.svg) |
| Component architecture | `component-architecture.puml` | [image](generated/component-architecture.svg) |
| Package dependencies | `package-dependencies.puml` | [image](generated/package-dependencies.svg) |
| Plugin registry | `plugin-registry.puml` | [image](generated/plugin-registry.svg) |
| Command-line flow | `command-line-flow.puml` | [image](generated/command-line-flow.svg) |
| JavaFX application flow | `gui-application-flow.puml` | [image](generated/gui-application-flow.svg) |
| JavaFX execution/live logging | `gui-execution-sequence.puml` | [image](generated/gui-execution-sequence.svg) |
| Configuration loading | `configuration-loading-sequence.puml` | [image](generated/configuration-loading-sequence.svg) |
| Configuration registration | `configuration-registration-sequence.puml` | [image](generated/configuration-registration-sequence.svg) |
| Plugin execution | `plugin-execution-sequence.puml` | [image](generated/plugin-execution-sequence.svg) |
| Parallel execution | `plugin-parallel-execution.puml` | [image](generated/plugin-parallel-execution.svg) |
| Plugin pipeline | `pipeline-sequence.puml` | [image](generated/pipeline-sequence.svg) |
| Plugin development lifecycle | `plugin-development-lifecycle.puml` | [image](generated/plugin-development-lifecycle.svg) |
| Dataset lifecycle | `dataset-lifecycle.puml` | [image](generated/dataset-lifecycle.svg) |
| Download strategies | `download-strategy-classes.puml` | [image](generated/download-strategy-classes.svg) |
| Database architecture | `database-architecture.puml` | [image](generated/database-architecture.svg) |
| Database schemas | `opendata-database.puml` | [image](generated/opendata-database.svg) |
| Shared validation and persistence | `database-persistence-components.puml` | [image](generated/database-persistence-components.svg) |
| Database persistence sequence | `database-persistence-sequence.puml` | [image](generated/database-persistence-sequence.svg) |
| Ofgem import | `ofgem-price-cap-import-sequence.puml` | [image](generated/ofgem-price-cap-import-sequence.svg) |
| SQL Server deployment | `sql-server-deployment.puml` | [image](generated/sql-server-deployment.svg) |
| Run state | `ingestion-run-state.puml` | [image](generated/ingestion-run-state.svg) |
| OpenMeteo data model | `openmeteo-data-model.puml` | [image](generated/openmeteo-data-model.svg) |
| OpenMeteo persistence | `openmeteo-persistence.puml` | [image](generated/openmeteo-persistence.svg) |
| Octopus statement processing | `octopus-statement-processing.puml` | [image](generated/octopus-statement-processing.svg) |
| Octopus data model | `octopus-data-model.puml` | [image](generated/octopus-data-model.svg) |
| Octopus adjustment processing | `octopus-adjustment-processing.puml` | [image](generated/octopus-adjustment-processing.svg) |
| Octopus adjustment data model | `octopus-adjustment-data-model.puml` | [image](generated/octopus-adjustment-data-model.svg) |
| Electricity plugin processing | `electricity-plugin-processing.puml` | [image](generated/electricity-plugin-processing.svg) |
| Electricity data model | `electricity-data-model.puml` | [image](generated/electricity-data-model.svg) |
| Plugin registration creates tables | `plugin-registration-schema-sequence.puml` | [image](generated/plugin-registration-schema-sequence.svg) |
| Documentation generation | `documentation-generation-flow.puml` | [image](generated/documentation-generation-flow.svg) |
| Operational lifecycle | `operational-lifecycle.puml` | [image](generated/operational-lifecycle.svg) |
| Manifest-driven documentation engine | `manifest-driven-documentation-engine.puml` | [image](generated/manifest-driven-documentation-engine.svg) |
| First-run initialisation | `first-run-initialisation-sequence.puml` | [image](generated/first-run-initialisation-sequence.svg) |
| CI and release pipeline | `ci-release-pipeline.puml` | [image](generated/ci-release-pipeline.svg) |
| Data governance and compliance | `data-governance-and-compliance.puml` | [image](generated/data-governance-and-compliance.svg) |
| Documentation release baseline | `documentation-release-baseline.puml` | [image](generated/documentation-release-baseline.svg) |
| Release evidence flow | `release-evidence-flow.puml` | [image](generated/release-evidence-flow.svg) |
| Provider package structure | `plugin-package-structure.puml` | [image](generated/plugin-package-structure.svg) |
| Octopus adjustment package structure | `octopus-adjustment-package-structure.puml` | [image](generated/octopus-adjustment-package-structure.svg) |
| Octopus parse result | `octopus-parse-result.puml` | [image](generated/octopus-parse-result.svg) |
| Executable launcher runtime assembly | `launcher-runtime.puml` | [image](generated/launcher-runtime.svg) |

## Rendering and consistency

All current diagrams share the local presentation include
[source/_opendata-style.iuml](source/_opendata-style.iuml). Preserve diagram-specific
notation where it conveys meaning. Current architecture views include the six
provider plugins, the executable launcher and AES bootstrap configuration.
Current source updates under ADR-0075 require a fresh render before publication.
Historical evidence is not a claim of current release readiness. Proposed changes
must be labelled as such.

Render all diagrams before validating or publishing documentation:

```powershell
. .\scripts\Convert-PlantUml.ps1
Convert-PlantUml -ProjectRoot (Get-Location).Path -Format svg -Clean
```

The normal documentation build also renders diagrams. Commit refreshed SVGs
alongside changes to canonical sources. CI renders from source before checking
links and publishes the rendered diagrams as an artifact; it does not write back
to the repository. PNG is an optional preview format; SVG is canonical for manuals.
GUI screenshots are authentic captures stored separately in `docs/screenshots`.
