/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply.transform;

import com.towermarsh.opendata.plugin.neso.NesoCsv;
import com.towermarsh.opendata.plugin.neso.NesoResourceReader;
import com.towermarsh.opendata.util.DateTimeParsers;
import com.towermarsh.opendata.plugin.neso.NesoExtraction;
import com.towermarsh.opendata.plugin.neso.NesoSettings;
import java.io.IOException;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import org.apache.commons.csv.CSVRecord;

/**
 * Transform step: parses downloaded generation mix CSV files into
 * {@link GenerationMixRecord}s inside the configured date range.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public class ElectricSupplyTransform {

    private static final Logger LOG = Logger.getLogger(ElectricSupplyTransform.class.getName());

    /**
     * Parses all downloaded files.
     *
     * @param extraction downloaded files
     * @param settings NESO settings (date range)
     * @return parsed records
     * @throws IOException when a file cannot be read
     */
    public List<GenerationMixRecord> transform(final NesoExtraction extraction, final NesoSettings settings)
            throws IOException {
        var records = NesoResourceReader.read(extraction, settings,
                ElectricSupplyTransform::parse, record -> record.dateTimeUtc().atOffset(ZoneOffset.UTC).toLocalDate());
        LOG.info(() -> "electric-supply transform: files=%d, records=%d"
                .formatted(extraction.resources().size(), records.size()));
        return records;
    }

    /**
     * Parse.
     *
     * @param row input row
     * @return result of parse
     */
    static GenerationMixRecord parse(final CSVRecord row) {
        var instant = DateTimeParsers.parseInstant(NesoCsv.field(row, "DATETIME", "Date & Time"));
        var values = Arrays.asList(
                NesoCsv.number(row, "GAS"), NesoCsv.number(row, "COAL"), NesoCsv.number(row, "NUCLEAR"),
                NesoCsv.number(row, "WIND"), NesoCsv.number(row, "WIND_EMB"), NesoCsv.number(row, "HYDRO"),
                NesoCsv.number(row, "IMPORTS"), NesoCsv.number(row, "BIOMASS"), NesoCsv.number(row, "OTHER"),
                NesoCsv.number(row, "SOLAR"), NesoCsv.number(row, "STORAGE"), NesoCsv.number(row, "GENERATION"),
                NesoCsv.number(row, "CARBON_INTENSITY"));
        return new GenerationMixRecord(instant, values);
    }
}
