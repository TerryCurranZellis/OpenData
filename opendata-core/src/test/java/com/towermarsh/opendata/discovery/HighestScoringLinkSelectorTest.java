/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.towermarsh.opendata.exception.DiscoveryException;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class HighestScoringLinkSelectorTest {

    /**
     * Verifies that the implementation favours preferred term in filename.
     *
     * @throws Exception if favours preferred term in filename fails
     */
    @Test
    void favoursPreferredTermInFilename() throws Exception {
        DiscoveredLink general = link("general-data.xlsx", "Price cap table");
        DiscoveredLink annex = link("price-cap-annex.xlsx", "Download");

        DiscoveredLink selected = new HighestScoringLinkSelector()
                .select(List.of(general, annex), List.of("price cap"));

        assertEquals(annex, selected);
    }

    /**
     * Verifies that the implementation rejects equal best scores.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsEqualBestScores() {
        DiscoveredLink first = link("one.xlsx", "Dataset");
        DiscoveredLink second = link("two.xlsx", "Dataset");

        assertThrows(DiscoveryException.class,
                () -> new HighestScoringLinkSelector()
                        .select(List.of(first, second), List.of("missing")));
    }

    /**
     * Link.
     *
     * @param filename filename
     * @param text text
     * @return result of link
     */
    private static DiscoveredLink link(final String filename, final String text) {
        URI page = URI.create("https://example.test/");
        URI target = page.resolve(filename);
        return new DiscoveredLink(page, target, text, "", filename, "xlsx");
    }
}
