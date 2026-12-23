# Architecture Decision Register

**Document ID:** ADR-REGISTER-001
**Version:** 3.1.0
**Status:** Baseline
**Baseline date:** 18 September 2026
**Minimum Java version:** 24

---

::: {.landscape-table}

*Architecture decision register.*

| Record | Decision | Status | Note |
|---|---|---|---|
| [ADR-0001](ADR-0001-plugin-architecture.md) | Use a plugin architecture | Accepted | |
| [ADR-0002](ADR-0002-apache-commons-cli.md) | Use Apache Commons CLI | Accepted | |
| [ADR-0003](ADR-0003-java-util-logging.md) | Use `java.util.logging` | Accepted | |
| [ADR-0004](ADR-0004-parameter-file-layering.md) | Layer bootstrap, plugin and runtime configuration | Accepted | |
| [ADR-0005](ADR-0005-sql-server-persistence.md) | Use SQL Server as the first persistence target | Accepted | |
| [ADR-0006](ADR-0006-package-info-documentation.md) | Document every public package | Accepted | |
| [ADR-0007](ADR-0007-modular-monolith.md) | Use a modular monolith | Accepted | |
| [ADR-0008](ADR-0008-java-17-records-immutable-models.md) | Support Java 17 and immutable records | Accepted | Java 17 minimum superseded by ADR-0052; immutable-model guidance retained |
| [ADR-0009](ADR-0009-common-staged-etl-pipeline.md) | Use a common staged ETL pipeline | Accepted | |
| [ADR-0010](ADR-0010-constructor-injection-no-di-framework.md) | Use constructor injection without a DI framework | Accepted | |
| [ADR-0011](ADR-0011-jdk-http-client-downloads.md) | Use JDK HTTP and streamed downloads | Accepted | |
| [ADR-0012](ADR-0012-plugin-properties-before-database-configuration.md) | Use properties-based plugin definitions in Phase 1 | Accepted | |
| [ADR-0013](ADR-0013-plugin-manifest-and-registry.md) | Use an explicit classpath plugin index | Accepted with amended role | Packaged registration catalogue; ADR-0048 owns persistent runtime status |
| [ADR-0014](ADR-0014-framework-metadata-and-plugin-business-tables.md) | Separate framework metadata and plugin business tables | Accepted | Implemented in Phase 3 |
| [ADR-0015](ADR-0015-database-abstraction-sql-server-first.md) | Abstract database contracts, implement SQL Server first | Accepted | |
| [ADR-0016](ADR-0016-exception-hierarchy-and-boundary-translation.md) | Translate exceptions at boundaries | Accepted | |
| [ADR-0017](ADR-0017-documentation-as-code.md) | Maintain documentation as code | Accepted | |
| [ADR-0018](ADR-0018-minimal-dependencies-standard-java-first.md) | Prefer standard Java but approve specialist libraries | Accepted | |
| [ADR-0019](ADR-0019-ofgem-reference-plugin.md) | Use Ofgem as the HTML-to-Excel reference plugin | Accepted | |
| [ADR-0020](ADR-0020-internal-scheduling-deferred.md) | Defer internal scheduling | Deferred | External scheduling preferred |
| [ADR-0021 CSV](ADR-0021-apache-commons-csv.md) | Use Apache Commons CSV | Accepted | Legacy duplicate number |
| [ADR-0021 Config](ADR-0021-configuration-resolution-and-validation.md) | Separate configuration resolution and validation | Accepted | Legacy duplicate number |
| [ADR-0022 HTML](ADR-0022-jsoup-html-link-discovery.md) | Use Jsoup for static HTML discovery | Accepted | Legacy duplicate number |
| [ADR-0022 CLI](ADR-0022-cli-control-commands-and-exit-codes.md) | Keep CLI control commands at the application boundary | Accepted | Legacy duplicate number |
| [ADR-0023 Excel](ADR-0023-apache-poi-excel.md) | Use Apache POI for XLS and XLSX | Accepted | Legacy duplicate number |
| [ADR-0023 Parsers](ADR-0023-format-parser-adapters.md) | Provide common CSV and JSON parser adapters | Accepted | Legacy duplicate number |
| [ADR-0024 Credentials](ADR-0024-credential-references-not-secrets.md) | Store credential references, not secrets | Accepted | Legacy duplicate number |
| [ADR-0024 IMAP](ADR-0024-imap-email-attachment-source.md) | Use IMAP as a reusable attachment source | Shelved | Legacy duplicate number; future work |
| [ADR-0025 Config DB](ADR-0025-database-plugin-configuration-json.md) | Move plugin definitions to database JSON later | Shelved | Legacy duplicate number |
| [ADR-0025 Octopus](ADR-0025-octopus-email-bill-plugin.md) | Introduce the Octopus email bill plugin | Shelved | Legacy duplicate number; future work |
| [ADR-0026 OpenMeteo](ADR-0026-openmeteo-reference-plugin.md) | Use OpenMeteo as the API reference plugin | Accepted | Legacy duplicate number |
| [ADR-0026 Octopus TX](ADR-0026-transactional-octopus-record-persistence.md) | Persist one Octopus statement batch atomically | Accepted | Implemented; legacy duplicate number |
| [ADR-0027](ADR-0027-idempotent-email-attachment-processing.md) | Make email attachment processing idempotent | Accepted | Future work |
| [ADR-0028](ADR-0028-openmeteo-historical-weather-plugin.md) | Integrate historical OpenMeteo acquisition | Accepted | Runtime and persistence implemented |
| [ADR-0029](ADR-0029-web-file-discovery-and-tabular-parsing.md) | Use shared discovery and tabular parsing | Accepted | Implemented in Phase 2 |
| [ADR-0030](ADR-0030-managed-database-connection-pool.md) | Use a managed Apache DBCP connection pool | Accepted | Implemented in Phase 3 |
| [ADR-0031](ADR-0031-normalised-ofgem-price-cap-schema.md) | Store a dimensional annual Ofgem cap fact | Accepted | Implemented in Phase 3 |
| [ADR-0032](ADR-0032-explicit-jdbc-repositories.md) | Use explicit JDBC repositories rather than an ORM | Accepted | Implemented in Phase 3 |
| [ADR-0033](ADR-0033-ordered-idempotent-sql-scripts.md) | Manage schema with ordered idempotent SQL scripts | Accepted | Implemented in Phase 3 |
| [ADR-0034](ADR-0034-ingestion-audit-and-source-provenance.md) | Audit every ingestion run and source file | Accepted | Implemented foundation |
| [ADR-0035](ADR-0035-transactional-period-replacement.md) | Replace one Ofgem period in one transaction | Accepted | Implemented in Phase 3 |
| [ADR-0036](ADR-0036-least-privilege-application-role.md) | Use a least-privilege application role | Accepted | Implemented in SQL scripts |
| [ADR-0037](ADR-0037-preserve-source-cell-lineage.md) | Preserve workbook worksheet and cell lineage | Accepted | Implemented in Ofgem facts |
| [ADR-0038](ADR-0038-bounded-parallel-plugin-execution.md) | Use bounded parallel plugin execution | Accepted | Implemented |
| [ADR-0039](ADR-0039-database-concurrency-owned-by-transactions.md) | Coordinate database concurrency through transactions | Accepted | Implemented |
| [ADR-0040](ADR-0040-openmeteo-relational-storage.md) | Store OpenMeteo data in dedicated relational tables | Accepted | Implemented |
| [ADR-0041](ADR-0041-contextual-jul-for-concurrent-plugins.md) | Add task context to `java.util.logging` | Accepted | Implemented |
| [ADR-0042](ADR-0042-side-effect-free-dry-run.md) | Keep dry runs free of persistent side effects | Accepted | Implemented |
| [ADR-0043](ADR-0043-plugin-local-pipeline-packages.md) | Organise provider code as plugin-local pipeline packages | Superseded in part | Package layout revised by ADR-0068; provider ownership retained |
| [ADR-0044](ADR-0044-octopus-energy.md) | Process local Octopus Energy statement PDFs | Accepted | Write and dry-run paths implemented; live acceptance pending |
| [ADR-0045](ADR-0045-documentation-delivery-baseline.md) | Standardise the documentation delivery baseline | Accepted | Implemented |
| [ADR-0046](ADR-0046-manifest-driven-documentation-engine.md) | Use a manifest-driven documentation engine | Accepted | Implemented |
| [ADR-0047](ADR-0047-database-backed-configuration-registration.md) | Register configuration in SQL Server and bootstrap from encrypted file settings | Accepted | Implemented for version 2 bootstrap |
| [ADR-0048](ADR-0048-persistent-plugin-registry-and-cli-lifecycle.md) | Persist plugin lifecycle state and administer it through the CLI | Accepted | Implemented; extends ADR-0013/0047 |
| [ADR-0049](ADR-0049-shared-validation-and-jdbc-execution.md) | Share validation and JDBC execution mechanics | Accepted | Implemented across Ofgem, OpenMeteo and Octopus |
| [ADR-0050](ADR-0050-application-metadata-validation-and-utilities.md) | Centralise application metadata, validation and focused utilities | Accepted | Implemented in version 2.1 |
| [ADR-0051](ADR-0051-javafx-graphical-interface.md) | Use JavaFX for the OpenData graphical interface | Accepted | JavaFX implemented; 4.5.1 toolbar order, shortcuts and Help amendment; local verification pending |
| [ADR-0052](ADR-0052-java-24-javafx-lifecycle-and-swing-retirement.md) | Use Java 24 minimum and let JavaFX own the desktop lifecycle | Accepted | JavaFX 26.x baseline; Swing retirement staged |
| [ADR-0053](ADR-0053-javafx-controller-service-boundary.md) | Keep JavaFX controllers behind asynchronous application-service boundaries | Accepted | Batch 3 persistent plugin-table integration |
| [ADR-0054](ADR-0054-gui-plugin-registration-discovery.md) | Discover GUI plugin registrations from configuration files | Accepted | Batch 4 JavaFX administration workflow |
| [ADR-0055](ADR-0055-javafx-information-dialogs-and-sensitive-display.md) | Use JavaFX read-only information dialogs and mask sensitive configuration values | Accepted | Batch 5 information/dialog migration |
| [ADR-0056](ADR-0056-javafx-live-execution-logging.md) | Stream scoped JUL execution output into JavaFX without replacing application logging | Accepted | Batch 6 Execute/Dry-run live logging |
| [ADR-0057](ADR-0057-final-javafx-migration-and-windows-packaging.md) | Complete JavaFX migration and define Windows packaging | Accepted | Batch 7 final GUI integration |
| [ADR-0058](ADR-0058-octopus-adjustment-bills.md) | Store Octopus adjustment bills separately from ordinary statements | Accepted | Version 3.1.0 adjustment plugin |
| [ADR-0059](ADR-0059-three-module-reactor-split.md) | Split the modular monolith into API, common, plugins, and core Maven modules | Superseded | Version 3.1.0 baseline; superseded by ADR-0062 |
| [ADR-0060](ADR-0060-module-local-build-verification.md) | Apply build-environment and quality verification in every module POM | Accepted | Keeps module checks aligned after the split |
| [ADR-0061](ADR-0061-module-owned-tests.md) | Keep tests with the module that owns the production code | Accepted | Shared tests moved out of `opendata-core` |
| [ADR-0062](ADR-0062-independent-provider-plugin-projects.md) | Build each provider plugin as an independent Maven project | Superseded | ADR-0064 consolidates provider JARs |
| [ADR-0063](ADR-0063-first-run-gui-initialisation.md) | GUI first-run SQL Server and disabled plugin registration | Accepted | Version 4.0.0 |
| [ADR-0064](ADR-0064-consolidated-plugin-module.md) | Consolidate the six provider implementations into one JAR | Accepted | Build acceptance pending |
| [ADR-0065](ADR-0065-generic-utilities-and-shared-functionality.md) | Generic utilities and shared functionality| Pending |Future development |
| [ADR-0066](ADR-0066-uk-postcodes-and-population.md) | UK postcodes and population| Pending | Future development |
| [ADR-0067](ADR-0067-executable-launcher-module.md) | Use an executable Java launcher module | Accepted | NetBeans execution validated; full acceptance pending |
| [ADR-0068](ADR-0068-simplified-plugin-package-structure.md) | Simplify provider implementation package structure | Accepted | Five runtime stages unchanged; family sharing retained |
| [ADR-0069](ADR-0069-centralised-metadata-defaults-and-constants.md) | Centralise application metadata, configuration defaults and shared constants | Accepted; in progress | Target 4.5.0; phased implementation |
| [ADR-0070](ADR-0070-versioned-configuration-catalogue-synchronisation-and-backup.md) | Versioned configuration catalogue, synchronisation and backup | Accepted; in progress | Target 4.5.0; phase 1 CLI contract, phase 2 GUI verified; phase 3G static review corrections; local build and acceptance pending |
| [ADR-0071](ADR-0071-module-simplification-and-generic-framework-services.md) | Simplify module architecture and consolidate generic framework services | Accepted; implementation and architecture follow-up delivered; final documentation and acceptance open | Baseline 4.5.0; P7-C11 and R71-01–04 delivered in 4.6.0; combined ADR-0075 verification and end-to-end acceptance outstanding |
| [ADR-0072](ADR-0072-extended-data-format-parsing-and-structured-data-acquisition.md) | Extended data format parsing and structured data acquisition | Proposed | XML and HTML tables; optional archive extraction; after ADR-0071 acceptance |
| [ADR-0073](ADR-0073-uk-data-centre-electricity-data-and-deferred-analysis.md) | UK data centre electricity data acquisition, source-specific and integrated ETL, monthly/annual summaries and deferred demand analysis | Proposed | Post-4.5.0; separate OpenDataAnlysis project on hold |
| [ADR-0074](ADR-0074-centralised-maven-dependency-and-build-plugin-version-management.md) | Centralise Maven dependency and build plugin version management | Completed (20 December 2026) | 506 tests passed; zero conflicts; all versions centrally managed; Phase 7 repository review complete; runtime/package and JDBC release gates remain in final release checklist |
| [ADR-0075](ADR-0075-shared-constants-formatting-and-foundation-utility-enhancements.md) | Shared constants, formatting and foundation utility enhancements | Accepted; in progress | 4.6.0; section 2.7 accepted for progression (runtime verification open); section 2.1 accepted after Checkstyle corrections; section 2.2 accepted after owner formatting changes; section 2.3 accepted for progression; section 2.4 numeric inventory and live datatype/nullability audit reconciled (104 columns; no drift identified; P8-N01 shared validation/binding, P8-N02 electricity BigDecimal conversion and P8-N03 OpenMeteo numeric consistency and P8-N04 Octopus/adjustment validation accepted; P8-N05 Ofgem exact amount validation, Excel diagnostic access and JDBC alignment implemented; actual workbook authority/precision and local validation pending); scope includes shared duration and numeric formatting, currency and numeric datatype consistency, Unicode/UTF-8 source handling and text storage, consistent JUL LOGGER declarations and invocations; retain database default collation `Latin1_General_CI_AS`; precision, rounding, encoding, collation and migration risks require review; scope open; section 2.4 P8-N06 pending; sections 2.5–2.6 to follow |
| [ADR-0076](ADR-0076-opendata-executable-distribution.md) | OpenData executable distribution | Proposed | Implementation deferred; scope open for further proposals; target version to be agreed |
| [ADR-0077](ADR-0077-bounded-asynchronous-resource-acquisition-and-concurrent-etl.md) | Bounded asynchronous resource acquisition and concurrent ETL pipelines | Proposed | Deferred until ADR-0075 acceptance; HTTP client reuse, provider rate limits, bounded resource workers, pipelining and transaction safety; target version to be agreed |
:::
