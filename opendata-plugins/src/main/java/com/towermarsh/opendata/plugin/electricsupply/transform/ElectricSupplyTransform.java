/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply.transform;

import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import com.towermarsh.opendata.plugin.electric.NesoCsv;
import com.towermarsh.opendata.plugin.electric.NesoResourceReader;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import com.towermarsh.opendata.plugin.electric.NesoSettings;
import java.io.IOException;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.towermarsh.opendata.parsing.CsvParserService;
import com.towermarsh.opendata.parsing.DataRow;

/**
 * Transform step: parses downloaded generation mix CSV files into
 * {@link GenerationMixRecord}s inside the configured date range.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricSupplyTransform {

    /**
     * Creates the transformation step for parsing electricity generation mix observations.
     */
    public ElectricSupplyTransform() {
    }

    /** Logger for electricity generation mix transform diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricSupplyTransform.class.getName());

    /**
     * Parses all downloaded files.
     *
     * @param parser framework CSV service
     * @param extraction downloaded files
     * @param settings NESO settings (date range)
     * @return parsed records
     * @throws IOException when a file cannot be read
     */
    public List<GenerationMixRecord> transform(CsvParserService parser, NesoExtraction extraction, NesoSettings settings)
            throws IOException {
        var records = NesoResourceReader.read(parser, extraction, settings,
                ElectricSupplyTransform::parse, record -> record.dateTimeUtc().atOffset(ZoneOffset.UTC).toLocalDate());
        LOGGER.log(Level.INFO, () -> "electric-supply transform: files=%s, records=%s"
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
    static GenerationMixRecord parse(DataRow row) {
        var instant = DateTimeParsers.parseInstant(row.field("DATETIME", "Date & Time"));
        var values = Arrays.asList(
                NesoCsv.number(row, "GAS"), NesoCsv.number(row, "COAL"), NesoCsv.number(row, "NUCLEAR"),
                NesoCsv.number(row, "WIND"), NesoCsv.number(row, "WIND_EMB"), NesoCsv.number(row, "HYDRO"),
                NesoCsv.number(row, "IMPORTS"), NesoCsv.number(row, "BIOMASS"), NesoCsv.number(row, "OTHER"),
                NesoCsv.number(row, "SOLAR"), NesoCsv.number(row, "STORAGE"), NesoCsv.number(row, "GENERATION"),
                NesoCsv.number(row, "CARBON_INTENSITY"));
        return new GenerationMixRecord(instant, values);
    }
}
