# ADR-0071 — P7-C05: Consolidate HTML discovery

Target Java documentation version: 4.5.1. Maven reactor version remains 4.5.0. P7-C01 through P7-C04 have been validated by the owner.

API exposes HtmlDiscoveryService through PluginExecutionContext.htmlDiscovery(). Core JsoupHtmlLinkDiscoverer implements the new configured discovery service and retains the existing HtmlLinkDiscoverer contract, existing constructors and offline discoverHtml operation. A shared candidate extraction routine reads raw href, absolute href, visible text and title. Two deliberately distinct matching policies are retained:

- Configured discovery (Ofgem): CSS selector, full raw-href regex match, optional full visible-text regex match, document order, configured first/last matching target. No deduplication before first/last selection.
- Generic discovery: a[href] candidates, absolute URI and existing LinkDiscoveryRequest conditions, deduplication in source order; HighestScoringLinkSelector remains unchanged, including its tie policy.

Both publication-page retrieval and file transfer now use the existing Core JdkHttpTransport. HttpTransport adds getBytes to allow HTML decoding without prematurely converting bytes to text; JdkHttpTransport shares the same generic response path for text and bytes. The HTML engine honours a valid HTTP charset, otherwise uses Jsoup BOM/meta detection, and resolves links against the final response URI after redirects. The source page URI in generic DiscoveredLink metadata remains the original request; ResolvedDownload continues to refer to the requested file URI and final file URI. Both modes reject explicitly non-text/non-XML media types. This improves redirect handling for Ofgem and changes the old standalone Jsoup fetch from its previous single request to the shared retry policy. Default standalone 30-second timeout and explicit user-agent override are retained; network redirect rules are now the shared normal policy, not HTTPS-to-HTTP downgrade.

Ofgem's publication selection, endpoint headers, timeouts, retry settings, final file path, archive and persistence behaviour remain in place. HtmlLinkResolver, HtmlLinkDiscoveryStrategy and package-info are deleted from Common; their regression coverage is relocated to Core. Common no longer declares Jsoup. Existing Core candidate and scoring contracts remain in Core; no library types cross into provider API. Prior execution-context constructors remain usable for consumers not performing HTML discovery.

Tests cover raw-href versus absolute matching, CSS filtering, first/last choice, no match, existing generic deduplication and scoring, HTTP charset and meta charset, redirect base URI, MIME rejection, and HTML-linked download through the actual transport. Module boundary tests reject Jsoup imports outside Core and confirm old Common classes are absent.

Acceptance pending: local Maven clean install, Checkstyle, SpotBugs, documentation validation and Ofgem dry run. No database/schema changes or generated Javadoc updates. Historical ADRs and inventory retain the old class names; diagram refresh is deferred to final documentation reconciliation.
