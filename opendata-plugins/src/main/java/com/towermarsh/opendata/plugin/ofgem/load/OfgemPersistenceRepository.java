/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.ofgem.load;

import com.towermarsh.opendata.common.database.jdbc.PersistenceResult;

import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.database.JdbcBatchExecutor;
import com.towermarsh.opendata.common.database.jdbc.JdbcTransactionTemplate;
import com.towermarsh.opendata.transport.ResolvedDownload;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapLevel;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapPeriod;
import com.towermarsh.opendata.plugin.ofgem.transform.OfgemPriceCapWorkbookData;
import java.io.IOException;
import com.towermarsh.opendata.util.FileOperations;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

/**
 * Transactional SQL Server persistence for one Ofgem workbook.
 *
 * @author Terry Curran
 * @version 4.5.1
 * @since 2.0.0
 */
public final class OfgemPersistenceRepository {

    private static final int LEVEL_BATCH_SIZE = 500;

    private final JdbcTransactionTemplate transactions;

    /**
     * Creates an Ofgem persistence repository.
     *
     * @param database database resource manager
     * @since 2.0.0
     */
    public OfgemPersistenceRepository(DatabaseResourceManager database) {
        transactions = new JdbcTransactionTemplate(
                Objects.requireNonNull(database, "database"));
    }

    /**
     * Persists one transformed Ofgem price-cap workbook transactionally.
     *
     * @param definition resolved Ofgem plugin definition
     * @param download downloaded workbook metadata
     * @param data transformed workbook data
     * @return persistence statistics
     * @since 2.0.0
     */
    public PersistenceResult persist(
            PluginDefinition definition,
            ResolvedDownload download,
            OfgemPriceCapWorkbookData data) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(download, "download");
        Objects.requireNonNull(data, "data");

