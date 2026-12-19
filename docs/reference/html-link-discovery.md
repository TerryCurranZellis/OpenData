# HTML Link Discovery Reference

**Document ID:** REF-HTML-001  
**Version:** 4.5.1  
**Status:** Static HTML discovery implemented  
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

Core `JsoupHtmlLinkDiscoverer` implements the API `HtmlDiscoveryService` and retrieves both publication pages and selected files through the shared `HttpTransport`. Plugins obtain the service from `PluginExecutionContext.htmlDiscovery()`.

Configured discovery:

1. parses HTML using Jsoup and the final response URI after redirects;
2. selects elements using the configured CSS selector;
3. matches the raw `href` against a regular expression;
4. optionally matches visible link text;
5. resolves relative links; and
6. chooses the first or last match.

No match is a `DownloadException`. The resolver does not reject multiple matches
unless configuration makes first/last selection safe.

The same `JsoupHtmlLinkDiscoverer` retains generic candidate discovery, including absolute-URI filtering and deduplication. `HighestScoringLinkSelector` retains its independent scoring and tie policy. Both modes use one candidate extraction path. Bytes are decoded using the HTTP charset when valid, otherwise Jsoup detects BOM or HTML charset metadata. Common's previous resolver and strategy have been retired.

Browser automation and HTML-table strategy values exist in the configuration
model but do not have an executable shared implementation in this baseline.
