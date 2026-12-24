# Download and Discovery Reference

**Document ID:** REF-DOWNLOAD-001  
**Version:** 4.6.0  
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

`JdkHttpTransport` in Core is the shared direct-download engine. Its API `ResolvedDownload` includes requested/resolved URI, local path, size, content type and completion time. `HttpDataDownloader` delegates to the same engine.

`HtmlDiscoveryService`, implemented by Core `JsoupHtmlLinkDiscoverer`, retrieves a publication page through that transport, selects a link and delegates the file transfer. No Common download strategy remains.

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

Use API `HttpTimeoutProperty` and API `PluginPropertyValues.httpTimeout`.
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
rewritten in SQL Server and do not need re-registration to execute. Registration preserves matching installed configurations. Use the approved
ADR-0070 synchronisation workflow (preview first) to migrate property names
or introduce missing defaults; do not reset local customisations merely to
adopt the release catalogue.

## Network failure handling (ADR-0069)

All four internet-based plugins use the shared JDK-only API `HttpRequests` and
`HttpRetryPolicy`. The generic Core HTTP downloader uses the same policy by
default. This does not introduce a Core/Common module dependency.

Optional plugin configuration:

```properties
property.http.retry.max-attempts.value=6
property.http.retry.max-attempts.type=INTEGER
property.http.retry.initial-delay.value=PT1S
property.http.retry.initial-delay.type=DURATION
```

The attempt count includes the original GET: the default is 6 attempts (5 retries),
1 disables retries, and 11 attempts allow the maximum of 10 retries.
The nominal initial delay defaults to 1 second, doubles after each failure and
is capped at 30 seconds. Equal jitter samples a random delay between half and
all of the nominal delay (for the default five retries: 0.5–1, 1–2, 2–4,
4–8 and 8–16 seconds). A server minimum may extend this interval without
exceeding the 30-second cap. HTTP 408, 429, 500, 502, 503 and 504, DNS/proxy
resolution failures, connection errors and recognised transport timeouts are
retryable. TLS/certificate errors, other HTTP errors, interruption and
unclassified I/O errors are not retried. Valid Retry-After seconds or HTTP dates
are respected as minimum waits; if the required wait exceeds 30 seconds, the request fails
instead of retrying prematurely. Each attempt retains the provider's existing
timeouts. The total operation may therefore take longer than one request.

Retries apply to idempotent GET requests only. For streaming responses the retry
boundary ends when a successful response stream is returned: a mid-transfer
failure removes the partial file and fails the extract stage. Local disk
failures, parsing, transformation, SQL operations and archival are never
retried by this policy. Failed HTTP response streams are closed before retrying.
Electric downloads now also stage content in a sibling .part file before
publishing the completed CSV.

Warnings report the destination host, reason, delay and next attempt. Final
exceptions preserve the original cause chain. The shared diagnostic messages
omit URI user information, paths, query strings and response bodies; existing
provider logs and original cause messages may still contain source details.
The standalone Jsoup discoverer now also uses the shared bounded GET retry policy; its default per-request timeout remains 30 seconds.

Existing SQL-backed plugin definitions need no re-registration: missing retry
properties use the same defaults. Explicitly stored max-attempts values are
honoured, including a value of 3 from an earlier development build. New registrations store the optional settings.
The Core generic downloader supports an explicit retry policy constructor.

## Text decoding (ADR-0075)

Prefer the API `HttpTransport.getBytes` for structured text whose encoding must
be validated before parsing. `HttpRequests.decodeJsonUtf8` enforces UTF-8 JSON
and reconciles its BOM and declared charset. HTML discovery uses strict decoding
with transport, BOM and HTML charset declarations. Do not use permissive text
body handlers when malformed input must fail. Use API `TextEncoding` for an
explicit source charset and preserve original source values.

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
