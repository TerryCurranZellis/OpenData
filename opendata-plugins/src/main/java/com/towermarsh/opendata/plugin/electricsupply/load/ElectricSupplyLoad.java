/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.electricsupply.load;

import com.towermarsh.opendata.common.database.jdbc.JdbcUpsertExecutor;
import com.towermarsh.opendata.plugin.PluginExecutionContext;
import com.towermarsh.opendata.plugin.PluginMetrics;
import com.towermarsh.opendata.plugin.electricsupply.transform.GenerationMixRecord;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.logging.Logger;

/**
 * Load step: upserts generation mix records into {@code electricsupply.GenerationMix}
 * in one transaction. A dry run reports the records as skipped and writes nothing.
 *
 * @author Terry Curran
 * @version 4.4.0
 */
public class ElectricSupplyLoad {

    private static final Logger LOG = Logger.getLogger(ElectricSupplyLoad.class.getName());
    private static final String UPDATE = "UPDATE electricsupply.GenerationMix SET "
            + "GasMW=?,CoalMW=?,NuclearMW=?,WindMW=?,EmbeddedWindMW=?,HydroMW=?,"
            + "ImportsMW=?,BiomassMW=?,OtherMW=?,SolarMW=?,StorageMW=?,"
            + "GenerationMW=?,CarbonIntensity=? WHERE DateTimeUtc=?";
    private static final String INSERT = "INSERT INTO electricsupply.GenerationMix("
            + "DateTimeUtc,GasMW,CoalMW,NuclearMW,WindMW,EmbeddedWindMW,"
            + "HydroMW,ImportsMW,BiomassMW,OtherMW,SolarMW,StorageMW,"
            + "GenerationMW,CarbonIntensity) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

    /**
     * Persists the records.
     *
     * @param records parsed records
     * @param context execution context
     * @return metrics
     * @throws SQLException when the database write fails
     */
    public PluginMetrics load(final List<GenerationMixRecord> records, final PluginExecutionContext context)
            throws SQLException {
        return JdbcUpsertExecutor.executePrepared(records, context, UPDATE, INSERT,
                (update, record) -> {
                    JdbcUpsertExecutor.bindNullableDecimals(update, 1, record.values());
                    update.setTimestamp(14, Timestamp.from(record.dateTimeUtc()));
                }, (insert, record) -> {
                    insert.setTimestamp(1, Timestamp.from(record.dateTimeUtc()));
                    JdbcUpsertExecutor.bindNullableDecimals(insert, 2, record.values());
                }, LOG, "electric-supply");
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
