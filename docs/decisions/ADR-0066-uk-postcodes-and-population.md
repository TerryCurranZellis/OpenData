# ADR-0066: UK postcode directory and population statistics

| Attribute | Value |
|---|---|
| Status | Proposed |
| Date | 2026-12-05 |
| Project | OpenData |
| Target database | SQL Server — OpenData |
| Related decision | Generic utilities and consolidation of shared functionality (proposed) |

## 1. Context

OpenData requires authoritative postcode and demographic reference data for England, Wales, Scotland and Northern Ireland. The data should support independent ETL execution, reproducible historical analysis and future geographical plugins. Postcodes are delivery identifiers, not population reporting areas. The solution must not imply that a statistical area's population belongs to each postcode within it.

## 2. Decision

Implement two independently executable Maven plugins: `opendata-plugin-uk-postcodes` (`uk-postcodes`) and `opendata-plugin-uk-population` (`uk-population`). Use the ONS Postcode Directory (ONSPD) and the consolidated ONS UK mid-year population estimates respectively. Provision shared geographical tables through a common database migration, not through a runtime dependency between plugins. Retain source releases, boundary definitions and revised estimates. Use existing OpenData registration, configuration, logging, dry-run and Initialise–Extract–Transform–Load–Finalise contracts. No dependency on OpenStreetMap or a paid lookup API is proposed.

## 3. Source register

Sources checked 5 December 2026. Landing pages are discovery endpoints, not immutable download URLs; resolve and record the actual asset URL at execution.

| Reference | Source | URL |
|---|---|---|
| S1 | ONS postcode products and quarterly release policy | https://www.ons.gov.uk/methodology/geography/geographicalproducts/postcodeproducts |
| S2 | ONS Open Geography Portal | https://geoportal.statistics.gov.uk/ |
| S3 | November 2026 ONSPD catalogue entry | https://www.data.gov.uk/dataset/acd8f655-875d-4ea0-87da-75a255e9ad8b/ons-postcode-directory-november-2026 |
| S4 | Consolidated UK population dataset and all editions | https://www.ons.gov.uk/peoplepopulationandcommunity/populationandmigration/populationestimates/datasets/populationestimatesforukenglandandwalesscotlandandnorthernireland |
| S5 | Mid-2025 release | https://www.ons.gov.uk/releases/populationestimatesfortheukenglandwalesscotlandandnorthernirelandmid2025 |
| S6 | ONS geography licences, including NI end-user licence download | https://www.ons.gov.uk/methodology/geography/licences |
| S7 | ONS terms and conditions | https://www.ons.gov.uk/help/terms-conditions |
| S8 | Open Government Licence v3.0 | https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/ |
| S9 | Land & Property Services (NI) | https://www.finance-ni.gov.uk/ |
| S10 | Example hosted ONSPD field metadata (February 2026; not the ZIP contract) | https://services1.arcgis.com/ESMARspQHYMw9BZ9/arcgis/rest/services/ONS_Postcode_Directory_%28February_2026%29_for_the_UK_%28Hosted_Table%29/FeatureServer/0 |

### 3.1 Postcodes

ONSPD is published quarterly (February, May, August, November). It includes current and terminated UK unit postcodes and links to geographical areas [S1]. Start with November 2026 (catalogue listing located; ZIP not inspected). Download the complete CSV ZIP, selecting either a full file or a complete set of non-overlapping split CSVs, never both. Preserve the release's user guide, code lists and copyright notices. Historic quarterly snapshots can be added later; a current release containing terminated postcodes does not reconstruct historical boundary assignments.

### 3.2 Population

The consolidated dataset covers national and subnational estimates by administrative area, age and sex [S4]. The 1 October 2026 publication includes mid-2025 XLSX (~1 MB), mid-2011–mid-2025 XLSX (47.9 MB) and a national historical series for 1838–2025. Start with the 2011–2025 detailed series and inspect the single-year edition for supplementary measures and reconciliation. Add 2001–2010 after checking revisions and boundary comparability. The national historical series is optional later scope. Population reference date is 30 June of each estimate year; release date is separate. Future annual publication dates must be discovered, not hard-coded.

