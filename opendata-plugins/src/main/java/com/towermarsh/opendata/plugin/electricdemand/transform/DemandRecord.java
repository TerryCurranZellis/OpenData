/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.transform;

import com.towermarsh.opendata.plugin.electric.NesoMeasures;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One half-hourly GB demand observation.
 *
 * @param settlementDate settlement date
 * @param settlementPeriod settlement period (1-50)
 * @param values nullable exact MW values in order: national demand, transmission
 * system demand, England and Wales demand, embedded wind, embedded solar,
 * pumping
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record DemandRecord(
        LocalDate settlementDate,
        int settlementPeriod,
        List<BigDecimal> values) {

    /**
     * Number of measure columns.
     */
    public static final int MEASURES = 6;

    /**
     * Validates the record and normalises nullable measures to the SQL scale.
     *
     * @throws IllegalArgumentException if a measure cannot be stored exactly
     */
    public DemandRecord {
        if (settlementPeriod < 1 || settlementPeriod > 50) {
            throw new IllegalArgumentException("Invalid settlement period: " + settlementPeriod);
        }
        values = NesoMeasures.validate(values, MEASURES);
    }

    /**
     * Returns an immutable snapshot of the nullable decimal measures.
     *
     * @return defensive copy of the measures
     */
    @Override
    public List<BigDecimal> values() {
        return Collections.unmodifiableList(new ArrayList<>(values));
    }
}
