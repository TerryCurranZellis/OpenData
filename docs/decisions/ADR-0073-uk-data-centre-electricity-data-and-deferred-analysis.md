# ADR-0073: UK data centre electricity data acquisition and deferred demand analysis

- Status: Proposed; implementation deferred until completion of 4.5.0
- Date: 2026-12-15
- Decision owners: OpenData maintainers
- Project: OpenData
- Target: Post-4.5.0 release; version to be agreed
- Target database: SQL Server — OpenData
- Future project: `OpenDataAnlysis` (working name supplied by the project owner; spelling to be confirmed before repository creation)
- Related decisions: ADR-0042 (side-effect-free dry-run), ADR-0047 (database-backed configuration), ADR-0048 (plugin registry and lifecycle), ADR-0060 (build verification), ADR-0061 (module-owned tests), ADR-0064 (consolidated plugin module), ADR-0065 (shared functionality), ADR-0066 (UK postcode and population data), ADR-0068 (provider package structure), ADR-0069 (centralised metadata and defaults), ADR-0070 (configuration synchronisation and backup), ADR-0071 (module simplification and generic framework services), ADR-0072 (proposed extended data format parsing and structured data acquisition).

## 1. Context

The UK has an expanding population of operational, proposed and under-construction data centres, including colocation, hyperscale, AI, high-performance computing and enterprise facilities. There is no demonstrated complete, openly accessible site-level register containing historical metered electricity consumption, current electrical capacity and future development requirements for all these facilities. Public registers overlap and differ in their definition of a site, their coverage and their capacity measures. Electricity network publications often aggregate or anonymise records. Planning documents may describe maximum design capacity rather than the capacity actually installed or used.

OpenData already provides the foundation for acquiring and storing energy and weather data. Extending that foundation to data centre information will enable future investigation of the contribution of data centres to national and regional electricity demand, historical growth, future generation requirements and grid constraints. It is not necessary to implement forecasting, machine learning or analytical reporting in OpenData itself.

Evidence establishing the need for separate measures:

- DESNZ published GB data centre electricity consumption for 2020–2024 on 30 June 2026 [S01]. It reports approximately 4.5 TWh of grid electricity use in 2024 for its defined population of external-facing data centres. The series excludes internal enterprise facilities and directly consumed on-site generation. It is not a comprehensive UK-wide site-level meter register.
- DSIT's 2024 capacity study estimates colocation IT capacity, not actual electricity consumed [S02]. Its study population and units must remain identifiable.
- Ofgem's December 2026 queue analysis reports 75.8 GW of identified prospective GB data centre connection demand, split between transmission (58.3 GW) and distribution (17.5 GW) [S03]. These are requested connections, not a forecast of realised demand. A connection request can be speculative, overlap another request or never be energised.
- UK Power Networks publishes data centre capacity by local authority and anonymised demand profiles [S04–S05]. The latter are based on apparent-power utilisation relative to maximum import capacity, not directly on named-site IT utilisation or metered MWh. Access may require registration.

These figures are contextual examples, not inputs to be hard-coded. Import the underlying release, definitions and revisions wherever access and licence permit.

## 2. Decision

Adopt a two-project architecture with a stable data contract between acquisition and analysis.

### 2.1 OpenData: acquisition, integration and publication

After 4.5.0 is finalised, implement **one independently executable logical plugin for each approved data source**, together with one overall integration plugin (`datacentre`). Each source plugin and the overall plugin must implement their own Initialise–Extract–Transform–Load–Finalise lifecycle and have dedicated root, `extract`, `transform` and `load` packages. The overall plugin is itself an ETL plugin, not merely a launcher or a wrapper around the source plugins. Maintain the existing consolidated `opendata-plugins` module (ADR-0064); independently registered plugins do not require separate Maven modules. Where a suitable source plugin already exists (e.g. electricity or weather), reuse or extend it rather than creating a duplicate collector. A register row grouping multiple independent publishers or feeds is a discovery grouping only, not permission to combine them into a single new source plugin. Section 5 specifies the integration contract and execution order.

OpenData shall:

1. Discover, download and retain all relevant, lawfully accessible source releases and their metadata, starting with machine-readable official and public datasets.
2. Maintain a UK-wide register of publicly evidenced facilities, campuses, projects and phases, including operational, closed, cancelled, deferred and proposed developments. Record gaps rather than claiming exhaustive coverage.
3. Normalise source units, dates, identifiers, geographical codes, status and measure semantics; retain original values and provenance.
4. Reconcile duplicate records with transparent deterministic matching and reviewable exceptions. Do not perform probabilistic electricity-demand imputation or ML-based matching in the initial implementation.
5. Persist source observations and historical revisions in SQL Server and retain source artefacts at native resolution where permitted and practicable.
6. Provide monthly and annual summaries of observed data, with coverage and quality indicators; preserve subdaily data in archive or detail storage for future analysis.
7. Import published third-party forecasts and scenarios as source observations, without treating them as measured demand or OpenData-generated predictions.
8. Publish versioned, read-only SQL views and optional reproducible exports for a future analysis consumer.

### 2.2 OpenDataAnlysis: separate future project — on hold

Create no repository, code, build module, dependency, model, dashboard or forecast engine for this project at present. Record the requirements in Section 10 so that the future project can be developed independently once suitable data has been acquired and validated. It should read the OpenData published data contract, not invoke the ETL implementation or write back into acquisition tables.

A Java/Maven implementation is a reasonable initial option given the existing project environment; Python or a hybrid approach remains an alternative for advanced forecasting. The language, ML libraries, hardware and model choices are explicitly deferred. No new ML dependency shall be added to OpenData as part of this ADR.

### 2.3 Scope and time horizon

- UK coverage includes England, Scotland, Wales and Northern Ireland. Keep Great Britain, UK and all-island Ireland statistical boundaries distinct.
- Include physical computing facilities of all known types and sizes, not only AI or large colocation sites. Distinguish cloud regions, availability zones and commercial brands from actual physical buildings. Include closed facilities for historical analysis.
- Initial historical target: 2000 onwards where documented; ingest older relevant observations if available. Start with the best supported periods (DESNZ 2020–2024; published current and historic registers), then backfill earlier evidence.
- Collect published development and electricity-system projections through 2050 and beyond where available. A 2050 horizon is a proposed analytical target, not a claim that site-level forecasts exist to that date.
- Do not collect non-public site security details, individual customer meter identifiers or confidential infrastructure records; respect anonymisation and publication restrictions.

## 3. Source register

Source discovery dated 15 December 2026. The following register distinguishes **V** (specific publication, dataset or download listing located during this ADR investigation) from **C** (candidate discovery endpoint or supplementary source requiring detailed verification). V does not mean the asset has been downloaded, parsed, licensed for the intended use or accepted for production. URLs are landing or discovery endpoints unless explicitly identified as assets. All cadences below are recommended checks, not guarantees of publisher release frequency. Source IDs are local to this ADR.

### 3.1 Core data centre sources

