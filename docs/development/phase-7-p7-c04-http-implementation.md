# ADR-0071 — P7-C04: Consolidate HTTP downloading

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0. P7-C01 through P7-C03 have been validated by the owner.

## Shared transport

API owns HttpTransport, HttpTransportOptions and the relocated ResolvedDownload metadata in com.towermarsh.opendata.transport. Core JdkHttpTransport owns JDK client construction, response lifecycle, text retrieval, streaming file transfer, size limits and staged publishing. The existing JDK-only HttpRequests retry primitive and HttpRetryPolicy are reused without duplicating retry logic. Request timeout and headers remain explicit in the supplied HttpRequest. PluginExecutionContext supplies the shared transport; older constructor overloads remain valid for contexts that do not download.

| Consumer | Redirect policy | Acceptance | Maximum size |
|---|---|---|---|
| Core HttpDataDownloader | NORMAL | 2xx | existing configured limit |
| Ofgem landing page and file | NORMAL | 2xx | no new limit |
| NESO catalogue and file | NORMAL | HTTPS and 200 | no new limit |
| OpenMeteo JSON | NEVER | 2xx | existing in-memory response |

Providers retain query construction, endpoint-specific metadata, resource filtering and exception translation. The current application user-agent is applied by HttpRequests.applyHeaders for provider requests; the existing explicit Core downloader user-agent option remains supported.

## Staging and resource ownership

Each operation creates and closes its configured HTTP client deterministically. This avoids a new shared client-cache lifecycle, but does not reuse a connection pool across successive downloads (a possible performance trade-off for NESO). The existing retry policy still retries GET transport/status failures before successful streaming-body return; file copying is not retried. A unique sibling .part file prevents collisions, and completed files are moved atomically where supported for overwrite-enabled operations. Failure removes only the staging file belonging to that transfer and preserves the existing target. With overwrite disabled, the move does not replace a concurrently created destination. Cleanup failures are attached as suppressed exceptions.

## Removed and retained

- Removed Common DirectHttpDownloadStrategy; its file-transfer functionality now resides in Core.
- Relocated Common ResolvedDownload to API, retaining record components. Updated Ofgem finalise/load/persistence and tests.
- Relocated HttpRequestHeadersTest to API with the helper it tests.
- Common HtmlLinkDiscoveryStrategy temporarily coordinates both HTTP requests via the shared transport; HtmlLinkResolver selection logic is unchanged. Core JsoupHtmlLinkDiscoverer still uses its existing Jsoup HTTP fetching until P7-C05; this preserves its existing charset and discovery behaviour pending consolidation.
- HttpDataDownloader remains a facade for the older framework DataDownloader contract, not a second engine.
- Explicit OpenMeteo date-range execution and direct provider extract/download calls now require the supplied transport. Normal plugin execution is unchanged. Unifying service access behind a single container is deferred to a separate compatibility review.

## Acceptance

Core local HTTP tests cover retry, headers, redirect metadata, strict scheme/status rules, streamed maximum size, overwrite protection and staging cleanup. Launcher fixtures exercise OpenMeteo and HTML-linked downloads through Core without external network access. Existing HttpRequests and HttpDataDownloader tests remain. Module boundary tests prohibit client construction outside Core and confirm retirement of duplicate Common classes. Local Maven clean install, quality checks and live OpenMeteo, Ofgem, electric-demand and electric-supply dry runs remain required. Generated Javadoc will be refreshed after acceptance. No SQL or schema changes.