        return transactions.execute(
                "Unable to persist Ofgem price-cap data",
                connection -> persist(connection, definition, download, data));
    }

    /**
     * Persist.
     *
     * @param connection input connection
     * @param definition input definition
     * @param download input download
     * @param data input data
     * @return result of persist
     * @throws SQLException if persist fails
     * @throws IOException if persist fails
     */
    private static PersistenceResult persist(
            Connection connection,
            PluginDefinition definition,
            ResolvedDownload download,
            OfgemPriceCapWorkbookData data)
            throws SQLException, IOException {
        var datasetId = requireDatasetId(
                connection,
                definition.datasetId(),
                definition.id());
        var ingestionRunId = insertRun(connection, datasetId, download);
        var sourceFileId = insertSourceFile(connection, ingestionRunId, download);
        clearCurrentFlag(connection);

        var existingPeriodId = findPeriodId(connection, data.period());
        long periodId;
        long updated;
        if (existingPeriodId == null) {
            periodId = insertPeriod(connection, data.period(), sourceFileId);
            updated = 0;
        } else {
            periodId = existingPeriodId;
            updatePeriod(connection, periodId, data.period(), sourceFileId);
            updated = data.levels().size();
        }

        deleteLevels(connection, periodId);
        var inserted = insertLevels(
                connection,
                periodId,
                ingestionRunId,
                data.levels());
        completeRun(connection, ingestionRunId, data.levels().size(), inserted);

        return new PersistenceResult(
                existingPeriodId == null ? inserted : 0,
                updated,
                0);
    }

    /**
     * Validates dataset id.
     *
     * @param connection input connection
     * @param datasetCode input dataset code
     * @param pluginCode input plugin code
     * @return result of require dataset id
     * @throws SQLException if require dataset id fails
     */
    private static long requireDatasetId(
            Connection connection,
            String datasetCode,
            String pluginCode) throws SQLException {
        var sql
                = """
                SELECT TOP (2) dataset_id
                FROM core.dataset
                WHERE dataset_code = ?
                   OR (plugin_code = ? AND is_active = 1)
                ORDER BY CASE WHEN dataset_code = ? THEN 0 ELSE 1 END,
                         dataset_id
                """;

        return JdbcQueries.query(connection, sql, statement -> {
            statement.setString(1, datasetCode);
            statement.setString(2, pluginCode);
            statement.setString(3, datasetCode);
        }, results -> {
            if (!results.next()) {
                throw new SQLException(
                        "Dataset is not seeded in core.dataset: " + datasetCode
                        + " (plugin " + pluginCode + ")");
            }

            var datasetId = results.getLong(1);
            if (results.next()) {
                throw new SQLException(
                        "More than one active dataset is configured for plugin: "
                        + pluginCode);
            }
            return datasetId;
        });
    }

    /**
     * Insert run.
     *
     * @param connection input connection
     * @param datasetId requested dataset id
     * @param download input download
     * @return result of insert run
     * @throws SQLException if insert run fails
     */
    private static long insertRun(
            Connection connection,
            long datasetId,
            ResolvedDownload download) throws SQLException {
        var sql
                = """
                INSERT INTO core.ingestion_run
                    (dataset_id, status, source_page_url)
                VALUES (?, 'STARTED', ?)
                """;
        return JdbcQueries.insertReturningKey(connection, sql, statement -> {
            statement.setLong(1, datasetId);
            statement.setString(2, download.requestedUri().toString());
        }, "ingestion run");
    }

    /**
     * Insert source file.
     *
     * @param connection input connection
     * @param ingestionRunId requested ingestion run id
     * @param download input download
     * @return result of insert source file
     * @throws SQLException if insert source file fails
     * @throws IOException if insert source file fails
     */
    private static long insertSourceFile(
            Connection connection,
            long ingestionRunId,
            ResolvedDownload download)
            throws SQLException, IOException {
        var sql
                = """
                INSERT INTO core.source_file
                    (ingestion_run_id, source_uri, original_file_name,
                     content_type, size_bytes, sha256, downloaded_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        var sha256 = FileOperations.sha256(download.localFile());
        return JdbcQueries.insertReturningKey(connection, sql, statement -> {
            statement.setLong(1, ingestionRunId);
            statement.setString(2, download.resolvedUri().toString());
            statement.setString(3, localFileName(download.localFile()));
            statement.setString(4, download.contentType().orElse(null));
            statement.setLong(5, download.byteCount());
            statement.setString(6, sha256);
            statement.setObject(
                    7,
                    LocalDateTime.ofInstant(download.completedAtUtc(), ZoneOffset.UTC));
        }, "source file");
    }

    /**
     * Local file name.
     *
     * @param localFile target local file
     * @return result of local file name
     */
    private static String localFileName(Path localFile) {
        var fileName = Objects.requireNonNull(localFile, "localFile").getFileName();
        if (fileName == null) {
            throw new IllegalArgumentException("Path must include a file name: " + localFile);
        }
        return fileName.toString();
    }

    /**
     * Returns find period id.
     *
     * @param connection input connection
     * @param period input period
     * @return result of find period id
     * @throws SQLException if find period id fails
     */
    private static Long findPeriodId(
            Connection connection,
            OfgemPriceCapPeriod period) throws SQLException {
        var sql
                = """
                SELECT price_cap_period_id
                FROM ofgem.price_cap_period
                WHERE effective_from = ?
                  AND effective_to = ?
                """;
        return JdbcQueries.query(connection, sql, statement -> {
            statement.setDate(1, Date.valueOf(period.effectiveFrom()));
            statement.setDate(2, Date.valueOf(period.effectiveTo()));
        }, results -> {
            return results.next() ? results.getLong(1) : null;
        });
    }

    /**
     * Insert period.
     *
     * @param connection input connection
     * @param period input period
     * @param sourceFileId target source file id
     * @return result of insert period
     * @throws SQLException if insert period fails
     */
    private static long insertPeriod(
            Connection connection,
            OfgemPriceCapPeriod period,
            long sourceFileId) throws SQLException {
        var sql 
                = """
                INSERT INTO ofgem.price_cap_period
                    (period_name, effective_from, effective_to,
                     source_column_reference, source_file_id, is_current)
                VALUES (?, ?, ?, ?, ?, 1)
                """;
        return JdbcQueries.insertReturningKey(connection, sql, statement -> {
            setPeriod(statement, period, sourceFileId);
        }, "price-cap period");
    }

    /**
     * Updates period.
     *
     * @param connection input connection
     * @param periodId requested period id
     * @param period input period
     * @param sourceFileId target source file id
     * @throws SQLException if update period fails
     */
    private static void updatePeriod(
            Connection connection,
            long periodId,
            OfgemPriceCapPeriod period,
            long sourceFileId) throws SQLException {
        var sql 
                = """
                UPDATE ofgem.price_cap_period
                   SET period_name = ?, effective_from = ?, effective_to = ?,
                       source_column_reference = ?, source_file_id = ?,
                       is_current = 1, updated_at = SYSUTCDATETIME()
                 WHERE price_cap_period_id = ?
                """;
        JdbcQueries.update(connection, sql, statement -> {
            setPeriod(statement, period, sourceFileId);
            statement.setLong(6, periodId);
        });
    }

    /**
     * Updates period.
     *
     * @param statement input statement
     * @param period input period
     * @param sourceFileId target source file id
     * @throws SQLException if set period fails
     */
    private static void setPeriod(
            PreparedStatement statement,
            OfgemPriceCapPeriod period,
            long sourceFileId) throws SQLException {
        statement.setString(1, period.periodName());
        statement.setDate(2, Date.valueOf(period.effectiveFrom()));
        statement.setDate(3, Date.valueOf(period.effectiveTo()));
        if (period.sourceColumnReference() == null) {
            statement.setNull(4, Types.INTEGER);
        } else {
            statement.setInt(4, period.sourceColumnReference());
        }
        statement.setLong(5, sourceFileId);
    }

    /**
     * Clear current flag.
     *
     * @param connection input connection
     * @throws SQLException if clear current flag fails
     */
    private static void clearCurrentFlag(Connection connection) throws SQLException {
        var sql
                = """
                UPDATE ofgem.price_cap_period
                   SET is_current = 0,
                       updated_at = SYSUTCDATETIME()
                 WHERE is_current = 1
                """;
        JdbcQueries.update(connection, sql);
    }

    /**
     * Delete levels.
     *
     * @param connection input connection
     * @param periodId requested period id
     * @throws SQLException if delete levels fails
     */
    private static void deleteLevels(
            Connection connection,
            long periodId) throws SQLException {
        var sql 
                = """
                DELETE FROM ofgem.price_cap_level
                WHERE price_cap_period_id = ?
                """;
        JdbcQueries.update(connection, sql, statement -> {
            statement.setLong(1, periodId);
        });
    }

    /**
     * Insert levels.
     *
     * @param connection input connection
     * @param periodId requested period id
     * @param ingestionRunId requested ingestion run id
     * @param levels input levels
     * @return result of insert levels
     * @throws SQLException if insert levels fails
     */
    private static int insertLevels(
            Connection connection,
            long periodId,
            long ingestionRunId,
            List<OfgemPriceCapLevel> levels) throws SQLException {
        var sql 
                = """
                INSERT INTO ofgem.price_cap_level
                    (price_cap_period_id, region_code, payment_method_code,
                     tariff_type_code, consumption_basis_code, amount_gbp,
                     vat_included, source_sheet, source_cell, ingestion_run_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        return JdbcBatchExecutor.execute(
                connection,
                sql,
                levels,
                LEVEL_BATCH_SIZE,
                (statement, level) -> {
                    statement.setLong(1, periodId);
                    statement.setString(2, level.regionCode());
                    statement.setString(3, level.paymentMethodCode());
                    statement.setString(4, level.tariffTypeCode());
                    statement.setString(5, level.consumptionBasisCode());
                    statement.setBigDecimal(6, level.amountGbp());
                    statement.setBoolean(7, level.vatIncluded());
                    statement.setString(8, level.sourceSheet());
                    statement.setString(9, level.sourceCell());
                    statement.setLong(10, ingestionRunId);
                });
    }

    /**
     * Complete run.
     *
     * @param connection input connection
     * @param ingestionRunId requested ingestion run id
     * @param extracted input extracted
     * @param loaded input loaded
     * @throws SQLException if complete run fails
     */
    private static void completeRun(
            Connection connection,
            long ingestionRunId,
            int extracted,
            int loaded) throws SQLException {
        var sql 
                = """
                UPDATE core.ingestion_run
                   SET status = 'SUCCEEDED', finished_at = SYSUTCDATETIME(),
                       rows_extracted = ?, rows_loaded = ?, rows_rejected = 0,
                       status_message = ?
                 WHERE ingestion_run_id = ?
                """;
        JdbcQueries.update(connection, sql, statement -> {
            statement.setInt(1, extracted);
            statement.setInt(2, loaded);
            statement.setString(3, "Ofgem price-cap workbook imported successfully");
            statement.setLong(4, ingestionRunId);
        });
    }


}
