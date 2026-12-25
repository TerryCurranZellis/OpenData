/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.towermarsh.opendata.parser.CsvDataParser;
import com.towermarsh.opendata.plugin.electricdemand.transform.ElectricDemandTransform;
import com.towermarsh.opendata.plugin.electricsupply.transform.ElectricSupplyTransform;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies the real Core CSV service with both NESO provider transformations.
 * @author Terry Curran
 * @version 4.6.0
 */
class ElectricCsvIntegrationTest {

    /** Temporary directory for NESO CSV integration fixtures. */
    @TempDir
    Path directory;

    /**
     * Verifies that the implementation transform parses rows inside date range.
     *
     * @throws Exception if transform parses rows inside date range fails
     */
    @Test
    void transformParsesRowsInsideDateRange() throws Exception {
        var file = directory.resolve("resource-000.csv");
        Files.writeString(file, "SETTLEMENT_DATE,SETTLEMENT_PERIOD,ND,TSD,"
                + "ENGLAND_WALES_DEMAND,EMBEDDED_WIND_GENERATION,"
                + "EMBEDDED_SOLAR_GENERATION,PUMP_STORAGE_PUMPING\n"
                + "2025-01-01,1,100.123,110,90,5,,0\n2024-12-31,1,1,1,1,1,1,1\n");
        var extraction = new NesoExtraction(directory, List.of(new NesoResource("d 2025", "https://x", file)));
        var settings = new NesoSettings(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                "https://example.org", "x", Duration.ofSeconds(1), Duration.ofSeconds(1));
        var records = new ElectricDemandTransform().transform(new CsvDataParser(), extraction, settings);
        assertEquals(1, records.size());
        assertEquals(new BigDecimal("100.123"), records.get(0).values().get(0));
        assertNull(records.get(0).values().get(4));
        assertEquals(new BigDecimal("0.000"), records.get(0).values().get(5));
    }


    /** Verifies UTC date filtering and nullable supply measures. */
    @Test
    void transformParsesGenerationMix() throws Exception {
        var file = directory.resolve("supply.csv");
        Files.writeString(file, "DATETIME,GAS,COAL,NUCLEAR,WIND,WIND_EMB,HYDRO,IMPORTS,BIOMASS,"
                + "OTHER,SOLAR,STORAGE,GENERATION,CARBON_INTENSITY\n"
                + "2025-01-01T00:00:00Z,100.123,NULL,3,4,5,6,7,8,9,10,-11.234,12,13\n"
                + "2024-12-31T23:30:00Z,1,2,3,4,5,6,7,8,9,10,11,12,13\n");
        var extraction = new NesoExtraction(directory, List.of(new NesoResource("generation", "https://x", file)));
        var settings = new NesoSettings(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                "https://example.org", "x", Duration.ofSeconds(1), Duration.ofSeconds(1));
        var records = new ElectricSupplyTransform().transform(new CsvDataParser(), extraction, settings);
        assertEquals(1, records.size());
        assertEquals(new BigDecimal("100.123"), records.get(0).values().get(0));
        assertNull(records.get(0).values().get(1));
        assertEquals(new BigDecimal("-11.234"), records.get(0).values().get(10));
    }

    /**
     * Verifies that excessive source scale fails during transformation,
     * before a load or dry-run result can be reported.
     *
     * @throws Exception if fixture creation fails
     */
    @Test
    void rejectsExcessScaleDuringTransformation() throws Exception {
        var file = directory.resolve("over-scale.csv");
        Files.writeString(file, "SETTLEMENT_DATE,SETTLEMENT_PERIOD,ND,TSD,"
                + "ENGLAND_WALES_DEMAND,EMBEDDED_WIND_GENERATION,"
                + "EMBEDDED_SOLAR_GENERATION,PUMP_STORAGE_PUMPING\n"
                + "2025-01-01,1,100.1234,110,90,5,,0\n");
        var extraction = new NesoExtraction(directory, List.of(new NesoResource("d 2025", "https://x", file)));
        var settings = new NesoSettings(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
                "https://example.org", "x", Duration.ofSeconds(1), Duration.ofSeconds(1));
        var failure = assertThrows(java.io.IOException.class,
                () -> new ElectricDemandTransform().transform(new CsvDataParser(), extraction, settings));
        assertTrue(failure.getMessage().contains("DECIMAL(18,3) scale"));
        assertTrue(failure.getMessage().contains("record 1"));
    }
}
