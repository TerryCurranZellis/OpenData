/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply.transform;

import com.towermarsh.opendata.plugin.electric.NesoMeasures;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One half-hourly GB generation mix observation.
 *
 * @param dateTimeUtc observation instant (UTC)
 * @param values nullable exact decimal values in order: gas, coal, nuclear, wind, embedded
 * wind, hydro, imports, biomass, other, solar, storage, generation, carbon
 * intensity
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record GenerationMixRecord(Instant dateTimeUtc, List<BigDecimal> values) {

    /**
     * Number of measure columns.
     */
    public static final int MEASURES = 13;

    /**
     * Validates the record and normalises nullable measures to the SQL scale.
     *
     * @throws IllegalArgumentException if a measure cannot be stored exactly
     */
    public GenerationMixRecord {
        values = NesoMeasures.validate(values, MEASURES);
    }
}
