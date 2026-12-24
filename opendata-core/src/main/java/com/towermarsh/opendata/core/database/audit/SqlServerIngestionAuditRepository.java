/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database.audit;

import com.towermarsh.opendata.core.database.DatabaseConnectionManager;
import com.towermarsh.opendata.database.DatabaseException;
import com.towermarsh.opendata.database.JdbcQueries;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Objects;

/**
 * SQL Server implementation of the framework ingestion audit repository.
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.6.0
 */
public final class SqlServerIngestionAuditRepository
        implements IngestionAuditRepository {

    /**
     * insert data set details
     */
    private static final String START_RUN_SQL
            = """
            INSERT INTO core.ingestion_run
                (dataset_id, status, started_at, source_page_url,
                 host_name, application_version)
            SELECT dataset_id, 'STARTED', SYSUTCDATETIME(), ?, ?, ?
            FROM core.dataset
            WHERE dataset_code = ?
            """;

    /**
     * insert source file detail
     */
    private static final String SOURCE_FILE_SQL
            = """
            INSERT INTO core.source_file
                (ingestion_run_id, source_uri, original_file_name, content_type,
                 size_bytes, sha256, downloaded_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    /**
     * insert completion status
     */
    private static final String COMPLETE_RUN_SQL
            = """
            UPDATE core.ingestion_run
            SET status = ?,
                finished_at = ?,
                rows_extracted = ?,
                rows_loaded = ?,
                rows_rejected = ?,
                status_message = ?
            WHERE ingestion_run_id = ?
              AND status = 'STARTED'
            """;

    /**
     * insert error state
     */
    private static final String ERROR_SQL
            = """
            INSERT INTO core.ingestion_error
                (ingestion_run_id, source_file_id, source_row_number,
                 processing_stage, error_code, error_message, raw_payload)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    /**
     * fix null values
     *
     * @param statement statement
     * @param index index
     * @param value value
     * @throws DatabaseException if the operation fails
     */
    private static void setNullableLong(
            PreparedStatement statement,
            int index,
            Long value) throws DatabaseException {
        try {
            if (value == null) {
                statement.setNull(index, java.sql.Types.BIGINT);
            } else {
                statement.setLong(index, value);
            }
        } catch (SQLException ex) {
            throw new DatabaseException(ex.getMessage(), ex);
        }
    }

    /**
     * get name from url
     *
     * @return the host name result
     */
    private static String hostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException exception) {
            return "unknown";
        }
    }

    /**
     * Connection manager supplying connections for ingestion audit operations.
     */
    private final DatabaseConnectionManager connectionManager;

    /**
     * Instantiate
     *
     * @param connectionManager connection
     */
    public SqlServerIngestionAuditRepository(
            DatabaseConnectionManager connectionManager) {
        this.connectionManager = Objects.requireNonNull(
                connectionManager, "connectionManager");
    }

    /**
     * start run details
     *
     * @param datasetCode datasetCode
     * @param sourcePageUri sourcePageUri
     * @param applicationVersion applicationVersion
     * @return the start run result
     * @throws DatabaseException if the operation fails
     */
    @Override
    public long startRun(
            String datasetCode,
            URI sourcePageUri,
            String applicationVersion) throws DatabaseException {
        Objects.requireNonNull(datasetCode, "datasetCode");
        try (var connection = connectionManager.getConnection()) {
            return JdbcQueries.insertReturningKey(connection, START_RUN_SQL, statement -> {
                statement.setNString(1, sourcePageUri == null ? null
                        : UnicodeText.requireUtf16Capacity(sourcePageUri.toString(), 2048, "source page URI"));
                statement.setNString(2, UnicodeText.diagnosticPrefix(hostName(), 255));
                statement.setString(3, applicationVersion);
                statement.setString(4, datasetCode);
            }, "ingestion run", count -> {
                if (count != 1) {
                    throw new DatabaseException("Unknown dataset code: " + datasetCode);
                }
            });
        } catch (SQLException ex) {
            throw new DatabaseException(ex.getMessage(), ex);
        }
    }

    /**
     * register file details
     *
     * @param ingestionRunId ingestionRunId
     * @param metadata metadata
     * @return the register source file result
     * @throws DatabaseException if the operation fails
     */
    @Override
    public long registerSourceFile(
            long ingestionRunId,
            SourceFileMetadata metadata) throws DatabaseException {
        Objects.requireNonNull(metadata, "metadata");
        try (var connection = connectionManager.getConnection()) {
            return JdbcQueries.insertReturningKey(connection, SOURCE_FILE_SQL, statement -> {
                statement.setLong(1, ingestionRunId);
                statement.setNString(2, UnicodeText.requireUtf16Capacity(metadata.sourceUri().toString(), 2048, "source URI"));
                statement.setNString(3, UnicodeText.requireUtf16Capacity(metadata.fileName(), 512, "source file name"));
                statement.setNString(4, metadata.contentType() == null ? null
                        : UnicodeText.requireUtf16Capacity(metadata.contentType(), 255, "content type"));
                statement.setLong(5, metadata.sizeBytes());
                statement.setString(6, metadata.sha256());
                statement.setTimestamp(7, Timestamp.from(metadata.downloadedAt()));
            }, "source file");
        } catch (SQLException ex) {
            throw new DatabaseException(ex.getMessage(), ex);
        }
    }

    /**
     * final status
     *
     * @param ingestionRunId ingestionRunId
     * @param completion completion
     * @throws DatabaseException if the operation fails
     */
    @Override
    public void completeRun(
            long ingestionRunId,
            IngestionRunCompletion completion) throws DatabaseException {
        Objects.requireNonNull(completion, "completion");
        try (var connection = connectionManager.getConnection()) {
            var count = JdbcQueries.update(connection, COMPLETE_RUN_SQL, statement -> {
                statement.setString(1, completion.status().name());
                statement.setTimestamp(2, Timestamp.from(completion.finishedAt()));
                statement.setLong(3, completion.rowsExtracted());
                statement.setLong(4, completion.rowsLoaded());
                statement.setLong(5, completion.rowsRejected());
                statement.setNString(6, UnicodeText.diagnosticPrefix(completion.message(), 2000));
                statement.setLong(7, ingestionRunId);
            });
            if (count != 1) {
                throw new DatabaseException(
                        "Ingestion run is missing or is no longer STARTED: "
                        + ingestionRunId);
            }
        } catch (SQLException ex) {
            throw new DatabaseException(ex.getMessage(), ex);
        }
    }

    /**
     * record errors
     *
     * @param ingestionRunId ingestionRunId
     * @param sourceFileId sourceFileId
     * @param sourceRowNumber sourceRowNumber
     * @param stage stage
     * @param errorCode errorCode
     * @param message message
     * @param rawPayload rawPayload
     * @throws DatabaseException if the operation fails
     */
    @Override
    public void recordError(
            long ingestionRunId,
            Long sourceFileId,
            Long sourceRowNumber,
            String stage,
            String errorCode,
            String message,
            String rawPayload) throws DatabaseException {
        try (var connection = connectionManager.getConnection()) {
            JdbcQueries.update(connection, ERROR_SQL, statement -> {
                statement.setLong(1, ingestionRunId);
                setNullableLong(statement, 2, sourceFileId);
                setNullableLong(statement, 3, sourceRowNumber);
                statement.setString(4, stage);
                statement.setString(5, errorCode);
                statement.setNString(6, UnicodeText.diagnosticPrefix(message, 4000));
                statement.setNString(7, rawPayload == null ? null : UnicodeText.requireWellFormed(rawPayload, "raw payload"));
            });
        } catch (SQLException ex) {
            throw new DatabaseException(ex.getMessage(), ex);
        }
    }

}
