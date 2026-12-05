/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.discovery;

import com.towermarsh.opendata.exception.DiscoveryException;
import java.util.List;

/**
 * Selects one download link from a set of discovered candidates.
  *
 * @author Terry Curran
 * @version 4.4.0
 */
public interface DiscoveredLinkSelector {

    /**
     * Selects one candidate.
     *
     * @param candidates discovered candidates
     * @param preferredTerms terms used to favour the intended dataset
     * @return selected candidate
     * @throws DiscoveryException if selection is unsafe or impossible
     */
    DiscoveredLink select(
            final List<DiscoveredLink> candidates,
            final List<String> preferredTerms) throws DiscoveryException;
}
