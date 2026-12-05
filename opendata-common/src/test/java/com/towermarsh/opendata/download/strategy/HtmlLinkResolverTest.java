/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;

import org.junit.jupiter.api.Test;

import com.towermarsh.opendata.config.model.LinkDiscoveryDefinition;
import com.towermarsh.opendata.exception.DownloadException;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class HtmlLinkResolverTest {

    /**
     * Verifies that the implementation resolves relative workbook link using text and href patterns.
     *
     * @throws DownloadException if resolves relative workbook link using text and href patterns fails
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

        URI resolved = new HtmlLinkResolver().resolve(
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
                () -> new HtmlLinkResolver().resolve(
                        URI.create("https://example.org/"),
                        "<a href='file.csv'>CSV</a>",
                        definition));
    }
}
