/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.download.JdkHttpTransport;
import com.towermarsh.opendata.exception.DiscoveryException;
import com.towermarsh.opendata.exception.DownloadException;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.foundation.ByteOrderMark;
import static com.towermarsh.opendata.foundation.DurationConstants.THIRTY_SECONDS;
import com.towermarsh.opendata.foundation.HttpRequests;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.foundation.TextEncoding;
import com.towermarsh.opendata.transport.HtmlDiscoveryService;
import com.towermarsh.opendata.transport.HttpTransport;
import com.towermarsh.opendata.transport.HttpTransportOptions;
import com.towermarsh.opendata.transport.ResolvedDownload;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

/**
 * Shared HTML parser and link discovery implementation for framework and
 * providers. Configured first/last selection and generic candidate filtering
 * remain distinct policies.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class JsoupHtmlLinkDiscoverer implements HtmlLinkDiscoverer, HtmlDiscoveryService {

    /**
     * Class logger for HTML link discovery diagnostics.
     */
    private static final Logger LOGGER = Logger.getLogger(JsoupHtmlLinkDiscoverer.class.getName());

    /**
     * Uses Jsoup's native declaration discovery only when no transport charset
     * or BOM exists. The original bytes are then strictly decoded, and actual
     * HTML meta declarations checked for conflicts before link extraction.
     *
     * @param bytes original response bytes
     * @param declared HTTP charset, or null
     * @param uri final response URI
     * @return strictly decoded HTML document
     * @throws IOException if encoding or declarations conflict
     */
    static Document decodeDocument(byte[] bytes, Charset declared, URI uri) throws IOException {
        var mark = ByteOrderMark.detect(bytes);
        Charset charset;
        try {
            if (declared == null && mark.isEmpty()) {
                try (var input = new ByteArrayInputStream(bytes)) {
                    charset = Jsoup.parse(input, null, uri.toString()).charset();
                }
            } else {
                charset = TextEncoding.resolveCharset(mark, declared, null);
            }
            var text = new StringWriter();
            try (var input
                    = new ByteArrayInputStream(bytes); var reader
                    = TextEncoding.documentReader(input, charset)) {
                reader.transferTo(text);
            }
            var document = Jsoup.parse(text.toString(), uri.toString());
            for (var meta : document.select("meta[charset], meta[http-equiv=content-type]")) {
                if (meta.hasAttr("charset")) {
                    requireCompatibleCharset(charset, Charset.forName(meta.attr("charset").trim()), mark);
                }
                if ("content-type".equalsIgnoreCase(meta.attr("http-equiv"))) {
                    var metaCharset = HttpRequests.contentTypeCharset(meta.attr("content"));
                    if (metaCharset.isPresent()) {
                        requireCompatibleCharset(charset, metaCharset.orElseThrow(), mark);
                    }
                }
            }
            document.outputSettings().charset(charset);
            LOGGER.log(Level.FINE, "HTML encoding from {0}: {1}",
                    new Object[]{HttpRequests.destination(uri), charset.name()});
            return document;
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid or conflicting HTML charset from " + HttpRequests.destination(uri), exception);
        }
    }

    /**
     * Checks an in-document declaration against the selected charset.
     *
     * @param selected effective charset
     * @param declared meta charset
     * @param mark observed BOM
     * @throws IOException if declarations disagree
     */
    private static void requireCompatibleCharset(Charset selected, Charset declared,
            java.util.Optional<ByteOrderMark> mark) throws IOException {
        if (!selected.equals(TextEncoding.resolveCharset(mark, declared, null))) {
            throw new IOException("Conflicting HTML charset declarations");
        }
    }

    /**
     * Shared extraction of candidate metadata; matching policies do not reparse
     * HTML.
     *
     * @param document parsed HTML document
     * @param selector CSS selector identifying candidate elements
     * @return candidate metadata in document order
     */
    private static List<LinkCandidate> candidates(Document document, String selector) {
        var links = new ArrayList<LinkCandidate>();
        for (var element : document.select(selector)) {
            links.add(new LinkCandidate(element.attr("href").trim(), element.absUrl("href"),
                    element.text().trim(), element.attr("title")));
        }
        return links;
    }

    /**
     * Applies the original framework absolute-URI filtering and deduplication
     * policy.
     *
     * @param document parsed HTML document
     * @param request discovery criteria and source page URI
     * @return immutable matching links in discovery order, deduplicated by URI
     */
    private static List<DiscoveredLink> discoverDocument(Document document, LinkDiscoveryRequest request) {
        Map<URI, DiscoveredLink> uniqueLinks = new LinkedHashMap<>();
        for (var candidate : candidates(document, "a[href]")) {
            if (candidate.absoluteHref().isBlank()) {
                continue;
            }
            URI target;
            try {
                target = URI.create(candidate.absoluteHref());
            } catch (IllegalArgumentException exception) {
                LOGGER.log(Level.FINE, "Ignoring invalid link: {0}", candidate.absoluteHref());
                continue;
            }
            var fileName = fileName(target);
            var link = new DiscoveredLink(request.pageUri(), target, candidate.text(), candidate.title(),
                    fileName, extension(fileName));
            if (request.matches(link)) {
                uniqueLinks.putIfAbsent(target, link);
            }
        }
        var results = List.copyOf(uniqueLinks.values());
        LOGGER.log(Level.INFO, "Discovered {0} matching link(s)", formatInteger(results.size()));
        return results;
    }

    /**
     * Applies the original configured raw-href, visible-text and
     * first/last-match policy.
     *
     * @param document parsed HTML document
     * @param definition configured link selection rules
     * @return URI of the selected downloadable resource
     * @throws DownloadException if no link matches the configured rules
     */
    private static URI resolveDocument(Document document, LinkDiscoveryDefinition definition) throws DownloadException {
        var hrefPattern = Pattern.compile(definition.hrefPattern());
        var textPattern = definition.textPattern().isBlank() ? null : Pattern.compile(definition.textPattern());
        var base = URI.create(document.baseUri());
        List<URI> matches = new ArrayList<>();
        for (var candidate : candidates(document, definition.cssSelector())) {
            if (candidate.rawHref().isEmpty() || !hrefPattern.matcher(candidate.rawHref()).matches()) {
                continue;
            }
            if (textPattern != null && !textPattern.matcher(candidate.text()).matches()) {
                continue;
            }
            matches.add(candidate.absoluteHref().isBlank()
                    ? base.resolve(candidate.rawHref()) : URI.create(candidate.absoluteHref()));
        }
        if (matches.isEmpty()) {
            throw new DownloadException("No downloadable link matched the configured HTML discovery rules at " + base);
        }
        return definition.selectLastMatchingLink() ? matches.get(matches.size() - 1) : matches.get(0);
    }

    /**
     * Extracts the final path segment from a URI.
     *
     * @param uri source URI
     * @return Final path segment, or an empty string when absent.
     */
    private static String fileName(URI uri) {
        var path = Objects.requireNonNullElse(uri.getPath(), "");
        var slash = path.lastIndexOf('/');
        return slash >= 0 ? path.substring(slash + 1) : path;
    }

    /**
     * Extracts a lower-case filename extension.
     *
     * @param fileName filename to inspect
     * @return Extension without the dot, or an empty string when absent.
     */
    private static String extension(String fileName) {
        var dot = fileName.lastIndexOf('.');
        return dot < 0 || dot == fileName.length() - 1 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * Configured request timeout for discovery.
     */
    private final Duration timeout;
    /**
     * Configured HTTP user-agent value.
     */
    private final String userAgent;
    /**
     * HTTP transport used to retrieve discovery documents.
     */
    private final HttpTransport transport;

    /**
     * Creates a discoverer with a 30-second timeout and default identity.
     */
    public JsoupHtmlLinkDiscoverer() {
        this(new JdkHttpTransport());
    }

    /**
     * Creates a discoverer using an injected transport.
     *
     * @param transport shared HTTP service
     */
    public JsoupHtmlLinkDiscoverer(HttpTransport transport) {
        this(THIRTY_SECONDS, ApplicationIdentity.current().userAgent(), transport);
    }

    /**
     * Creates a configured discoverer.
     *
     * @param timeout request timeout
     * @param userAgent HTTP user agent
     */
    public JsoupHtmlLinkDiscoverer(Duration timeout, String userAgent) {
        this(timeout, userAgent, new JdkHttpTransport());
    }

    /**
     * Creates a configured discoverer using an injected transport.
     *
     * @param timeout request timeout
     * @param userAgent HTTP user agent
     * @param transport shared HTTP service
     */
    public JsoupHtmlLinkDiscoverer(Duration timeout, String userAgent, HttpTransport transport) {
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.userAgent = Objects.requireNonNull(userAgent, "userAgent");
        this.transport = Objects.requireNonNull(transport, "transport");
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<DiscoveredLink> discover(LinkDiscoveryRequest request) throws DiscoveryException {
        Objects.requireNonNull(request, "request");
        try {
            LOGGER.log(Level.INFO, "Discovering file links on {0}", HttpRequests.destination(request.pageUri()));
            var builder = HttpRequest.newBuilder(request.pageUri()).GET().timeout(timeout)
                    .header("User-Agent", userAgent);
            var document = fetchDocument(builder.build(), HttpTransportOptions.standard(timeout, HttpRetryPolicy.defaults()));
            return discoverDocument(document, request);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DiscoveryException("HTML discovery interrupted for " + HttpRequests.destination(request.pageUri()), exception);
        } catch (IOException | RuntimeException exception) {
            throw new DiscoveryException("Unable to discover links for " + HttpRequests.destination(request.pageUri())
                    + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * Parses supplied HTML and returns matching candidates without network
     * access.
     *
     * @param pageUri base URI used for resolving relative links
     * @param html HTML content
     * @param request discovery criteria
     * @return accepted unique links in source order
     * @throws DiscoveryException if the HTML cannot be parsed
     */
    public List<DiscoveredLink> discoverHtml(URI pageUri, String html, LinkDiscoveryRequest request)
            throws DiscoveryException {
        Objects.requireNonNull(pageUri, "pageUri");
        Objects.requireNonNull(html, "html");
        Objects.requireNonNull(request, "request");
        try {
            return discoverDocument(Jsoup.parse(html, pageUri.toString()), request);
        } catch (RuntimeException exception) {
            throw new DiscoveryException("Unable to parse HTML for " + HttpRequests.destination(pageUri), exception);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public URI resolve(URI pageUri, String html, LinkDiscoveryDefinition definition) throws DownloadException {
        Objects.requireNonNull(pageUri, "pageUri");
        Objects.requireNonNull(html, "html");
        Objects.requireNonNull(definition, "definition");
        try {
            return resolveDocument(Jsoup.parse(html, pageUri.toString()), definition);
        } catch (RuntimeException exception) {
            throw new DownloadException("Unable to resolve HTML link for " + HttpRequests.destination(pageUri), exception);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResolvedDownload download(URI pageUri, Path destination, Map<String, String> headers,
            Duration requestTimeout, HttpTransportOptions options, LinkDiscoveryDefinition definition)
            throws DownloadException {
        Objects.requireNonNull(pageUri, "pageUri");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(headers, "headers");
        Objects.requireNonNull(requestTimeout, "requestTimeout");
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(definition, "definition");
        URI target;
        try {
            var pageRequest = HttpRequest.newBuilder(pageUri).GET().timeout(requestTimeout);
            HttpRequests.applyHeaders(pageRequest, headers);
            target = resolveDocument(fetchDocument(pageRequest.build(), options), definition);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DownloadException("Landing-page request interrupted for " + HttpRequests.destination(pageUri), exception);
        } catch (IOException | RuntimeException exception) {
            throw new DownloadException("Landing-page discovery failed for " + HttpRequests.destination(pageUri)
                    + ": " + exception.getMessage(), exception);
        }
        try {
            var request = HttpRequest.newBuilder(target).GET().timeout(requestTimeout);
            HttpRequests.applyHeaders(request, headers);
            return transport.download(request.build(), options, destination, true, 0);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DownloadException("HTTP download interrupted for " + HttpRequests.destination(target), exception);
        } catch (IOException | RuntimeException exception) {
            throw new DownloadException("Download failed for " + HttpRequests.destination(target)
                    + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * Fetches bytes through Core transport so Jsoup can detect BOM and HTML
     * charset declarations. The final response URI is the base for relative
     * links after redirects.
     *
     * @param request HTTP request for the discovery document
     * @param options HTTP transport policy
     * @return parsed document with the final response URI as its base
     * @throws IOException if fetching, decoding or content-type validation
     * fails
     * @throws InterruptedException if the HTTP operation is interrupted
     */
    private Document fetchDocument(HttpRequest request, HttpTransportOptions options)
            throws IOException, InterruptedException {
        var response = transport.getBytes(request, options);
        var contentType = response.headers().firstValue("Content-Type").orElse("");
        var mime = contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (!mime.isEmpty() && !mime.startsWith("text/")
                && !"application/xml".equals(mime) && !mime.endsWith("+xml")) {
            throw new IOException("Unsupported HTML content type: " + mime);
        }
        return decodeDocument(response.body(), HttpRequests.responseCharset(response).orElse(null), response.uri());
    }

    /**
     * Detached candidate metadata shared by both matching policies.
     *
     * @param rawHref trimmed original href attribute
     * @param absoluteHref resolved absolute link URL, or empty when unresolved
     * @param text trimmed link text
     * @param title link title attribute
     */
    private record LinkCandidate(String rawHref, String absoluteHref, String text, String title) {

    }
}