Initial required measures: population counts by available geography, age and sex. Components of change, median age and density are supported by the design but imported only where edition-specific sheets and definitions are validated. Small-area population, projections, census and addresses are out of scope initially.

## 4. Licensing and data governance

The ONS general terms and OGL v3 permit reuse of covered material with attribution; third-party exceptions apply [S6–S8]. ONSPD incorporates rights from Royal Mail, Ordnance Survey, ONS, Gridlink participants including National Records of Scotland and Land & Property Services. ONS states that the supplied NI end-user licence is limited to internal business use and a separate LPS licence is required for commercial use of NI postcode data. Do not interpret free download or the OpenData source-code licence as unrestricted data redistribution permission. Review the actual release-specific NI licence before enabling ingestion; obtain LPS permission for intended use where necessary. Do not silently exclude NI and report success as UK-wide.

Record the following ONS-specified notices, substituting the appropriate copyright year from the release:

- Contains OS data © Crown copyright and database right [year]
- Contains Royal Mail data © Royal Mail copyright and database right [year]
- Source: Office for National Statistics licensed under the Open Government Licence v.3.0

For population, credit ONS and any additional rights holders specified in the workbook. Retain full release-specific notices, including any NI attribution required by its licence. Do not redistribute raw files, populated databases, test fixtures containing real restricted records, or derived exports without confirming applicable terms. Restrict NI data access and export according to the approved licence. Record licence approval, scope, date, evidence and notices in release metadata. Update THIRD-PARTY documentation and user guide before release. Use synthetic fixtures in Git. No OSM/ODbL or Royal Mail PAF dependency is proposed.

