/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.transform;

import com.towermarsh.opendata.plugin.electric.NesoCsv;
import com.towermarsh.opendata.plugin.electric.NesoResourceReader;
import com.towermarsh.opendata.util.DateTimeParsers;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import org.apache.commons.csv.CSVRecord;

/**
 * Transform step: parses downloaded demand CSV files into {@link DemandRecord}s
 * inside the configured date range.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public class ElectricDemandTransform {

    private static final Logger LOG = Logger.getLogger(ElectricDemandTransform.class.getName());

    /**
     * Parses all downloaded files.
     *
     * @param extraction downloaded files
     * @param settings NESO settings (date range)
     * @return parsed records
     * @throws IOException when a file cannot be read
     */
    public List<DemandRecord> transform( NesoExtraction extraction, NesoSettings settings)
            throws IOException {
        var records = NesoResourceReader.read(extraction, settings,
                ElectricDemandTransform::parse, DemandRecord::settlementDate);
        LOG.info(() -> "electric-demand transform: files=%d, records=%d"
                .formatted(extraction.resources().size(), records.size()));
        return records;
    }

    /**
     * Parse.
     *
     * @param row input row
     * @return result of parse
     */
    static DemandRecord parse( CSVRecord row) {
        var date = DateTimeParsers.parseDate(NesoCsv.field(row, "SETTLEMENT_DATE", "Settlement Date"));
        var period = Integer.parseInt(NesoCsv.field(row, "SETTLEMENT_PERIOD", "Settlement Period"));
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
