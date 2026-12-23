/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.transform;

import com.towermarsh.opendata.exception.ImportException;
import java.util.Arrays;
import java.util.Locale;

/**
 * Ofgem charge-restriction regions and their stored dimension codes.
 *
 * @author Terry Curran
 * @since 4.2.0
 * @version 4.6.0
 */
public enum OfgemRegion {
    /** Great Britain aggregate average. */
    GB_AVERAGE("gb average"),
    /** North West charge-restriction region. */
    NORTH_WEST("north west"),
    /** Northern charge-restriction region. */
    NORTHERN("northern"),
    /** Yorkshire charge-restriction region. */
    YORKSHIRE("yorkshire"),
    /** Northern Scotland charge-restriction region. */
    NORTHERN_SCOTLAND("northern scotland"),
    /** Southern charge-restriction region. */
    SOUTHERN("southern"),
    /** Southern Scotland charge-restriction region. */
    SOUTHERN_SCOTLAND("southern scotland"),
    /** North Wales and Mersey charge-restriction region. */
    N_WALES_AND_MERSEY("n wales and mersey"),
    /** London charge-restriction region. */
    LONDON("london"),
    /** South East charge-restriction region. */
    SOUTH_EAST("south east"),
    /** Eastern charge-restriction region. */
    EASTERN("eastern"),
    /** East Midlands charge-restriction region. */
    EAST_MIDLANDS("east midlands"),
    /** Midlands charge-restriction region. */
    MIDLANDS("midlands"),
    /** Southern Western charge-restriction region. */
    SOUTHERN_WESTERN("southern western"),
    /** South Wales charge-restriction region. */
    SOUTH_WALES("south wales");

    /** Lower-case worksheet label used when resolving published region names. */
    private final String label;

    /**
     * Creates a ofgem region instance.
     *
     * @param label label
     */
    OfgemRegion( String label) {
        this.label = label;
    }

    /**
     * Returns the region dimension code stored by OpenData.
     *
     * @return persisted region code
     */
    public String code() {
        return name();
    }

    /**
     * Resolves a worksheet label, including VAT-annotated GB average rows.
     *
     * @param displayName region label from the worksheet
     * @return matching Ofgem region
     * @throws ImportException if no region matches the label
     */
    public static OfgemRegion fromDisplayName( String displayName) throws ImportException {
        if (displayName == null) {
            throw new ImportException("Unrecognised Ofgem charge-restriction region: null");
        }
        var normalised = displayName.trim().toLowerCase(Locale.ROOT);
        if (normalised.startsWith(GB_AVERAGE.label)) {
            return GB_AVERAGE;
        }
        return Arrays.stream(values())
                .filter(region -> region.label.equals(normalised))
                .findFirst()
                .orElseThrow(() -> new ImportException(
                        "Unrecognised Ofgem charge-restriction region: " + displayName));
    }
}
