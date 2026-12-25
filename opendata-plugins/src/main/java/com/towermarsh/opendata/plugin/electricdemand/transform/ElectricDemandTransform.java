/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.transform;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.electric.NesoCsv;
import com.towermarsh.opendata.plugin.electric.NesoResourceReader;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.DataRow;

/**
 * Transform step: parses downloaded demand CSV files into {@link DemandRecord}s
 * inside the configured date range.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricDemandTransform {

    /**
     * Creates the transformation step for parsing electricity demand observations.
     */
    public ElectricDemandTransform() {
    }

    /** Logger for electricity demand transform diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricDemandTransform.class.getName());

    /**
     * Parses all downloaded files.
     *
     * @param parser framework CSV service
     * @param extraction downloaded files
     * @param settings NESO settings (date range)
     * @return parsed records
     * @throws IOException when a file cannot be read
     */
    public List<DemandRecord> transform(CsvParserService parser, NesoExtraction extraction, NesoSettings settings)
            throws IOException {
        var records = NesoResourceReader.read(parser, extraction, settings,
                ElectricDemandTransform::parse, DemandRecord::settlementDate);
        LOGGER.log(Level.INFO, () -> "electric-demand transform: files=%s, records=%s"
                .formatted(formatInteger(extraction.resources().size()), formatInteger(records.size())));
        return records;
    }

    /**
     * Parses an observation with exact decimal measures.
     *
     * @param row input row
     * @return validated observation with nullable exact measures
     * @throws IllegalArgumentException if a source value is malformed or exceeds SQL precision or scale
     */
    static DemandRecord parse(DataRow row) {
        var date = DateTimeParsers.parseDate(row.field("SETTLEMENT_DATE", "Settlement Date"));
        var period = Integer.parseInt(row.field("SETTLEMENT_PERIOD", "Settlement Period"));
        var values = Arrays.asList(
                NesoCsv.number(row, "ND", "National Demand"),
                NesoCsv.number(row, "TSD", "Transmission System Demand"),
                NesoCsv.number(row, "ENGLAND_WALES_DEMAND", "England and Wales Demand"),
                NesoCsv.number(row, "EMBEDDED_WIND_GENERATION", "Estimated Embedded Wind Generation"),
                NesoCsv.number(row, "EMBEDDED_SOLAR_GENERATION", "Estimated Embedded Solar Generation"),
                NesoCsv.number(row, "PUMP_STORAGE_PUMPING", "Pump Storage Pumping"));
        return new DemandRecord(date, period, values);
    }
}
