/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.load;

import com.towermarsh.opendata.database.PersistenceResult;

import com.towermarsh.opendata.plugin.octopus.common.load.ElectricityRecordUpsertAdapter;
import com.towermarsh.opendata.plugin.octopus.common.load.GasRecordUpsertAdapter;
import com.towermarsh.opendata.plugin.octopus.common.load.OctopusBillingTarget;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.database.JdbcTransactionTemplate;
import com.towermarsh.opendata.database.JdbcUpsertExecutor;
import com.towermarsh.opendata.plugin.octopusadjustment.extract.ExtractedOctopusAdjustment;
import com.towermarsh.opendata.plugin.octopusadjustment.transform.OctopusAdjustmentParseResult;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;
import java.util.UUID;

/**
 * Transactionally persists adjustment billing records and source completion.
 *
 * <p>
 * All writes target adjustment-specific tables. Electricity upserts, gas
 * upserts and file-ledger completion share one transaction.</p>
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 3.1.0
 */
public final class OctopusAdjustmentPersistenceRepository {

    /** Upsert adapter targeting the electricity adjustment table. */
    private static final ElectricityRecordUpsertAdapter ELECTRICITY_ADAPTER
            = new ElectricityRecordUpsertAdapter(OctopusBillingTarget.ADJUSTMENT);
    /** Upsert adapter targeting the gas adjustment table. */
    private static final GasRecordUpsertAdapter GAS_ADAPTER
            = new GasRecordUpsertAdapter(OctopusBillingTarget.ADJUSTMENT);

    /** Transaction template ensuring atomic persistence of adjustment batches. */
    private final JdbcTransactionTemplate transactionTemplate;

    /**
     * Creates the repository.
     *
     * @param database database resource manager
     * @since 3.1.0
     */
    public OctopusAdjustmentPersistenceRepository(DatabaseResourceManager database) {
        this.transactionTemplate = new JdbcTransactionTemplate(
                Objects.requireNonNull(database, "database"));
    }

    /**
     * Saves one transformed adjustment batch.
     *
     * @param batch transformed adjustment batch
     * @param runId execution run identifier
     * @return persistence counts
     * @since 3.1.0
     */
    public PersistenceResult save(
            OctopusAdjustmentParseResult batch,
            UUID runId) {
        Objects.requireNonNull(batch, "batch");
        Objects.requireNonNull(runId, "runId");
        return transactionTemplate.execute(
                "Unable to persist Octopus adjustment batch",
                connection -> persistBatch(connection, batch, runId));
    }

    /**
     * Persist batch.
     *
     * @param connection input connection
     * @param batch input batch
     * @param runId requested run id
     * @return result of persist batch
     * @throws SQLException if persist batch fails
     */
    private static PersistenceResult persistBatch(
            Connection connection,
            OctopusAdjustmentParseResult batch,
            UUID runId) throws SQLException {
        var electricity = JdbcUpsertExecutor.execute(
                connection,
                batch.electricityRecords(),
                runId,
                ELECTRICITY_ADAPTER);
        var gas = JdbcUpsertExecutor.execute(
                connection,
                batch.gasRecords(),
                runId,
                GAS_ADAPTER);

        for (var source : batch.sources()) {
            markCompleted(connection, source, runId);
        }

        var total = electricity.plus(gas);
        return new PersistenceResult(
                total.inserted(),
                total.updated(),
                0);
    }

    /**
     * Mark completed.
     *
     * @param connection input connection
     * @param source input source
     * @param runId requested run id
     * @throws SQLException if mark completed fails
     */
    private static void markCompleted(
            Connection connection,
            ExtractedOctopusAdjustment source,
            UUID runId) throws SQLException {
        var sql
                = """
                MERGE octopus.adjustment_file WITH (HOLDLOCK) AS target
                USING (SELECT ? AS file_name, ? AS sha256) AS source
                   ON target.file_name = source.file_name
                  AND target.sha256 = source.sha256
                WHEN MATCHED THEN
                    UPDATE SET size_bytes = ?,
                               status = 'COMPLETED',
                               last_run_id = ?,
                               processed_at = SYSUTCDATETIME(),
                               failure_message = NULL
                WHEN NOT MATCHED THEN
                    INSERT (file_name, sha256, size_bytes,
                            status, last_run_id, processed_at)
                    VALUES (?, ?, ?, 'COMPLETED', ?, SYSUTCDATETIME());
                """;
        JdbcQueries.update(connection, sql, statement -> {
            var parameter = 1;
            statement.setNString(parameter++, UnicodeText.requireUtf16Capacity(source.fileName(), 260, "file name"));
            statement.setString(parameter++, source.sha256());
            statement.setLong(parameter++, source.sizeBytes());
            statement.setObject(parameter++, runId, Types.VARCHAR);
            statement.setNString(parameter++, UnicodeText.requireUtf16Capacity(source.fileName(), 260, "file name"));
            statement.setString(parameter++, source.sha256());
            statement.setLong(parameter++, source.sizeBytes());
            statement.setObject(parameter, runId, Types.VARCHAR);
        });
    }
}
