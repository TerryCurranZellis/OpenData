/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply.load;

import static com.towermarsh.opendata.plugin.electric.NesoMeasures.PRECISION;
import static com.towermarsh.opendata.plugin.electric.NesoMeasures.SCALE;
import com.towermarsh.opendata.database.JdbcUpsertExecutor;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.logging.Logger;

/**
 * Load step: upserts generation mix records into
 * {@code electricsupply.GenerationMix} in one transaction. A dry run reports
 * the records as skipped and writes nothing.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricSupplyLoad {

    /**
     * Creates the load step for persisting electricity generation mix observations.
     */
    public ElectricSupplyLoad() {
    }

    /** Logger for electricity generation mix load diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricSupplyLoad.class.getName());
    /** Updates existing electricity generation mix measures identified by UTC observation timestamp. */
    private static final String UPDATE
            = "UPDATE electricsupply.GenerationMix SET "
            + "GasMW=?,CoalMW=?,NuclearMW=?,WindMW=?,EmbeddedWindMW=?,HydroMW=?,"
            + "ImportsMW=?,BiomassMW=?,OtherMW=?,SolarMW=?,StorageMW=?,"
            + "GenerationMW=?,CarbonIntensity=? WHERE DateTimeUtc=?";
    /** Inserts a new electricity generation mix observation with its identifying key. */
    private static final String INSERT
            = "INSERT INTO electricsupply.GenerationMix("
            + "DateTimeUtc,GasMW,CoalMW,NuclearMW,WindMW,EmbeddedWindMW,"
            + "HydroMW,ImportsMW,BiomassMW,OtherMW,SolarMW,StorageMW,"
            + "GenerationMW,CarbonIntensity) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

    /**
     * Persists the records using exact decimal JDBC parameters.
     *
     * @param records parsed records
     * @param context execution context
     * @return metrics
     * @throws SQLException when the database write fails
     */
    public PluginMetrics load(List<GenerationMixRecord> records, PluginExecutionContext context)
            throws SQLException {
        return JdbcUpsertExecutor.executePrepared(records, context, UPDATE, INSERT,
                (update, record) -> {
                    JdbcUpsertExecutor.bindNullableExactDecimals(update, 1, record.values(), PRECISION, SCALE);
                    update.setTimestamp(14, Timestamp.from(record.dateTimeUtc()));
                }, (insert, record) -> {
                    insert.setTimestamp(1, Timestamp.from(record.dateTimeUtc()));
                    JdbcUpsertExecutor.bindNullableExactDecimals(insert, 2, record.values(), PRECISION, SCALE);
                }, LOGGER, "electric-supply");
    }

}
