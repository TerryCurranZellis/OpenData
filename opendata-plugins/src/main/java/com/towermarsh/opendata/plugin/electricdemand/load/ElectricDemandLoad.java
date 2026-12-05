/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricdemand.load;

import com.towermarsh.opendata.common.database.jdbc.JdbcUpsertExecutor;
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
 * @version 4.4.0
 */
public class ElectricDemandLoad {

    private static final Logger LOG = Logger.getLogger(ElectricDemandLoad.class.getName());
    private static final String UPDATE = "UPDATE electricdemand.Demand SET "
            + "NationalDemandMW=?,TransmissionSystemDemandMW=?,EnglandWalesDemandMW=?,"
            + "EmbeddedWindMW=?,EmbeddedSolarMW=?,PumpingMW=? "
            + "WHERE SettlementDate=? AND SettlementPeriod=?";
    private static final String INSERT = "INSERT INTO electricdemand.Demand("
            + "SettlementDate,SettlementPeriod,NationalDemandMW,TransmissionSystemDemandMW,"
            + "EnglandWalesDemandMW,EmbeddedWindMW,EmbeddedSolarMW,PumpingMW) "
            + "VALUES (?,?,?,?,?,?,?,?)";

    /**
     * Persists the records.
     *
     * @param records parsed records
     * @param context execution context
     * @return metrics
     * @throws SQLException when the database write fails
     */
    public PluginMetrics load(final List<DemandRecord> records, final PluginExecutionContext context)
            throws SQLException {
        return JdbcUpsertExecutor.executePrepared(records, context, UPDATE, INSERT,
                (update, record) -> {
                    JdbcUpsertExecutor.bindNullableDecimals(update, 1, record.values());
                    update.setDate(7, Date.valueOf(record.settlementDate()));
                    update.setInt(8, record.settlementPeriod());
                }, (insert, record) -> {
                    insert.setDate(1, Date.valueOf(record.settlementDate()));
                    insert.setInt(2, record.settlementPeriod());
                    JdbcUpsertExecutor.bindNullableDecimals(insert, 3, record.values());
                }, LOG, "electric-demand");
    }

    /**
     * Binds decimal measures to a prepared statement.
     *
     * @param statement destination statement
     * @param first first parameter position
     * @param values nullable measures
     * @throws SQLException when binding fails
     * @deprecated Since 4.3.0, use {@link JdbcUpsertExecutor#bindNullableDecimals}.
     */
    @Deprecated(since = "4.3.0", forRemoval = true)
    private static void bind(final java.sql.PreparedStatement statement, final int first,
            final List<Double> values) throws SQLException {
        JdbcUpsertExecutor.bindNullableDecimals(statement, first, values);
    }
}
