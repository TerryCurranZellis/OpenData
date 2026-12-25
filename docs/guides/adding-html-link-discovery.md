# Adding HTML Link Discovery

**Document ID:** GUIDE-HTML-001  
**Version:** 4.6.0  
**Status:** Current 4.6.0 architecture
**Baseline date:** 15 August 2026  
**Minimum Java version:** 24

---

Prefer a stable API or direct file URI. Use HTML discovery only when the
publisher exposes a changing file link from a stable landing page.

## Configuration

A landing-page endpoint uses:

```properties
endpoint.source.type=LANDING_PAGE
endpoint.source.url=https://example.invalid/downloads
endpoint.source.method=GET
endpoint.source.format=HTML
endpoint.source.strategy=HTML_LINK_DISCOVERY
endpoint.source.link-discovery.css-selector=a[href]
endpoint.source.link-discovery.href-pattern=(?i).*\.xlsx$
endpoint.source.link-discovery.text-pattern=(?i).*latest.*
endpoint.source.link-discovery.select-last=false
```

`context.htmlDiscovery()` supplies the API `HtmlDiscoveryService`; Core's
`JsoupHtmlLinkDiscoverer` applies the CSS selector, matches the raw `href`, optionally
matches visible text, resolves relative links and returns the first or last
matching URI. No match is a download failure. Use the service's `download`
operation with the endpoint headers, transport policy, timeout and destination;
Core handles both the landing-page fetch and selected file download.
Transport/BOM/HTML charset declarations are reconciled before strict text
decoding; conflicting or malformed encodings fail. Preserve raw href and
source text; apply normalisation only to derived comparison keys. For local
HTML fixtures, use `resolve(baseUri, html, definition)` without network access.

## Safety and maintainability

- Use the narrowest stable CSS selector.
- Anchor regular expressions where practical.
- Avoid relying solely on page order.
- Reject ambiguous matches when the publisher page can contain multiple valid
  files; the separate scoring abstractions may be more appropriate.
- Test relative, absolute, redirected, missing and multiple links with local
  HTML fixtures, including compatible and conflicting encoding declarations.

Browser automation, authenticated API download and HTML-table extraction are
represented in configuration enums but do not have an executable shared
strategy in the current baseline. HTML table parsing is proposed in ADR-0072, not implemented.
Do not select an unsupported strategy merely because the enum value exists.
