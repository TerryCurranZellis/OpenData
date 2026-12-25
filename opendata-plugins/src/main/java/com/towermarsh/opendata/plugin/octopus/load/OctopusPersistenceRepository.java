/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopus.load;

import com.towermarsh.opendata.database.PersistenceResult;

import com.towermarsh.opendata.plugin.octopus.common.load.ElectricityRecordUpsertAdapter;
import com.towermarsh.opendata.plugin.octopus.common.load.GasRecordUpsertAdapter;
import com.towermarsh.opendata.plugin.octopus.common.load.OctopusBillingTarget;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.database.JdbcTransactionTemplate;
import com.towermarsh.opendata.database.JdbcUpsertExecutor;
import com.towermarsh.opendata.plugin.octopus.common.extract.ExtractedOctopusStatement;
import com.towermarsh.opendata.plugin.octopus.common.transform.OctopusParseResult;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;
import java.util.UUID;

/**
 * Transactionally persists an Octopus statement batch and its file ledger.
 *
 * <p>
 * Electricity and gas records use the same generic upsert executor while
 * retaining separate typed SQL adapters for their different columns.
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 2.0.0
 */
public final class OctopusPersistenceRepository {

    /** Upsert adapter targeting the ordinary electricity statement table. */
    private static final ElectricityRecordUpsertAdapter ELECTRICITY_ADAPTER
            = new ElectricityRecordUpsertAdapter(OctopusBillingTarget.STATEMENT);
    /** Upsert adapter targeting the ordinary gas statement table. */
    private static final GasRecordUpsertAdapter GAS_ADAPTER
            = new GasRecordUpsertAdapter(OctopusBillingTarget.STATEMENT);

    /** Transaction template ensuring atomic persistence of billing data and file provenance. */
    private final JdbcTransactionTemplate transactionTemplate;

    /**
     * Creates a repository backed by the supplied database resource manager.
     *
     * @param database database resource manager
     * @since 2.0.0
     */
    public OctopusPersistenceRepository(DatabaseResourceManager database) {
        this.transactionTemplate = new JdbcTransactionTemplate(
                Objects.requireNonNull(database, "database"));
    }

    /**
     * Saves transformed Octopus billing records and statement-file metadata.
     *
     * @param batch transformed Octopus statement batch
     * @param runId plugin execution identifier
     * @return persistence counts
     * @since 2.0.0
     */
    public PersistenceResult save(
            OctopusParseResult batch,
            UUID runId) {
        Objects.requireNonNull(batch, "batch");
        Objects.requireNonNull(runId, "runId");

        return transactionTemplate.execute(
                "Unable to persist Octopus statement batch",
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
            OctopusParseResult batch,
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

        for (var statement : batch.statements()) {
            markCompleted(connection, statement, runId);
        }

        var total = electricity.plus(gas);
        return new PersistenceResult(total.inserted(), total.updated(), 0);
    }

    /**
     * Mark completed.
     *
     * @param connection input connection
     * @param statement input statement
     * @param runId requested run id
     * @throws SQLException if mark completed fails
     */
    private static void markCompleted(
            Connection connection,
            ExtractedOctopusStatement statement,
            UUID runId) throws SQLException {
        var sql = """
                MERGE octopus.statement_file WITH (HOLDLOCK) AS target
                USING (SELECT ? AS file_name, ? AS sha256) AS source
                   ON target.file_name = source.file_name
                  AND target.sha256 = source.sha256
                WHEN MATCHED THEN
                    UPDATE SET statement_date = ?,
                               size_bytes = ?,
                               status = 'COMPLETED',
                               last_run_id = ?,
                               processed_at = SYSUTCDATETIME(),
                               failure_message = NULL
                WHEN NOT MATCHED THEN
                    INSERT (file_name, statement_date, sha256, size_bytes,
                            status, last_run_id, processed_at)
                    VALUES (?, ?, ?, ?, 'COMPLETED', ?, SYSUTCDATETIME());
                """;
        JdbcQueries.update(connection, sql, preparedStatement -> {
            var parameter = 1;
            preparedStatement.setNString(parameter++, UnicodeText.requireUtf16Capacity(statement.fileName(), 260, "file name"));
            preparedStatement.setString(parameter++, statement.sha256());
            preparedStatement.setDate(parameter++, Date.valueOf(statement.statementDate()));
            preparedStatement.setLong(parameter++, statement.sizeBytes());
            preparedStatement.setObject(parameter++, runId, Types.VARCHAR);
            preparedStatement.setNString(parameter++, UnicodeText.requireUtf16Capacity(statement.fileName(), 260, "file name"));
            preparedStatement.setDate(parameter++, Date.valueOf(statement.statementDate()));
            preparedStatement.setString(parameter++, statement.sha256());
            preparedStatement.setLong(parameter++, statement.sizeBytes());
            preparedStatement.setObject(parameter, runId, Types.VARCHAR);
        });
    }
}