Potential software dependencies: reuse existing CSV/JDBC/HTTP libraries; Apache POI (Apache-2.0, https://poi.apache.org/) is a candidate for XLSX streaming; Microsoft JDBC driver for SQL Server (MIT, https://github.com/microsoft/mssql-jdbc) may provide bulk copy. Confirm actual versions, transitive licences and existing Maven dependency policy before adopting. No new dependency versions are selected by this ADR.

## 5. Proposed database design

Use a shared `geo` schema and a `demography` schema, with staging isolated by import run. Names are provisional pending inspection of existing SQL conventions. Reuse existing core run metadata and DimDate where compatible; reference dates below are SQL DATE to avoid assuming the current date-dimension key. All release IDs are immutable; only validated complete releases become visible in published views.

```mermaid
erDiagram
    DataRelease ||--o{ PostcodeObservation : supplies
    Postcode ||--o{ PostcodeObservation : identifies
    PostcodeObservation ||--o{ PostcodeGeography : maps
    Geography ||--o{ PostcodeGeography : identifies
    Geography ||--o{ GeographyHierarchy : relates
    DataRelease ||--o{ PopulationEstimate : supplies
    Geography ||--o{ PopulationEstimate : describes
    AgeBand ||--o{ PopulationEstimate : classifies
    Sex ||--o{ PopulationEstimate : classifies
    DataRelease ||--o{ PopulationIndicator : supplies
    Geography ||--o{ PopulationIndicator : describes
```

### 5.1 Reference SQL DDL (proposed, not executed)

```sql
CREATE SCHEMA geo;
GO
CREATE SCHEMA demography;
GO
CREATE TABLE geo.DataRelease (
    ReleaseId bigint IDENTITY PRIMARY KEY,
    DatasetCode varchar(40) NOT NULL,
    Edition nvarchar(150) NOT NULL,
    PublishedDate date NULL,
    ReferenceLabel nvarchar(100) NOT NULL,
    SourceUrl nvarchar(2048) NOT NULL,
    Sha256 char(64) NOT NULL,
    RetrievedUtc datetime2 NOT NULL DEFAULT SYSUTCDATETIME(),
    LicenceUrl nvarchar(2048) NOT NULL,
    Attribution nvarchar(max) NOT NULL,
    LicenceEvidence nvarchar(max) NULL,
    ApprovalStatus varchar(20) NOT NULL,
    ImportStatus varchar(20) NOT NULL,
    CONSTRAINT UQ_DataRelease UNIQUE (DatasetCode, Edition, Sha256),
    CHECK (ImportStatus IN ('STAGED','VALIDATED','PUBLISHED','FAILED')),
    CHECK (ApprovalStatus IN ('PENDING','APPROVED','REJECTED'))
);
CREATE TABLE geo.Geography (
    GeographyId bigint IDENTITY PRIMARY KEY,
    CodeSystem varchar(30) NOT NULL,
    GeographyCode varchar(30) NOT NULL,
    GeographyType varchar(40) NOT NULL,
    BoundaryVersion varchar(50) NOT NULL,
    GeographyName nvarchar(200) NULL,
    CountryCode char(3) NULL,
    CONSTRAINT UQ_Geography UNIQUE
      (CodeSystem, GeographyCode, GeographyType, BoundaryVersion),
    CHECK (CountryCode IN ('ENG','WLS','SCT','NIR') OR CountryCode IS NULL)
);
CREATE TABLE geo.GeographyHierarchy (
    ReleaseId bigint NOT NULL REFERENCES geo.DataRelease(ReleaseId),
    ChildId bigint NOT NULL REFERENCES geo.Geography(GeographyId),
    ParentId bigint NOT NULL REFERENCES geo.Geography(GeographyId),
    RelationshipType varchar(30) NOT NULL,
    PRIMARY KEY (ReleaseId, ChildId, ParentId, RelationshipType),
    CHECK (ChildId <> ParentId)
);
CREATE TABLE geo.Postcode (
    PostcodeId bigint IDENTITY PRIMARY KEY,
    NormalisedPostcode varchar(7) NOT NULL UNIQUE
);
CREATE TABLE geo.PostcodeObservation (
    ObservationId bigint IDENTITY PRIMARY KEY,
    PostcodeId bigint NOT NULL REFERENCES geo.Postcode(PostcodeId),
    ReleaseId bigint NOT NULL REFERENCES geo.DataRelease(ReleaseId),
    DisplayPostcode varchar(8) NOT NULL,
    IntroductionMonth date NOT NULL,
    TerminationMonth date NULL,
    CountryCode char(3) NULL,
    UserType tinyint NULL,
    Easting int NULL,
    Northing int NULL,
    GridQuality tinyint NULL,
    Latitude decimal(9,6) NULL,
    Longitude decimal(9,6) NULL,
    Location geography NULL,
    SourceFields nvarchar(max) NULL,
    CONSTRAINT UQ_PostcodeObservation UNIQUE
      (ReleaseId, PostcodeId, IntroductionMonth),
    CHECK (DAY(IntroductionMonth) = 1),
    CHECK (TerminationMonth IS NULL OR
      (DAY(TerminationMonth) = 1 AND TerminationMonth >= IntroductionMonth)),
    CHECK (Latitude BETWEEN -90 AND 90),
    CHECK (Longitude BETWEEN -180 AND 180),
    CHECK (CountryCode IN ('ENG','WLS','SCT','NIR') OR CountryCode IS NULL)
);
CREATE TABLE geo.PostcodeGeography (
    ObservationId bigint NOT NULL REFERENCES geo.PostcodeObservation(ObservationId),
    GeographyId bigint NOT NULL REFERENCES geo.Geography(GeographyId),
    SourceField varchar(80) NOT NULL,
    PRIMARY KEY (ObservationId, GeographyId, SourceField)
);
CREATE TABLE demography.AgeBand (
    AgeBandId int IDENTITY PRIMARY KEY,
    AgeCode varchar(30) NOT NULL UNIQUE,
    AgeLabel nvarchar(80) NOT NULL,
    MinimumAge smallint NULL,
    MaximumAge smallint NULL,
    IsTotal bit NOT NULL,
    CHECK (MinimumAge >= 0),
    CHECK (MaximumAge >= MinimumAge)
);
CREATE TABLE demography.Sex (
    SexCode varchar(20) PRIMARY KEY,
    SexLabel nvarchar(80) NOT NULL
);
CREATE TABLE demography.PopulationEstimate (
    ReleaseId bigint NOT NULL REFERENCES geo.DataRelease(ReleaseId),
    GeographyId bigint NOT NULL REFERENCES geo.Geography(GeographyId),
    ReferenceDate date NOT NULL,
    AgeBandId int NOT NULL REFERENCES demography.AgeBand(AgeBandId),
    SexCode varchar(20) NOT NULL REFERENCES demography.Sex(SexCode),
    Population bigint NULL,
    ValueStatus varchar(30) NOT NULL,
    PRIMARY KEY (ReleaseId, GeographyId, ReferenceDate, AgeBandId, SexCode),
    CHECK (Population >= 0),
    CHECK (MONTH(ReferenceDate) = 6 AND DAY(ReferenceDate) = 30),
    CHECK ((ValueStatus = 'AVAILABLE' AND Population IS NOT NULL) OR
           (ValueStatus <> 'AVAILABLE' AND Population IS NULL))
);
CREATE TABLE demography.IndicatorType (
    IndicatorCode varchar(40) PRIMARY KEY,
    IndicatorName nvarchar(150) NOT NULL,
    Unit varchar(40) NOT NULL
);
CREATE TABLE demography.PopulationIndicator (
    ReleaseId bigint NOT NULL REFERENCES geo.DataRelease(ReleaseId),
    GeographyId bigint NOT NULL REFERENCES geo.Geography(GeographyId),
    PeriodStart date NOT NULL,
    PeriodEnd date NOT NULL,
    IndicatorCode varchar(40) NOT NULL REFERENCES demography.IndicatorType(IndicatorCode),
    AgeBandId int NOT NULL REFERENCES demography.AgeBand(AgeBandId),
    SexCode varchar(20) NOT NULL REFERENCES demography.Sex(SexCode),
    IndicatorValue decimal(24,8) NULL,
    ValueStatus varchar(30) NOT NULL,
    PRIMARY KEY (ReleaseId, GeographyId, PeriodStart, PeriodEnd,
                 IndicatorCode, AgeBandId, SexCode),
    CHECK (PeriodEnd >= PeriodStart),
    CHECK ((ValueStatus = 'AVAILABLE' AND IndicatorValue IS NOT NULL) OR
           (ValueStatus <> 'AVAILABLE' AND IndicatorValue IS NULL))
);
CREATE INDEX IX_PostcodeObservation_Postcode
    ON geo.PostcodeObservation(PostcodeId, ReleaseId);
CREATE INDEX IX_PostcodeGeography_Geography
    ON geo.PostcodeGeography(GeographyId, ObservationId);
CREATE INDEX IX_PopulationEstimate_GeographyDate
    ON demography.PopulationEstimate(GeographyId, ReferenceDate, ReleaseId);
```

### 5.2 Grain and mapping rules

- DataRelease: one immutable input asset/edition/hash. If multiple assets form an edition, use a release manifest and atomic publication group; decide manifest representation during implementation. Keep source file and sheet/row lineage in staging or import audit metadata.
- Geography: one code, code system, type and boundary definition. Populate names from included lookup files or population tables; allow unresolved names without inventing them. Unknown, not applicable and dummy codes must be identified from the release guide, not promoted to real geographies. UK aggregates have no constituent-country code. Do not merge areas solely by name or code without checking boundary definition.
- Postcode: uppercase compact unit postcode; preserve display form. Observation: postcode lifecycle occurrence per quarterly release. YYYYMM introduction/termination values use first day of month as storage convention, not an asserted exact date. Verify re-use and duplicate occurrence rules against source files. Missing introduction dates require an explicit quarantine/handling policy before enforcing NOT NULL. Never infer termination from absence alone.
- PostcodeGeography: one assignment per source geography field and observation. Versioned geography fields must be mapped using the guide. Hierarchy permits multiple parents/types; reject cycles and use only the intended relationship for aggregation.
- PopulationEstimate: one published estimate per release, area/boundary, reference date, age band and sex category. Seed total, individual ages and open-ended bands (e.g. 90+ only if supplied). Preserve source totals and avoid adding them to component ages or sexes. Missing/suppressed values are NULL with a reason, never zero. Use only one authoritative series per reporting query.
- PopulationIndicator: separate grain for median age, density, births, deaths and migration components, with units and reference periods from source. Signed net migration is permitted; counts and rates are not interchangeable. Do not treat median age or density as additive.
- Coordinates: retain quality indicators, convert documented missing sentinels to NULL. Only create SQL Server geography points after confirming datum and valid coordinate pairs, using `geography::Point(Latitude, Longitude, 4326)` for WGS84. Do not assume NI grid coordinates use the same CRS as GB.

### 5.3 Illustrative source mapping

| Source | Field / concept | Destination |
|---|---|---|
| ONSPD | pcds / pcd7 / pcd8 | DisplayPostcode, NormalisedPostcode; retain originals as needed |
| ONSPD | dointr / doterm | IntroductionMonth / TerminationMonth |
| ONSPD | lat / long | Latitude / Longitude |
| ONSPD | east1m / north1m / gridind | Easting / Northing / GridQuality |
| ONSPD | usrtypind | UserType |
| ONSPD | country and local authority fields (e.g. ctry25cd, lad25cd in older hosted metadata) | Geography / PostcodeGeography |
| ONSPD | ward, constituency, output area, other versioned codes | Geography / PostcodeGeography |
| Population | administrative code, name, boundary definition | Geography |
| Population | estimate year, sex, age column and count | PopulationEstimate |
| Population | supplementary measures | PopulationIndicator |

Field names are illustrative from published metadata [S10], not a verified November ZIP header. Preserve unmodelled source attributes in raw archive or SourceFields; avoid storing redundant JSON for every row unless justified. Workbook sheets, headers, missing value markers and revision notes must be profiled before coding.

## 6. Processing design

1. Initialise: validate plugin configuration, database schema version, rights approval and disk capacity.
2. Extract: discover edition from official landing page; resolve HTTPS download link against allowed host policy; download to temporary file with bounded retries, timeouts and size limits; hash bytes and retain source manifest. Skip already published identical edition/hash; a new hash is a potential revision, not a duplicate. Reject unexpected redirects/content types and unsafe archive paths or expansion sizes.
3. Transform: stream CSV records or XLSX sheets; map by validated header rather than positional assumptions; normalise codes and dates; unpivot age columns; capture errors and provenance. Avoid loading entire datasets into heap. Use schema-specific adapters for older editions.
4. Load: use run-isolated staging, batch JDBC or SQL Server bulk copy, set-based inserts and updates with uniqueness constraints. Coordinate concurrent shared dimension upserts with transactions and suitable locks/retry policy. Publish only after reconciliation; failures leave previous published release available.
5. Finalise: record counts, rejected rows, source hash, release, elapsed time, revision status and outcome using core logging/run infrastructure. Clean temporary files according to retention policy. Dry-run may download and validate, but must not publish or change permanent dataset tables.

Suggested configuration: dataset landing URL, optional pinned edition/asset URL, allowed hosts, download directory, batch size, maximum bytes and uncompressed bytes, retry limits, historical start year, licence approval reference and retention policy. Use current application/database configuration conventions rather than inventing a parallel configuration system. Do not store licence documents or credentials in public Git.

## 7. Reporting and release selection

Provide `geo.vCurrentPostcode` (latest approved complete ONSPD snapshot, active records only), `geo.vPostcodeHistory` (all published observations), `geo.vPostcodeGeography` (release-aware mappings), and `demography.vPopulationLatest` (approved authoritative estimate release for each reference date and compatible boundary series). Define release preference explicitly from publisher revision metadata, not simply greatest surrogate key or download time. Expose source release and boundary version. Provide a local-authority population view using totals only; join postcode mapping to exactly one compatible geography type/version. Where boundary versions differ, report unmatched areas or use a separately validated official crosswalk. No postcode-level population estimates are produced. Preserve as-published historical series and never mix them silently with rebased revisions.

Quarterly snapshots cost storage but preserve reproducibility; evaluate compression, partitioning and spatial indexing after profiling. Do not delete historical snapshots without an explicit retention decision.

## 8. Alternatives and consequences

- NSPL: useful for best-fit statistical allocation, but distinct from ONSPD point-based geography; defer to a separate dataset to prevent mixing methods.
- Code-Point Open: insufficient for mandatory NI coverage. OSM: coverage varies and adds separate licensing obligations; not the primary source. Commercial PAF: unnecessary for unit postcode lookup.
- Separate national population plugins: valuable for finer geographies, but consolidated ONS dataset avoids initial fragmentation. Defer small-area ingestion.
- One combined plugin: rejected because publication schedules and failure modes differ. Shared schema adds migration coordination but allows independent execution.
- Full snapshots versus change-only storage: select snapshots initially for auditability; optimise later based on measured storage and runtime.

## 9. Acceptance and testing

- Both plugins independently register and execute through CLI and GUI, including dry-run.
- Verify presence of England, Wales, Scotland and Northern Ireland in each intended UK-wide release; check active BT postcodes and NI administrative population rows; distinguish non-geographic records and Crown Dependencies from UK coverage.
- Compare counts against source manifest and published population totals for matching date, geography, age and sex. Record source rounding or revisions; never silently discard discrepancies.
- Test ZIP variants, CSV quoting/BOM, Excel sheet changes, missing markers, date parsing, postcode normalisation, reintroduced postcodes, coordinate sentinels, boundary changes and historical revisions.
- Test duplicate downloads, revised bytes, simultaneous plugin execution, failed imports, restart, rollback and dry-run; no partial publication or duplicated fact grain.
- Validate licensing gate and export controls; include release attribution in documentation/report outputs.
- Unit tests with synthetic data; integration tests on SQL Server; measure memory, disk and import time on real approved datasets.

## 10. Implementation sequence and open decisions

1. Confirm ADR number and module dependencies in current main; inspect existing schema/setup migration conventions and third-party register.
2. Obtain and review current release archives, ONSPD user guide and NI licence; confirm intended use is authorised. Verify actual direct asset URLs and field layouts.
3. Finalise shared schema, release-manifest and publication strategy; create versioned migrations and integration tests.
4. Implement postcode plugin and geographical lookups; implement population plugin independently against shared schema. Reuse generic parsing/validation utilities where dependency rules allow.
5. Reconcile all four countries; create reporting views, documentation, operational instructions and licensing notices.
6. Review historical backfill and optional supplementary indicators before extending scope.

Outstanding: current repository and database schema have not been inspected; exact migration numbering, package paths, existing library versions, DimDate integration, workbook mappings, archive sizes, direct download URLs and licence approval remain to be confirmed. The November 2026 catalogue entry was found in search but could not be opened directly during research. No archives were downloaded, SQL executed, code implemented or repository modified. This ADR is a proposal, not an approved licence determination or production migration.
