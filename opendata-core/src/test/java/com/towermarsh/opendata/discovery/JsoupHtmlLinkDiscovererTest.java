/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.6.0
 */
class JsoupHtmlLinkDiscovererTest {

    /**
     * Verifies that the implementation discovers relative links and applies
     * terms and extensions.
     *
     * @throws Exception if discovers relative links and applies terms and
     * extensions fails
     */
    @Test
    void discoversRelativeLinksAndAppliesTermsAndExtensions() throws Exception {
        URI page = URI.create("https://example.test/data/index.html");
        String html
                = """
                <html><body>
                  <a href="files/price-cap-current.xlsx" title="Current cap">Price cap data</a>
                  <a href="files/price-cap-notes.pdf">Notes</a>
                  <a href="files/price-cap-archive.xlsx">Archived price cap</a>
                </body></html>
                """;
        LinkDiscoveryRequest request = new LinkDiscoveryRequest(
                page,
                Set.of("xlsx"),
                List.of("price cap"),
                List.of("archive"),
                null,
                null);

        List<DiscoveredLink> links = new JsoupHtmlLinkDiscoverer()
                .discoverHtml(page, html, request);

        assertEquals(1, links.size());
        assertEquals(
                URI.create("https://example.test/data/files/price-cap-current.xlsx"),
                links.get(0).targetUri());
    }

    /**
     * Verifies that the implementation removes duplicate targets.
     *
     * @throws Exception if removes duplicate targets fails
     */
    @Test
    void removesDuplicateTargets() throws Exception {
        URI page = URI.create("https://example.test/");
        String html
                = """
                <a href="/file.csv">First</a>
                <a href="/file.csv">Second</a>
                """;

        List<DiscoveredLink> links = new JsoupHtmlLinkDiscoverer()
                .discoverHtml(page, html, LinkDiscoveryRequest.tabularFiles(page));

        assertEquals(1, links.size());
    }

    /**
     * Verifies UTF-8 and explicitly declared legacy encodings preserve link text.
     *
     * @throws Exception if valid HTML cannot be decoded
     */
    @Test
    void decodesDeclaredHtmlEncodings() throws Exception {
        var uri = URI.create("https://example.test/");
        var utf8 = java.nio.charset.StandardCharsets.UTF_8;
        var legacy = java.nio.charset.Charset.forName("windows-1252");
        var html = "<meta charset=\"UTF-8\"><a href=\"/file.csv\">Llŷn 中文 £€</a>";
        var document = JsoupHtmlLinkDiscoverer.decodeDocument(("\uFEFF" + html).getBytes(utf8), utf8, uri);
        assertEquals("Llŷn 中文 £€", document.selectFirst("a").text());
        var oldHtml = "<meta charset=\"windows-1252\"><a href=\"/file.csv\">Café €</a>";
        for (var declared : java.util.Arrays.asList(legacy, null)) {
            var parsed = JsoupHtmlLinkDiscoverer.decodeDocument(oldHtml.getBytes(legacy), declared, uri);
            assertEquals("Café €", parsed.selectFirst("a").text());
        }
    }

    /**
     * Rejects conflicts and unsupported declarations rather than returning damaged links.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidHtmlEncodings() {
        var uri = URI.create("https://example.test/");
        var utf8 = java.nio.charset.StandardCharsets.UTF_8;
        var legacy = java.nio.charset.Charset.forName("windows-1252");
        var html = "<meta charset=\"UTF-8\"><a href=\"/file.csv\">café</a>";
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> JsoupHtmlLinkDiscoverer.decodeDocument(html.getBytes(utf8), legacy, uri));
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> JsoupHtmlLinkDiscoverer.decodeDocument(("\uFEFF" + html).getBytes(utf8), legacy, uri));
        var unsupported = "<meta charset=\"unknown-charset\"><a href=\"/file.csv\">A</a>";
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> JsoupHtmlLinkDiscoverer.decodeDocument(unsupported.getBytes(utf8), null, uri));
        var malformed = java.util.HexFormat.of().parseHex("3c703eff3c2f703e");
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class,
                () -> JsoupHtmlLinkDiscoverer.decodeDocument(malformed, utf8, uri));
    }
}
