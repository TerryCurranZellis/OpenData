# Appendix A — Supplied plugins and data sources

**Document ID:** USER-END-007  
**Version:** 4.0.0 (documentation); applies to OpenData 4.5.0  
**Status:** Release candidate — screenshots and walkthrough acceptance pending  
**Baseline date:** 7 December 2026

OpenData 4.5.0 supplies six independently executable plugins in one installed provider package. The initial configuration wizard registers all discovered plugins disabled. The following four public-data plugins are suitable for this guide. Source links describe the provider or configured endpoint; availability and terms should be confirmed before routine operation.

## Public-data plugins

| Plugin ID | Display name | Provider and data |
|---|---|---|
| `ofgem` | Ofgem Energy Price Cap | Official published price-cap workbook, containing levelised cap values by tariff, payment method and region. |
| `openmeteo` | OpenMeteo Historical Weather | Open-Meteo archive API; daily temperatures, sunrise, sunset, daylight and weather codes for a configured location. |
| `electric-demand` | Electric Demand (GB Historic Demand) | National Energy System Operator (NESO); historical Great Britain settlement-period electricity demand and associated measures. |
| `electric-supply` | Electric Supply (GB Historic Generation Mix) | NESO; historical Great Britain generation mix, imports and reported carbon intensity. |

### Ofgem Energy Price Cap

**Source:** [Ofgem energy price cap publication page](https://www.ofgem.gov.uk/energy-regulation/domestic-and-non-domestic/energy-pricing-rules/energy-price-cap).

OpenData discovers and downloads the preferred published Excel workbook and maps the price-cap information into SQL Server. An ordinary rerun for an existing period replaces its values in a transaction. The cap data is not an individual household bill.

**Before use:** confirm the publication page, approved temporary and archive folders and provider availability. Use a Dry-run after new source publications or configuration changes. See the [technical Ofgem guide](../plugins/ofgem/README.md).

### OpenMeteo Historical Weather

**Source:** [Open-Meteo historical weather archive API](https://archive-api.open-meteo.com/v1/archive).

Daily data is requested for a configured geographic location, timezone and date range. The supplied configuration begins at 1 January 2000, with the end date blank; the current date-resolution rules use yesterday in the configured timezone for a blank end date. This can be a large import.

**Before use:** ask the administrator to configure the intended location and a suitable test date range. The shipped coordinates are not automatically your location. Do not expose private home coordinates in screenshots. See the [technical OpenMeteo guide](../plugins/openmeteo/README.md).

### Electric Demand — Great Britain

**Source:** [NESO historic demand data](https://www.neso.energy/data-portal/historic-demand-data).

OpenData discovers and downloads CSV resources from the NESO data catalogue. The data describes electricity demand in Great Britain by settlement date and settlement period; it does not include Northern Ireland. Power values are in MW.

**Before use:** review the configured date range. The supplied default range is 1 January 2009 to 31 December 2025, inclusive. Obtain an approved update to include later years; the range does not automatically extend. See the [technical electricity guide](../electricity-plugins.md).

### Electric Supply — Great Britain

**Source:** [NESO historic generation mix and carbon intensity](https://www.neso.energy/data-portal/historic-generation-mix).

OpenData obtains CSV resources containing generation mix and related measures by UTC timestamp. Data covers Great Britain, not Northern Ireland, and some source measures are estimates.

**Before use:** review the date range (the same supplied 2009–2025 inclusive default), allow for large historical downloads, and dry-run a manageable approved range before a long import. See the [technical electricity guide](../electricity-plugins.md).

Both NESO plugins use the configured catalogue endpoint `https://api.neso.energy/api/3/action/package_show`. The configured dataset slugs are `historic-demand-data` and `historic-generation-mix`, respectively.

## Supplied private-data plugins

For completeness, the standard installation also includes `octopus` (Octopus Energy statements) and `octopus-adjustment` (Octopus adjustment bills). These use local customer documents rather than a public dataset. They are not used in this beginner's guide, and no statements, account details, sample records or private-data screenshots are included. Leave them disabled unless authorised to process such documents. Detailed private-data operating guidance remains in the Technical User Guide.

## Attribution and responsible use

Data providers retain their applicable licensing and attribution requirements. Confirm current terms with the provider before distributing collected or derived data; see the project [data source notices](../../DATA-SOURCE-NOTICES.md). A successful OpenData collection does not confer permission to redistribute a dataset.