| ID | Source and discovery URL | Expected data / coverage | Access and proposed check | Evidence |
|---|---|---|---|---|
| S01 | [DESNZ — Data centre electricity consumption, GB, 2020–2024](https://www.gov.uk/government/publications/energy-trends-june-2026-special-feature-article-data-centre-electricity-consumption-in-great-britain-2020-to-2024) | Official statistics in development; annual grid consumption and published site counts, national and subnational tables; restricted population | XLSX and methodology report; on release; first priority | V |
| S02 | [DSIT — Estimate of Data Centre Capacity: Great Britain 2024](https://www.gov.uk/government/publications/estimate-of-data-centre-capacity-great-britain-2024/estimate-of-data-centre-capacity-great-britain-2024) | Estimated colocation IT capacity by geography; baseline; underlying internal records not assumed public | Published tables; on release | V |
| S03 | [Ofgem — Demand connections: data centre queue analysis](https://www.ofgem.gov.uk/transparency-document/demand-connections-data-centre-queue-analysis) | GB transmission/distribution queue size, capacity, connection dates, development categories and limitations | Report and any accompanying tables; on release | V |
| S04 | [UKPN — Data Centres by Local Authority](https://ukpowernetworks.opendatasoft.com/explore/assets/ukpn-data-centres-by-local-authority/) | Operational and committed pipeline import capacity, including MVA, by local authority in UKPN area | Portal export/API; registration/licence check; monthly | V |
| S05 | [UKPN — Data Centre Demand Profiles](https://ukpowernetworks.opendatasoft.com/explore/assets/ukpn-data-centre-demand-profiles/) | Anonymised half-hourly apparent-power utilisation profiles from observed data since 2023, grouped by published categories | Portal export/API; registration may be required; quarterly check | V |
| S06 | [Data Centre Tracker — UK pipeline](https://datacentretracker.uk/data-centres/pipeline/) | UK names, operators, town, area, nation, status, published MW, planning references, source links; operational and pipeline records | CSV advertised; weekly; resolve download and reuse permission | V |
| S07 | [AI Energy Intelligence — UK data centre tracker](https://aienergyintelligence.co.uk/uk-data-centre-tracker) | UK AI and hyperscale projects, capacity classifications, status, source evidence, planning and grid readiness | CSV advertised; weekly; distinguish Growth Zones from projects | V |
| S08 | [Data Centres Near Me — download](https://datacentresnearme.co.uk/data/) | UK site directory and geographical details, supplementary aliases and status | CSV/JSON advertised; weekly; publisher attribution and licence review | V |
| S09 | [Data Centre Watch UK](https://datacentrewatch.org.uk/data) | UK canonical sites, operating/development status and published capacity | Online register; confirm export/API or permission; weekly | V |
| S10 | [Data Center Clock](https://datacenterclock.com/data/) | UK area time series, supplementary site and project mapping and derived energy indicators | CSV discovery; monthly; trace secondary figures back to primary sources | V |
| S11 | [UK Independent Data Centre Map](https://www.datacentremap.co.uk/) | Planning status, facilities and supplementary published capacity | Confirm export, scope and terms; monthly | C |
| S12 | [Epoch AI — AI data centres](https://epoch.ai/data/ai-data-centers), [methodology](https://epoch.ai/data/data-centers-documentation) | Selected large international AI sites, construction timelines, estimated power and computing hardware; filter UK, retain estimation method | Published CSVs and ZIP, including `data_centers.csv` and `data_center_timelines.csv`; monthly | V |
| S13 | [PeeringDB](https://www.peeringdb.com/), [API documentation](https://docs.peeringdb.com/api_specs/) | Network interconnection facility IDs, names, addresses, operators; not an electricity-capacity register | API; verify access limits and data licence; monthly | C |
| S14 | [Data Center Atlas](https://kiankyars.github.io/datacenter-atlas/?country=GB) | International site observations, coordinates, capacity where present; mixed sources | CSV/GeoJSON advertised; review source and geometry terms; monthly | V |
| S15 | [DataCenterMap](https://www.datacentermap.com/), [DataCenters.com](https://www.datacenters.com/), [DC Atlas](https://dcatlas.io/), [DC Market Insights](https://www.dcmarketinsights.com/) | Commercial discovery, operator cross-references and possible capacity details | Manual or licensed API/export only; quarterly; optional | C |
| S16 | [ONS — Data centres and the UK National Accounts](https://www.ons.gov.uk/economy/nationalaccounts/uksectoraccounts/methodologies/datacentresandtheuknationalaccounts) | Definitions, historical context and investment measurement methodology; not a comprehensive site list | Publication and cited research; annual check | V |
| S17 | [UK Compute Roadmap](https://www.gov.uk/government/publications/uk-compute-roadmap/uk-compute-roadmap) and [UK government search](https://www.gov.uk/search/all) | National AI capacity ambitions, AI Growth Zones and government announcements; separate policy targets from committed developments | Documents and public announcements; monthly | V |
| S18 | Operator/developer disclosures: [Equinix](https://www.equinix.com/), [Digital Realty](https://www.digitalrealty.com/), [Vantage](https://vantage-dc.com/), [NTT](https://services.global.ntt/), [Virtus](https://virtusdatacentres.com/), [Kao Data](https://kaodata.com/), [Ark](https://arkdatacentres.co.uk/), [AWS](https://aws.amazon.com/), [Microsoft](https://www.microsoft.com/), [Google](https://www.google.com/about/datacenters/) and others | Site names, commissioning, expansion, published design capacities, PUE and sustainability reports; company-global metrics must not be attributed to UK sites | Approved site pages, announcements and reports; quarterly/event-driven; no unrestricted scraping assumption | C |

For S12, the publisher currently advertises https://epoch.ai/data/data_centers/data_centers.zip. For all download endpoints, store the resolved URL, exact asset hash and release metadata; test content and licence at onboarding. For S06–S11, compare original evidence URLs to identify shared upstream data. Independent-looking trackers may derive their records from the same planning document or each other; do not count repetitions as independent corroboration.

### 3.2 Electricity network, supply and demand sources

| ID | Source and discovery URL | Expected use | Access and proposed check | Evidence |
|---|---|---|---|---|
| S19 | [NESO Historic Demand Data](https://www.neso.energy/data-portal/historic-demand-data) | GB settlement-period demand, embedded generation and interconnector outturn; historical denominator and future validation | CKAN catalogue/API and CSV; daily/weekly incremental, annual recheck; reuse existing electric ingestion | V |
| S20 | [NESO Demand Data Update](https://www.neso.energy/data-portal/daily-demand-update/demand_data_update) | Recent demand outturn and short-term forecast fields; revisions | CKAN API/CSV; daily; do not double-count S19 | V |
| S21 | [NESO Electricity Demand Summary ED1](https://www.neso.energy/data-portal/fes-electricity-demand-summary-data-table-ed1) and [2026 edition](https://www.neso.energy/data-portal/fes-electricity-demand-summary-data-table-ed1/electricity_demand_summary_ed1_2026) | Published FES/ten-year outlook electricity-demand pathways; check sector and scenario detail per edition | CKAN/CSV; on publication | V |
| S22 | [NESO Data Portal](https://www.neso.energy/data-portal), [FES](https://www.neso.energy/publications/future-energy-scenarios-fes) | Generation mix, installed capacity, transmission connections, future supply/demand, seasonal adequacy and spatial planning; catalogue discovery | CKAN/CSV/reports; daily to annual by dataset | V |
| S23 | [DESNZ Energy Trends electricity](https://www.gov.uk/government/statistics/electricity-section-5-energy-trends) | UK generation, fuel mix, trade, monthly availability/consumption (ET 5.5), quarterly balance (ET 5.2) | XLSX/ODS; monthly/quarterly | V |
| S24 | [DESNZ subnational electricity consumption](https://www.gov.uk/government/collections/sub-national-electricity-consumption-data), [regional and local authority data](https://www.gov.uk/government/statistics/regional-and-local-authority-electricity-consumption-statistics) | Regional/local-authority total and non-domestic consumption; GB and separate NI releases; denominators, not data centre attribution | XLSX; annual; revisions and boundary versions | V |
| S25 | [UKPN Open Data Portal](https://www.ukpowernetworks.co.uk/our-company/open-data-portal) | London, South East and East of England; demand queue, contracted capacity, DFES, headroom and additional utilisation datasets | Portal/API/exports; monthly or on release | V |
| S26 | [National Grid Electricity Distribution](https://connecteddata.nationalgrid.co.uk/) | Midlands, South West and South Wales; connection queues, demand headroom, LTDS and DFES | CKAN/portal, CSV/XLSX; monthly or on release | V |
| S27 | [SSEN Distribution](https://data.ssen.co.uk/) | North Scotland and central southern England; DFES, capacity and demand publications | Portal, CSV/API where supported; monthly or on release | V |
| S28 | [SP Energy Networks](https://spenergynetworks.opendatasoft.com/pages/home/) | Central/southern Scotland, North Wales, Merseyside/Cheshire and adjacent areas; demand and network forecasts | Portal/exports; monthly or on release | V |
| S29 | [Northern Powergrid](https://northernpowergrid.opendatasoft.com/pages/home/) | North East, Yorkshire and northern Lincolnshire; large-scale demand, LTDS, DFES and capacity | Portal/exports; monthly or on release | V |
| S30 | [SP Electricity North West](https://www.enwl.co.uk/future-energy/data-and-digitalisation/data-portal/) | North West England; DFES, demand capacity and published network forecasts | Portal/exports; monthly or on release | V |
| S31 | [NIE Networks](https://www.nienetworks.co.uk/) | Northern Ireland distribution capacity, connections and future demand publications | Discover open data hub, API/export and licence; monthly or on release | C |
| S32 | [SONI](https://www.soni.ltd.uk/) and [EirGrid](https://www.eirgrid.ie/) | NI-specific demand and generation capacity statements, system outturn and scenarios; all-island totals must be distinguished | Published statements and approved data interfaces; on release/daily if supported | C |
| S33 | [Elexon Insights](https://bmrs.elexon.co.uk/) | GB balancing, generation by fuel, demand, market and settlement data; complement rather than duplicate NESO | API/exports; daily; confirm terms and dataset definitions | C |
| S34 | [DESNZ Renewable Energy Planning Database](https://www.gov.uk/government/publications/renewable-energy-planning-database-monthly-extract) | Published UK renewable development status and capacity; future supply-side context | Spreadsheet/CSV as available; monthly check | C |
| S35 | [Ofgem data and research](https://www.ofgem.gov.uk/), [Energy Networks Association](https://www.energynetworks.org/) | Connection reform, distribution/transmission publications, network coverage and methodology | Publications; monthly/on release | C |
| S36 | [DESNZ electricity statistics](https://www.gov.uk/government/collections/electricity-statistics) | Long-run electricity series, installed capacity, generation and consumption; supplement existing sources | XLSX/ODS; annual/on release | V |

DFES = Distribution Future Energy Scenarios; LTDS = Long Term Development Statement. A distribution network forecast, capacity heatmap or embedded capacity register does not necessarily identify data centre customers. Import available demand-side data only under its actual measure and scope. In particular, generation/export connection registers are not evidence of electricity import demand. Avoid duplicating existing electricity plugins or their data; prefer shared views. Extend an existing source plugin for compatible releases of its own dataset, or register a separate source plugin for an additional independent feed.

### 3.3 Planning, geography, weather and additional evidence

| ID | Source and discovery URL | Purpose and constraints | Proposed check | Evidence |
|---|---|---|---|---|
| S37 | [MHCLG Planning Data](https://www.planning.data.gov.uk/), [API docs](https://www.planning.data.gov.uk/docs) | England planning datasets, application and geography discovery; coverage is not assumed comprehensive | Monthly; CSV/GeoJSON/API where available | V |
| S38 | [Planning Portal](https://www.planningportal.co.uk/), [GOV.UK planning search](https://www.gov.uk/search-register-planning-decisions) | English/Welsh local planning authority discovery; application documents and decisions via councils | Monthly; manual/approved connectors | C |
| S39 | [Scottish Government planning](https://www.gov.scot/policies/planning-architecture/), [ePlanning Scotland](https://www.eplanning.scot/) | Scottish planning application discovery, council decisions and national policy | Monthly; individual authority access | C |
| S40 | [Welsh Government planning](https://www.gov.wales/planning), [Planning and Environment Decisions Wales](https://www.gov.wales/planning-and-environment-decisions-wales) | Welsh policy, major developments and planning decisions; local authority records | Monthly | C |
| S41 | [NI Planning Portal](https://planningregister.planningsystemni.gov.uk/) | NI planning applications and decisions | Monthly; verify export/permission | C |
| S42 | [Planning Inspectorate national infrastructure projects](https://national-infrastructure-consenting.planninginspectorate.gov.uk/) | Relevant nationally significant infrastructure and associated grid projects; where applicable | Monthly | C |
| S43 | [Environment Agency public registers](https://environment.data.gov.uk/public-register/view/index), [NRW](https://naturalresources.wales/), [SEPA](https://www.sepa.org.uk/), [DAERA](https://www.daera-ni.gov.uk/) | Environmental permits and supporting evidence; standby generator rating is not facility electricity demand | Quarterly; permit-specific terms and restrictions | C |
| S44 | [ONS Open Geography Portal](https://geoportal.statistics.gov.uk/), [ONS postcode products](https://www.ons.gov.uk/methodology/geography/geographicalproducts/postcodeproducts) | UK geography codes, boundary editions, postcode crosswalks; coordinate matching and geographic rollups | Quarterly; align with ADR-0066 and NI restrictions | C |
| S45 | [OpenStreetMap](https://www.openstreetmap.org/), [ODbL guidance](https://www.openstreetmap.org/copyright) | Optional public facility geography and name corroboration; coverage incomplete; separate licence obligations | Quarterly; approved bulk extract rather than unrestricted public API queries | C |
| S46 | [Open-Meteo historical weather](https://open-meteo.com/en/docs/historical-weather-api), [Met Office data](https://www.metoffice.gov.uk/services/data) | Temperature, humidity and relevant weather for future cooling-demand modelling; geographic/time alignment | Daily/monthly; reuse existing weather plugin, extend only with evidence of need | C |
| S47 | [Companies House API](https://developer.company-information.service.gov.uk/) | Legal entity identifiers and ownership-change corroboration; registered office is not the facility address | Quarterly; rate limits and data minimisation | C |
| S48 | [IEA Energy and AI](https://www.iea.org/reports/energy-and-ai) | International benchmark and methodology for AI/electricity demand scenarios | On publication; geography and licence limitations | C |
| S49 | [Climate Change Committee](https://www.theccc.org.uk/) | UK decarbonisation pathways and assumptions for future supply/demand analysis | On publication | C |
| S50 | [UK Parliament research briefings](https://commonslibrary.parliament.uk/), [written questions](https://questions-statements.parliament.uk/) | Historical policy, published capacity estimates and references to underlying datasets | Monthly; primary source preferred | C |

Planning documents of interest include application forms, design and access statements, environmental statements, energy strategies, decision notices and amendments. Extract only relevant published facility facts with application reference, document date and page/section. Preserve original expressions such as “up to”, “initial phase” and “ultimate build-out”. Do not assume planning application submission/approval is equivalent to a grid connection or commissioning. Restrict acquisition to permitted public materials; do not mirror entire council document libraries.

### 3.4 Source prioritisation and onboarding

- Priority 1: S01–S08, S19–S25 and existing OpenData electricity data. Establish reliable primary reference measures and a machine-readable site inventory.
- Priority 2: S09–S18, S26–S32, S37–S44. Close national and planning coverage gaps and add historical evidence.
- Priority 3: S33–S36, S45–S50 and additional operator/academic sources. Extend supply context and future analytical features where not already collected.
- For every source, document owner, dataset ID, actual downloadable asset(s), schema/sample, data dictionary, geographical scope, time grain, earliest/latest reference period, update cadence, status definitions, units, revision behaviour, known omissions, licence, access mechanism, authentication, limits, estimated volume and acceptance tests.
- Record `AVAILABLE`, `REQUIRES_APPROVAL`, `RESTRICTED`, `UNAVAILABLE` or `RETIRED` for acquisition status. Record failed attempts and missing sources explicitly. Sources without permission remain catalogue entries, not enabled collectors.

## 4. Licensing, governance and provenance

Free public viewing is not permission to download repeatedly, redistribute or train models. Apply release-specific terms and existing OpenData licensing policy. Government material may be covered by [OGL v3](https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/), subject to exceptions; NESO licenses individual datasets; UKPN portal data may be subject to attribution, registration or shared-data conditions. Independent registers may include third-party database rights. Verify the exact licence and permitted transformations for each asset before enabling collection. Store the licence version, evidence, required notices, allowed purposes, redistribution restrictions and approval decision. Retain source attribution in views/exports as appropriate. Evaluate ML training rights separately before future model development.

Use authorised API credentials through the existing configuration/secret-management mechanism; never embed credentials, protected source files or real restricted fixtures in Git. Do not bypass paywalls, access controls or publisher rate limits. For anonymised or geographically suppressed data, preserve suppression and do not attempt to re-identify facilities. Restrict data to necessary publicly released business/facility facts. Honour contractual deletion requirements even where the default retention policy calls for full history.

Provenance for every release and observation: provider/dataset ID, native record ID, source URL and resolved asset URL, publication/retrieval/reference timestamps, revision/edition, licence, SHA-256, parser version, source row or document/page locator, import run, original value/unit and quality status. Store explicit source-parent relationships for republished figures so apparent corroboration is not inflated. Retain evidence that supports corrections and manual reconciliation decisions.

## 5. Plugin architecture and execution contract

### 5.1 Source plugins and overall plugin

The project owner requires a distinct plugin per source, each with its own Extract, Transform and Load sections, and a separate overall plugin implementing those same sections. The following design is mandatory for implementation of this ADR. Each plugin has its own ID, registration, definition, configuration, run state, source metadata, logging, dry-run behaviour and tests. A source is an independently acquired dataset/feed with a distinct data contract; multiple files or annual editions of the same feed are releases, not new plugins. A publisher supplying independently versioned feeds (e.g. UKPN local-authority capacity and demand profiles) has distinct plugins for those feeds. Reuse compatible existing registered source plugins; record the mapping and any required extensions during onboarding.

| Proposed plugin ID | Source / role | Extract | Transform | Load |
|---|---|---|---|---|
| `datacentre-desnz-consumption` | S01 | Discover/download official workbook | Validate sheet grain, units, years, suppression and scope | Release-specific measured aggregate observations |
| `datacentre-dsit-capacity` | S02 | Acquire capacity study tables | Normalise IT MW and geography | Published capacity estimates |
| `datacentre-ofgem-queue` | S03 | Acquire report/tables | Parse reported queue stages, scope and connection years | Aggregate queue observations, report vintage |
| `datacentre-ukpn-capacity` | S04 | Retrieve portal dataset | Validate geography, MVA, current/committed categories | Regional connection observations |
| `datacentre-ukpn-profiles` | S05 | Retrieve authorised profile data | Preserve relative utilisation, intervals, category and methodology | Profile observations and summaries where valid |
| `datacentre-tracker` | S06 | Download approved CSV | Normalise names, locations, dates and capacity assertions | Source-local facility observations |
| `datacentre-ai-energy-intelligence` | S07 | Download approved CSV | Map project/phase, IT/grid figures and status | Source-local project observations |
| `datacentre-near-me` | S08 | Download CSV or JSON (one authoritative representation) | Normalise facility identifiers and geography | Source-local facility observations |
| `datacentre-watch` | S09 | Approved export or interface | Normalise facility/project facts | Source-local observations |
| `datacentre-clock` | S10 | Download approved datasets | Record derived measures and upstream lineage | Source-local observations |
| `datacentre-independent-map` | S11 | Acquire approved register | Normalise cited facility/project evidence | Source-local observations |
| `datacentre-epoch-ai` | S12 | Download release archive | UK filter; preserve estimated capacity and timeline | Source-local estimates and events |
| `datacentre-peeringdb` | S13 | Approved API | Facility identity/address validation | Source-local reference data |
| `datacentre-atlas` | S14 | Approved file export | Coordinate and capacity normalisation | Source-local observations |
| Separate IDs for each further approved directory, operator, planning feed, DNO and other dataset | S15–S50 | Source-specific acquisition | Source-specific validation and normalisation | Source-specific observations / reference facts |
| Existing registered electricity, weather and geography plugins, as applicable | S19–S22, S44, S46 and other overlapping sources | Retain existing acquisition | Extend only where justified | Reuse existing published facts via views |
| **`datacentre`** | **Overall integration** | **Read successfully published source releases and approved reference views from SQL Server** | **Cross-source reconciliation, identity resolution, history, quality checks, monthly/annual observed summaries** | **Atomically publish a versioned integrated data centre register and consumer views** |

IDs are proposed, not registered; validate against the current registry's naming and uniqueness conventions. The table provides the initial implementation mapping; the source catalogue must expand grouped entries into one row per independently acquired feed (including each approved operator or planning authority) before onboarding. Candidate feeds without permission or adequate data are not implemented until approved. A manual source may have a source-specific plugin that extracts an approved local file, validates its schema and loads its evidence; do not pretend it has an automated remote endpoint.

### 5.2 Package and dependency structure

Follow ADR-0068: four packages per plugin (root plus `extract`, `transform`, `load`), with lifecycle initialisation and finalisation in the root. Example logical packages, subject to checking the current repository naming conventions:

```text
opendata-plugins
  com.towermarsh.opendata.plugin.datacentretracker
    extract
    transform
    load
  com.towermarsh.opendata.plugin.datacentredesnzconsumption
    extract
    transform
    load
  com.towermarsh.opendata.plugin.datacentreukpnprofiles
    extract
    transform
    load
  ... additional independently registered source plugins ...
  com.towermarsh.opendata.plugin.datacentre
    extract
    transform
    load
```

Every plugin implements the existing public API contracts; use API and common functionality permitted by the established Maven dependency rules. Reuse existing generic HTTP, retry, parsing, validation, JDBC, configuration, resource and logging mechanisms. No provider plugin imports classes from another provider plugin or invokes another provider's lifecycle directly. Keep provider-specific parsers in their owning plugin; promote genuinely reusable utilities to common only after checking dependency direction. Core owns orchestration, lifecycle execution, registry and concurrency. Do not introduce a reverse dependency from common/API to Core or from acquisition to analysis. Do not add a second execution engine, database pool or logging framework.

```mermaid
flowchart TD
    A[External source A] --> EA[Source A Extract]
    EA --> TA[Source A Transform]
    TA --> LA[Source A Load]
    B[External source B] --> EB[Source B Extract]
    EB --> TB[Source B Transform]
    TB --> LB[Source B Load]
    LA --> S[(Published source observations)]
    LB --> S
    R[(Existing electricity and reference views)] --> IE[Overall datacentre Extract]
    S --> IE
    IE --> IT[Overall datacentre Transform]
    IT --> IL[Overall datacentre Load]
    IL --> P[(Integrated register and monthly/yearly views)]
    P -. Future read-only contract .-> F[OpenDataAnlysis - deferred]
```

### 5.3 Lifecycle and scheduling

**Source plugin:** Initialise resolves validated configuration, permissions and run scope; Extract discovers and retrieves approved source releases (or reads approved manual input); Transform parses and standardises source-local records, validating units and preserving original facts; Load publishes immutable release-scoped observations transactionally; Finalise records outcome, counts, warnings, release IDs and cleans temporary resources. The source plugin does not reconcile facts from other sources or publish the integrated register.

**Overall plugin:** Initialise establishes a consistent manifest of eligible source release IDs and reference versions; Extract reads those persisted inputs, not the external sources; Transform reconciles identity, measures, events, relationships, historical versions, disagreements and coverage, and calculates factual summaries; Load stages and atomically publishes the integrated release and summary views; Finalise records the exact input manifest and output validation results. It must be possible to rerun integration after correction without re-downloading the external feeds. It must also be possible to rerun an individual source without running integration.

Execute source plugins independently and concurrently only where resources and publisher limits permit. After required source runs complete, run the overall plugin through the standard Core lifecycle; establish dependency-aware scheduling or an explicit two-stage invocation before enabling unattended full runs. The overall plugin must not assume `--plugin all` establishes ordering: existing parallel execution can otherwise read old or partially loaded data. Initially a documented sequential invocation or external approved orchestration is sufficient; any Core scheduler changes require design review. Do not make the overall plugin recursively invoke other plugins.

Required source unavailable or invalid: fail closed for a new integrated release, preserve last good publication and log the reason. Optional source unavailable: either reuse its most recent valid release within an approved freshness policy or publish with explicit missing/stale coverage indicators. Pin all input versions at run start; no mixed partial snapshots. Define per-source mandatory/optional status, maximum acceptable age, expected cadence, acquisition mode, limits, timeouts, retry, retention, date range and enablement using the versioned configuration catalogue (ADR-0070). New plugins remain disabled until configured and approved. Dry-run must not persist data, configuration, checkpoints or archive artefacts; use existing side-effect-free contract.

## 6. Data model and measure semantics

Use SQL Server with logical schemas proposed as `dc_source` (source releases and observations) and `dc` (reconciled facts and publication). Reuse existing run metadata, geography and date dimensions where compatible; extend date coverage through 2050 and support earlier evidence without assuming the existing dimension's range. Database names, keys, data types, DDL and migrations are subject to review against the post-4.5.0 schema. The following is a logical design, not executable DDL.

| Entity | Grain and important attributes |
|---|---|
| `SourceDataset`, `SourceRelease`, `SourceAsset` | Dataset contract, publication/retrieval dates, version/hash, licence, import status and immutable asset manifest |
| `SourceRecord`, `SourceObservation` | Native record, assertion, original text/value/unit, subject/grain, valid period, source locator, provenance, quality, revision |
| `Facility`, `Campus`, `FacilityRelationship` | Stable internal IDs, facility type, hierarchy and effective-dated relationships; campus is not a building |
| `Operator`, `OperatorRoleHistory`, `FacilityAlias` | Legal entity, operator/developer/owner/tenant roles and validity; aliases and source IDs |
| `LocationHistory` | Published locality, country, region, local authority code and boundary edition, postcode where licensed; coordinate provenance/precision |
| `Project`, `DevelopmentPhase`, `StatusEvent` | Planning, funding, construction, connection, commissioning, closure and cancellation; actual/anticipated dates separately |
| `PlanningApplication` | Authority/reference, decision, dates, amendment and evidence link |
| `CapacityObservation` | Subject/grain, capacity type, unit, phase, value/range/qualifier, observed/reported date, effective period and source |
| `ConnectionObservation` | Subject or published geography, connection stage, requested/contracted/energised capacity, expected energisation, source vintage |
| `EnergyObservation` | Facility or geography, measured/estimated category, import/gross/net scope, consumption and period; suppression and coverage |
| `DemandProfileObservation` | Published profile category, interval, physical value or relative utilisation, denominator, observed/representative profile flag |
| `ExternalForecastObservation` | Publisher, scenario, vintage, geography, measure, forecast period and assumptions; separate from actuals |
| `ResolutionDecision`, `RecordLink`, `QualityIssue` | Source-to-canonical mappings, review trail, ambiguity, conflicts, rule version, reviewer/time and supporting evidence |
| `IntegratedRelease`, `IntegratedReleaseInput` | Versioned publication, release IDs, configuration/rules version, quality status and lineage |
| `MonthlyObservationSummary`, `AnnualObservationSummary` | Published factual aggregates by subject/geography, measure and coverage; provenance, completeness and release ID |

Use null for unknown quantities; distinguish missing, not applicable, suppressed, zero, not reported and not collected. Never create pseudo site-level meter observations from a regional total. Retain effective time (when true), knowledge time (when published/observed) and ingestion time (when collected), with source revision and supersession links; corrections must not destroy older vintages. Track date precision (year, month, day, interval) and uncertain date ranges without inventing exact days. Use stable source keys and content hashes for idempotence; unchanged records should not multiply with weekly checks. Preserve meaningful source changes and full release manifests.

| Measure | Canonical unit | Rule |
|---|---|---|
| IT capacity, actual IT power | MW | Distinct capacity versus observed load; no assumption about utilisation |
| Facility electrical capacity | MW | IT plus facility overhead where defined; distinguish design, installed, available and occupied |
| Grid capacity (active / apparent) | MW / MVA | Requested, offered, contracted and energised separate; convert MVA to MW only with a stated applicable power factor |
| Electricity demand | MW | Interval average or explicitly stated peak; record interval and coverage |
| Electricity energy | MWh | Actual metered import, total facility energy and estimates are different measures; retain export/on-site generation scope |
| Utilisation | Fraction or % | Record denominator (IT capacity, available import capacity, apparent power, etc.) |
| PUE | Ratio | Total facility energy divided by IT energy for comparable period and boundary; separate actual, design and assumed PUE |
| Standby generator rating | MW/MVA as published | Separate installed backup capability; never substitute for demand |
| Facility count | Count | Count at declared grain, status and reference date; avoid counting campuses and component buildings twice |

Retain original units and qualifiers such as maximum, approximate, range, minimum and not yet installed. Use decimal precision appropriate to the source; do not manufacture significant digits. Standardise kW/MW/GW and kWh/MWh/GWh/TWh using exact scaling. Annual energy and average power are not interchangeable without the actual period duration. Published aggregated observations and independent site estimates must be separately identifiable and never summed into a single national total.

## 7. Reconciliation, history and data quality

Normalise punctuation, case, operator aliases, geographic identifiers and planning references. Match stable source IDs, exact authoritative planning references and verified facility identifiers first; corroborate with compatible location, operator and development-phase evidence. Nearby sites, common postcodes or identical operator names alone are insufficient. Allow one campus to have multiple buildings, phases, planning applications and connections. Preserve unresolved records, proposed matches, confidence reasons and manually reviewed links. Avoid forced matches. Store reversible merge/split decisions and rerun integration with a versioned rule set. Prefer authoritative primary evidence for each measure and date, not a global ranking of publishers. For disputed capacity preserve all assertions, applicability, scope and preferred observation rationale; no automatic averaging of incomparable MW values.

Distinguish operational (energised/commissioned with evidence), partly operational, construction, permitted, submitted, announced, deferred, cancelled, closed and unknown. Planning, connection, financing and construction states are independent dimensions; avoid mapping them to a single irreversible status progression. A disappearance from a tracker is not closure. Status, name, ownership, phase and capacity history must support as-of queries and prevent future knowledge leaking into retrospective analyses. Keep published anonymised observations at their original grain. Use published DESNZ aggregates and UKPN categories as comparison evidence, not site-level calibration targets until future analysis confirms population/boundary comparability.

Validate unit and time grain, non-negative values where appropriate, parent/child scope, duplicate source keys, release completeness, geography, plausible capacity bounds and source schema changes. Quarantine invalid records, emit exception reports and prevent unexplained material changes from automatic publication. Record coverage counts, missing capacity, missing dates, unresolved identities, conflicting values, and stale/absent sources by region and year. Test known overlap of parent campus and phased buildings, and source restatements. Unknown coverage remains unknown; never report all UK facilities as observed.

## 8. Data volume, storage and temporal summarisation

### 8.1 Retention policy

Collect all relevant permitted observations, not indiscriminately every document or duplicate export. Retain native source assets with checksum and metadata where licences and practical storage allow. Monthly and annual summaries are the default reporting grain, not the sole historical record. Subdaily measurements may be needed to assess peak coincidence, weather effects, seasonality and future ML features; deleting them would make later reconstruction impossible when publishers revise or remove data.

| Layer | Default resolution | Retention proposal |
|---|---|---|
| Source archive | Native CSV, JSON, XLSX, permitted PDF etc. | Immutable compressed files; content deduplication; retain approved history subject to licence/quota |
| Source observations | Native meaningful grain | Full facility/project/release history; retain interval data in detail store or recoverable archive |
| Integrated facility register | Effective-dated events and snapshots | Full history; no monthly truncation of events |
| Monthly facts | One calendar month per subject, measure, scope and publication | Persistent SQL reporting layer |
| Annual facts | One calendar year per subject, measure, scope and publication | Persistent SQL reporting layer |
| Subdaily detail | Native intervals or exact reconstructible source archive | Configurable hot window (initial proposal 24 months); older data compressed/archived only after restore validation |

Storage format: begin with existing SQL Server plus filesystem archive outside Git. Consider compressed CSV or original ZIP for preservation; evaluate Parquet as an optional typed, columnar analytical export/archive once schemas, licences, integrity and restore procedures are tested. Do not require Hadoop, Spark or cloud infrastructure initially. Record actual disk usage by dataset, forecast growth and enforce quotas with alerts; stop or require approval before exceeding limits rather than silently deleting history. Archive manifest tracks relative location, hash, bytes, format, licence, time coverage, schema, retention decision and restore validation. Back up SQL and archive consistently; test recovery. A source restriction may require a shorter retention period or derived-only storage; document the resulting limitations.

### 8.2 Illustrative sizing (not a measured inventory)

At half-hourly resolution, one continuous series has 17,520 records in a normal year and 17,568 in a leap year. For 500 hypothetical facility-level series, 25 normal years would produce about 219 million rows per metric; monthly equivalents are 150,000 rows and annual equivalents 12,500 rows. Five independent metrics could approach 1.095 billion narrow-format detail rows. Actual sources are often aggregated, anonymous or annual, so these figures are a stress-sizing example, not an assertion that named-site interval data are accessible. At an illustrative 100 bytes/row, 219 million rows are about 21.9 GB before indexes, logs, backup, compression and staging. Benchmark representative source data before choosing storage policies. Use streaming parsers, bounded batches, incremental retrieval, release manifests, bulk insert where approved, date-aligned partitioning/columnstore only if supported by SQL Server edition and workload, and measured indexing. Avoid retaining millions of unchanged site records merely because a register is refreshed weekly.

### 8.3 Aggregation rules

- For metered interval energy, sum non-overlapping MWh over covered intervals. For average interval MW, integrate `MW * interval_hours` to MWh; do not sum MW across time. Do not integrate a point reading or a representative profile as though it were interval-average measured load.
- Average demand = total compatible energy / covered elapsed hours; full-period average is only valid with full coverage or an explicitly labelled estimation method. Peak = maximum comparable interval-average demand, not necessarily instantaneous peak. National coincident peak requires time-aligned simultaneous series, not the sum of individual maxima.
- Monthly and annual periods use explicit Europe/London calendar boundaries for UK reporting unless source defines another basis; store UTC interval endpoints and original settlement date/period. Account for 46/48/50 half-hour settlement days, leap years and missing/duplicate intervals. Preserve source-defined annual periods such as fiscal years separately.
- For installed capacity, use effective-dated end-of-period snapshot; optionally calculate time-weighted average over known validity intervals. Never sum capacity across months. Track newly commissioned, retired and changed capacity separately with reconciliation to opening/closing stock.
- For profiles, record interval count and category/denominator; average like-for-like utilisation only with appropriate weights. PUE for a combined period is ratio of summed comparable facility/IT energy, not mean of unweighted ratios. If supporting numerator/denominator unavailable, retain original published ratio only.
- Annual summaries may be derived from complete compatible monthly observations, or loaded directly as independently published annual observations. Annual-only data remain annual-only; do not fabricate twelve monthly values. If annual and monthly observations overlap, expose both with lineage and a preferred non-duplicating series. Avoid overlapping geographic totals and facility/campus observations.
- Store expected/observed duration, count, completeness %, minimum/maximum (where meaningful), sum energy, covered hours, average power and missing/suppressed indicators. Preserve fine-grained source data necessary to reconstruct peak statistics. No interpolation, imputation, forecast or probability weighting in OpenData; those are future analytical operations.

## 9. Published contract for the future analysis consumer

Provide read-only, documented, versioned views (provisional names): `dc.v1_Facility`, `dc.v1_FacilityHistory`, `dc.v1_ProjectPhase`, `dc.v1_CapacityObservation`, `dc.v1_ConnectionObservation`, `dc.v1_EnergyObservation`, `dc.v1_MonthlySummary`, `dc.v1_AnnualSummary`, `dc.v1_DemandProfile`, `dc.v1_ExternalForecast`, `dc.v1_SourceRelease`, `dc.v1_QualityCoverage`. Expose release IDs, observation classification, scope, units, boundaries, dates and provenance. Supply a reproducible as-of release manifest and consistent snapshot exports if required. Document keys, dimensions, null/suppression semantics, allowed joins, units and examples that avoid double counting. Existing electricity, weather and demographic data should be exposed by their own approved contracts; geography crosswalks must be versioned. Preserve old contract versions during compatible evolution; breaking changes require an explicit new version. Use a dedicated read-only SQL principal and export permissions; no analysis writes into acquisition schemas. Do not expose credentials or restricted source details in public exports.

## 10. Future project: OpenDataAnlysis (deferred)

**Status: on hold.** This section is a future requirements record, not authority to commence implementation. No code, ML library, training job, infrastructure, database or repository creation for this project until a separate decision is approved. The supplied project name is retained verbatim; confirm spelling before creation.

### 10.1 Analysis requirements

- Reconstruct historical UK and regional monthly/annual data centre electricity demand with uncertainty ranges and explicit observed/estimated coverage. Separate facility-wide energy from grid imports and IT energy. Backfill before 2020 only where defensible evidence exists.
- Estimate present utilisation, average/peak demand and regional concentration; compare to aligned national demand, generation and local statistics. Model commissioning and capacity ramp-up at facility/phase grain, closures, delays and cancellations; do not assume entire campuses energise at once.
- Produce annual forecasts to 2050 and monthly forecasts where justified, with low/central/high and theoretical build-out scenarios. Keep assumptions configurable (IT load, utilisation, PUE, grid limits, power factor, technology changes and development probability). Use evidence-based probabilities where possible; do not hard-code arbitrary completion percentages as facts.
- Compare against published NESO, Ofgem, DESNZ, SONI and DNO projections without adding data centre forecasts on top of system forecasts that already include that demand. Use matched geographic and time scopes (GB versus UK versus NI). Quantify additional energy and coincident peak under alternative baseline assumptions; distinguish annual energy sufficiency from capacity adequacy, intermittency, network constraints, storage and imports.
- Develop separate short-term load/profile and long-term scenario models. Monthly data cannot identify coincident half-hour peaks or infer site consumption without supporting data. Analyse weather/cooling, utilisation, installed capacity and economic drivers only with aligned evidence and data rights. Price and generation impacts require scenario modelling, not inference from correlation alone.
- Publish forecasts in a separate analysis-owned database/schema or outputs, with forecast vintage, target period, scenario, model version, training inputs, uncertainty, feature provenance and evaluation. Distinguish estimates, simulations and published external forecasts from observations. Include graphical and tabular regional/monthly/annual reporting and machine-readable exports.

### 10.2 Candidate methods and machine-learning libraries

Begin with transparent engineering and statistical baselines (capacity × utilisation × PUE where IT capacity is the input, duration-weighted commissioning, seasonal naive and regression). Do not apply PUE twice to total facility capacity. Evaluate more advanced methods only if data quantity and validation justify them. Distinguish epistemic uncertainty about project completion from stochastic load variability. Use hierarchical forecasting and reconciliation so site/region/national estimates are internally consistent without forcing agreement with incompatible published statistics. Explore survival/time-to-event models for project commissioning, gradient boosted trees for tabular features, quantile regression or probabilistic forecasts, Monte Carlo scenarios, and temporal deep-learning models only when sufficient high-resolution training series exist.

The following candidates are a preliminary shortlist; official documentation is linked for a later evaluation. Licences are indicative for the main project only; confirm the exact release, transitive dependencies, native binaries, model weights and dataset rights. Do not pin versions now.

| Library / tool | Ecosystem / indicative licence | Potential use and caveat |
|---|---|---|
| [Smile](https://haifengl.github.io/) | JVM; review version-specific licence carefully (including commercial/dual licensing) | Classical regression, trees, clustering and statistics; check compatibility and obligations before use |
| [Tribuo](https://tribuo.org/) | Java; Apache-2.0 | Regression/classification, evaluation and provenance; time-series feature engineering required |
| [XGBoost4J](https://xgboost.readthedocs.io/en/stable/jvm/index.html) | Java/JNI; Apache-2.0 | Gradient boosting for structured data, commissioning risk and demand; native packaging and Windows compatibility |
| [Deep Java Library (DJL)](https://djl.ai/) | Java; Apache-2.0 | Deep learning/training/inference with supported engines; review engine and native-runtime licences |
| [Deeplearning4j](https://deeplearning4j.konduit.ai/) | JVM; Apache-2.0 project | Alternative neural networks; evaluate maintenance, native dependencies and platform support |
| [ONNX Runtime](https://onnxruntime.ai/docs/get-started/with-java.html) | Java/Python/C++; MIT | Portable inference for compatible models trained externally; not a general-purpose training system |
| [Apache Commons Math](https://commons.apache.org/proper/commons-math/) | Java; Apache-2.0 | Statistical baselines, optimisation and simulation utilities; not a full forecasting framework |
| [Apache Spark MLlib](https://spark.apache.org/mllib/) | JVM/Python; Apache-2.0 | Distributed feature engineering and ML if data truly exceeds single-host capability; avoid premature cluster complexity |
| [scikit-learn](https://scikit-learn.org/stable/) | Python; BSD-3-Clause | Baselines, preprocessing, tree models, evaluation and pipeline tooling; time-aware splits mandatory |
| [statsmodels](https://www.statsmodels.org/) | Python; BSD-3-Clause | Interpretable time-series regression, ARIMA and exponential smoothing |
| [StatsForecast](https://nixtlaverse.nixtla.io/statsforecast/) | Python; Apache-2.0 | Efficient classical statistical forecasts for many series |
| [MLForecast](https://nixtlaverse.nixtla.io/mlforecast/) / [HierarchicalForecast](https://nixtlaverse.nixtla.io/hierarchicalforecast/) | Python; Apache-2.0 | Lag/calendar features and reconciliation across geography and facility hierarchies |
| [sktime](https://www.sktime.net/) | Python; BSD-3-Clause | Unified time-series evaluation and forecasting interfaces |
| [PyTorch](https://pytorch.org/) / [PyTorch Forecasting](https://pytorch-forecasting.readthedocs.io/) | Python; review BSD/MIT and transitive terms | Advanced sequence models, quantiles and temporal fusion transformers; require sufficient independent training data |
| [LightGBM](https://lightgbm.readthedocs.io/) | Python/native; MIT | Fast tabular models and quantile regression; compare with XGBoost and simple baselines |
| [MLflow](https://mlflow.org/) | Python/services; Apache-2.0 | Optional experiment and model registry; assess lightweight local alternative first |
| [DuckDB](https://duckdb.org/), [Apache Arrow](https://arrow.apache.org/), [Parquet](https://parquet.apache.org/) | Analytical data tooling; MIT/Apache-2.0 respectively | Local columnar processing and interchange; not ML models or replacements for the OpenData SQL contract |

Java-first is a candidate, not a decision. A Python research/training environment with a Java consumer using ONNX Runtime is another candidate, subject to supported operators and numerical parity. Pure Python analysis is also permissible as a separate project. Evaluate CPU versus GPU, memory, scale, platform/JDK support (including current Windows/NetBeans/Maven environment if Java), maintenance and release activity, dependency vulnerabilities, distribution size, explainability, reproducibility, model export, licence compatibility and operational cost. Compare libraries using representative datasets and the same temporal backtests. Adopt only the minimum necessary dependencies. No LLM or external AI service is required to perform numerical forecasting; do not upload restricted datasets to external services.

### 10.3 Model evaluation and governance

Use chronological train/validation/test splits, rolling-origin backtests and as-of historical vintages. Prevent look-ahead through later planning decisions, revisions, completed capacity and future weather data. Test geographically separated groups where feasible; distinguish performance on unseen sites from future periods of known sites. Evaluate MAE/RMSE and scale-appropriate measures (e.g. WAPE with nonzero denominator, MASE with valid baseline), quantile/pinball loss and interval coverage/calibration. Compare against simple baselines and published totals only at matching scope. For commissioning outcomes evaluate probability calibration, Brier score and time-to-event error with censoring. Quantify missing-data and scenario sensitivity. Track model drift, training dataset version, features, seed, dependency versions, parameters, evaluation period and model artefact hash. Forecasts must be reproducible, uncertainty explicit and forecasts separately labelled; no model promotion without agreed evaluation criteria. An ML model cannot recover unobserved site-level demand simply by training on regional totals.

## 11. Implementation sequence and gates

All phases are post-4.5.0 and require owner approval before changes begin. No target release number or fixed delivery date is selected.

| Phase | Work | Acceptance gate |
|---|---|---|
| 1 | Inventory sources, acquire lawful samples, validate formats, licence/access, volumes, granularity, coverage and duplication; map each approved feed to its own plugin or existing plugin | Reviewed source register, sample schemas, access/rights decisions, prioritised independent plugin backlog |
| 2 | Design source and integrated SQL contracts, lifecycle and release manifests; benchmark storage, summaries and restore | Approved schema/migrations, data dictionary, volume/retention plan and execution-order design |
| 3 | Implement independently registered source ETL plugins in batches, beginning with DESNZ, UKPN, Ofgem and machine-readable site registers as approved | Each independently executable with source-local tests, configuration, provenance and repeatability; no cross-provider coupling |
| 4 | Implement overall `datacentre` ETL plugin | Source release extraction, reconciliation, atomic integrated publication; deterministic reruns; partial/stale source safeguards |
| 5 | Add historical backfill, other approved sources including devolved planning/NI coverage, and monthly/annual factual summaries | Reconciled coverage reports, archive recovery and aggregate correctness; no synthetic measured history |
| 6 | Publish contract and user/developer documentation | Versioned read-only views, example queries, data dictionary, runbooks, ADR register, release notes and owner acceptance |
| Future A | Separately approve OpenDataAnlysis project, requirements and architecture | Explicit owner approval after sufficient acquisition data; ML evaluation decision |
| Future B | Implement and validate statistical and advanced forecasting, reporting and scenario models | Deferred; validated baselines, backtesting and uncertainty governance |

Test each plugin's parser, normalisation, validation, load transaction and rollback; use synthetic fixtures, mocks and integration tests in the module owning the code (ADR-0061). Test missing/suppressed records, malformed input, schema drift, duplicates, no-op refresh, revised source editions, overlapping campuses, unknown capacity, source outage, stale snapshots, concurrent runs and integration while source loading. Validate leap year, daylight-saving transitions, irregular intervals, partial coverage, annual-only data and non-additive measures. Demonstrate source-to-output lineage and exact repeatability for a pinned manifest. Ensure existing OpenData build, SpotBugs, test and dependency checks pass; verify no regressions to existing plugins, CLI/GUI registration, dry-run, configuration or database setup. No real restricted source data in test fixtures or Git. Future analysis testing is explicitly outside the OpenData release gate.

## 12. Alternatives considered

- Single monolithic collector: rejected because it couples independently changing sources, credentials, release cadences and failures; difficult to test and rerun. Overall integration remains a separate proper ETL plugin.
- One Maven module/JAR per source: rejected under ADR-0064 unless a later decision changes module architecture; logical plugin separation provides independent lifecycle without new reactor complexity.
- Overall plugin directly invokes source implementations: rejected due to cross-plugin dependency, concurrency and orchestration risks. Overall Extract reads published source inputs; Core or approved sequencing owns execution order.
- Store only annual/monthly totals and discard originals: rejected because it loses provenance, peak-demand evidence and future modelling flexibility. Use tiered retention and compact summaries instead.
- Store every source file and row forever in SQL Server: rejected as default; archive native releases, deduplicate unchanged data and benchmark selective detail persistence.
- Implement ML in OpenData now: rejected; data readiness and modelling requirements not established, and it would enlarge dependencies and blur ingestion/analysis responsibilities.
- Rely on a single commercial inventory or directly add published queue figures: rejected for coverage, inconsistent measures, access rights and speculative/duplicate demand risks.

## 13. Consequences

### Positive

Independent source plugins are testable, reusable and individually schedulable. The integrated ETL is reproducible and isolated from source outages. The database retains evidence and supports long-term trends, future analysis and corrections while providing manageable reporting grains. No ML/native-library burden is added to the acquisition application. The architecture can grow incrementally and reuses existing electricity/geography data and platform contracts.

### Negative or limiting

There will be many logical plugins, schemas, source-specific tests and configuration entries to maintain. Independent source releases require explicit ordering and stale-data controls. Licensing, confidentiality, data quality, historical gaps and inconsistent definitions limit completeness. Raw retention requires disk capacity, governance and backup. Detailed forecasting and peak-demand analysis may remain infeasible if usable site-level detail is unavailable. A new consumer contract and separate future application increase design and operational overhead, but preserve separation of concerns.

## 14. Implementation notes and owner review

- Originally proposed as ADR-0071 on 15 December 2026. Renumbered to ADR-0073 on 20 December 2026 because ADR-0071 (module simplification) and ADR-0072 (extended data format parsing and structured data acquisition) are already registered. The original proposal date, scope and deferred implementation status are retained.
- Recorded under `docs/decisions/` on 20 December 2026, with the ADR register, documentation index and Developer Guide manifest updated. Recording this proposal does not approve implementation or imply completion of 4.5.0 acceptance. No production code or dependencies are changed by this ADR.
- The source register contains 50 discovery entries, some grouping multiple publishers or datasets; V/C is a discovery classification only. Actual downloads, licences, schemas, measured row counts, completeness and credentials remain to be validated. Some candidate endpoints may require replacement or approval. No implementation or source data acquisition has been performed.
- Confirm first implementation source batch, which feeds are required, the proposed 2000–2050 horizon, hot detail retention, disk quotas, access/redistribution constraints, final plugin IDs, schema and publication naming. These are proposals, not irreversible requirements. The owner explicitly requires independent source plugins plus overall ETL plugin, monthly/yearly reporting with appropriate data retention, and deferred separate analysis project.
- Future project name `OpenDataAnlysis` is deliberately preserved as supplied; confirm before repository creation. No ML technology selection is approved by this ADR. Any ML choice requires a separate future ADR after testing and licence review.

Suggested register row (review status wording against the existing register):

```markdown
| [ADR-0073](ADR-0073-uk-data-centre-electricity-data-and-deferred-analysis.md) | UK data centre electricity data acquisition, source-specific and integrated ETL, monthly/annual summaries and deferred demand analysis | Proposed | Post-4.5.0; separate OpenDataAnlysis project on hold |
```
