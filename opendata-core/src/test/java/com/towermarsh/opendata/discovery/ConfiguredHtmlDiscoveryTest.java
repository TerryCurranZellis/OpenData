/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;

import org.junit.jupiter.api.Test;

import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.exception.DownloadException;

/**
 * @author Terry Curran
 * @version 4.5.1
 */
class ConfiguredHtmlDiscoveryTest {

    /**
     * Verifies that the implementation resolves relative workbook link using
     * text and href patterns.
     *
     * @throws DownloadException if resolves relative workbook link using text
     * and href patterns fails
     */
    @Test
    void resolvesRelativeWorkbookLinkUsingTextAndHrefPatterns() throws DownloadException {
        String html = """
                <html><body>
                  <a href="/files/notes.pdf">Notes</a>
                  <a href="/files/cap-rates.xlsx">
                    Final levelised cap rates model
                  </a>
                </body></html>
                """;

        var definition = new LinkDiscoveryDefinition(
                "a[href]",
                "(?i).*\\.xlsx$",
                "(?i).*final levelised cap rates model.*",
                false);

        URI resolved = new JsoupHtmlLinkDiscoverer().resolve(
                URI.create("https://example.org/publications/current"),
                html,
                definition);

        assertEquals(
                URI.create("https://example.org/files/cap-rates.xlsx"),
                resolved);
    }

    /**
     * Verifies that the implementation fails clearly when no link matches.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void failsClearlyWhenNoLinkMatches() {
        var definition = new LinkDiscoveryDefinition(
                "a[href]",
                "(?i).*\\.xlsx$",
                "",
                false);

        assertThrows(
                DownloadException.class,
                () -> new JsoupHtmlLinkDiscoverer().resolve(
                        URI.create("https://example.org/"),
                        "<a href='file.csv'>CSV</a>",
                        definition));
    }

    /**
     * Verifies raw href matching, CSS filtering and first/last selection.
     */
    @Test
    void preservesConfiguredSelectionPolicy() throws DownloadException {
        var page = URI.create("https://example.org/publications/index.html");
        var html = """
                <a href="outside.xlsx">Final</a>
                <section id="files">
                  <a href="first.xlsx" title="ignored">Final</a>
                  <a href="other.xlsx">Draft</a>
                  <a href="last.xlsx">Final</a>
                </section>
                """;
        var first = new LinkDiscoveryDefinition("#files a[href]", "[a-z]+\\.xlsx", "Final", false);
        var last = new LinkDiscoveryDefinition("#files a[href]", "[a-z]+\\.xlsx", "Final", true);
        var service = new JsoupHtmlLinkDiscoverer();
        assertEquals(page.resolve("first.xlsx"), service.resolve(page, html, first));
        assertEquals(page.resolve("last.xlsx"), service.resolve(page, html, last));
    }
}
