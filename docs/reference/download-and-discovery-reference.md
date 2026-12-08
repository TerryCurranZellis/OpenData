# Download and Discovery Reference

**Document ID:** REF-DOWNLOAD-001  
**Version:** 4.0.0  
**Status:** Current version 4 documentation
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

## Generic HTTP download

`HttpDataDownloader` streams a GET response to a sibling `.part` file, enforces
configured overwrite and maximum-size rules, then moves the completed file into
place. It follows normal redirects, uses explicit connect/request timeouts and
restores the interrupted flag.

The returned `DataFile` contains local path, byte size and download timestamp.

## Strategy download

`DirectHttpDownloadStrategy` provides a second direct-download abstraction used
by provider pipeline code. It applies non-secret headers, writes a `.part` file,
uses atomic move when supported and returns `ResolvedDownload` including
requested/resolved URI, local path, size, content type and completion time.

`HtmlLinkDiscoveryStrategy` resolves a file URI from a static landing page and
then uses the direct strategy.

## HTTP application identity

The standard User-Agent is produced by API `ApplicationIdentity.current().userAgent()` from Maven-filtered product name, running version and project URL. Core default download and discovery options, OpenMeteo and Electric requests use that identity. The shared strategies replace any case-insensitive configured User-Agent (including previously registered Ofgem values) and preserve all other headers. Explicit overrides remain possible through generic Core client constructors. HTTP timeout values remain unchanged; their property names and declared types are now canonical. See [ADR-0069](../decisions/ADR-0069-centralised-metadata-defaults-and-constants.md).

## HTTP timeout configuration (ADR-0069)

New plugin definitions use:

```properties
property.http.connect-timeout.value=PT30S
property.http.connect-timeout.type=DURATION
property.http.request-timeout.value=PT3M
property.http.request-timeout.type=DURATION
```

Use API `HttpTimeoutProperty` and Common `PluginPropertyValues.httpTimeout`.
The shared plugin defaults are 30 seconds for connection establishment and
3 minutes for a request. Ofgem retains its 2-minute request default and OpenMeteo
its 1-minute default. The generic Core downloader retains its existing 20-second
connection default; the standalone Jsoup discoverer retains its 30-second request
default. These distinct policies are intentional; no active timeouts are increased or reduced.

The Core definition loader translates existing property groups into canonical
DURATION groups in memory, whether they came from SQL Server, a packaged file
or an external file. Existing configured seconds are converted to durations, not
reinterpreted as milliseconds. Caller overrides take precedence over stored
values across equivalent keys. Within one layer, the first nonblank value in
this order wins: `http.*-timeout`, `download.*-timeout`,
`http.*-timeout-seconds`, `*-timeout-seconds`. Blank overrides reset the
logical value to its provider default; invalid selected nonblank values fail
validation. Unrelated configuration is retained.

The same canonicalisation is used for new registrations, including legacy
external definitions. Existing registered properties are not automatically
rewritten in SQL Server and do not need re-registration to execute. Do not
re-register with packaged defaults merely to migrate property names: registration
replaces the complete property set and can overwrite local customisations.

## Security constraints

- Use HTTPS for production endpoints.
- Do not put secrets in configured headers or query parameters.
- Apply bounded download sizes where the selected abstraction supports them.
- Treat the final file as untrusted until provider validation completes.
- Keep working directories inaccessible to untrusted writers.
- Delete or quarantine failed partial content.

## Model versus executable support

The configuration model names direct HTTP, authenticated API, HTML link
discovery, HTML table and browser automation strategies. The shared executable
implementation currently covers direct HTTP and static HTML link discovery.
