/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.load;

import static com.towermarsh.opendata.plugin.electric.NesoMeasures.PRECISION;
import static com.towermarsh.opendata.plugin.electric.NesoMeasures.SCALE;
import com.towermarsh.opendata.database.JdbcUpsertExecutor;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electricdemand.transform.DemandRecord;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;

/**
 * Load step: upserts demand records into {@code electricdemand.Demand} in one
 * transaction. A dry run reports the records as skipped and writes nothing.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public class ElectricDemandLoad {

    /**
     * Creates the load step for persisting electricity demand observations.
     */
    public ElectricDemandLoad() {
    }

    /** Logger for electricity demand load diagnostics. */
    protected static final Logger LOGGER = Logger.getLogger(ElectricDemandLoad.class.getName());
    /** Updates existing electricity demand measures identified by settlement date and period. */
    private static final String UPDATE
            = "UPDATE electricdemand.Demand SET "
            + "NationalDemandMW=?,TransmissionSystemDemandMW=?,EnglandWalesDemandMW=?,"
            + "EmbeddedWindMW=?,EmbeddedSolarMW=?,PumpingMW=? "
            + "WHERE SettlementDate=? AND SettlementPeriod=?";
    /** Inserts a new electricity demand observation with its identifying key. */
    private static final String INSERT
            = "INSERT INTO electricdemand.Demand("
            + "SettlementDate,SettlementPeriod,NationalDemandMW,TransmissionSystemDemandMW,"
            + "EnglandWalesDemandMW,EmbeddedWindMW,EmbeddedSolarMW,PumpingMW) "
            + "VALUES (?,?,?,?,?,?,?,?)";

    /**
     * Persists the records using exact decimal JDBC parameters.
     *
     * @param records parsed records
     * @param context execution context
     * @return metrics
     * @throws SQLException when the database write fails
     */
    public PluginMetrics load(List<DemandRecord> records, PluginExecutionContext context)
            throws SQLException {
        return JdbcUpsertExecutor.executePrepared(records, context, UPDATE, INSERT,
                (update, record) -> {
                    JdbcUpsertExecutor.bindNullableExactDecimals(update, 1, record.values(), PRECISION, SCALE);
                    update.setDate(7, Date.valueOf(record.settlementDate()));
                    update.setInt(8, record.settlementPeriod());
                }, (insert, record) -> {
                    insert.setDate(1, Date.valueOf(record.settlementDate()));
                    insert.setInt(2, record.settlementPeriod());
                    JdbcUpsertExecutor.bindNullableExactDecimals(insert, 3, record.values(), PRECISION, SCALE);
                }, LOGGER, "electric-demand");
    }

}
