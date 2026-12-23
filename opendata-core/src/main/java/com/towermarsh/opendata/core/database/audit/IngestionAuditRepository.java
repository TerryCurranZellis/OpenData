/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database.audit;

import java.net.URI;
import java.sql.SQLException;

/**
 * Persists the shared ingestion audit trail.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public interface IngestionAuditRepository {

    /**
     * Opens an ingestion run in the audit store.
     *
     * @param datasetCode identifier of the ingested dataset
     * @param sourcePageUri source discovery page URI
     * @param applicationVersion version of the application performing ingestion
     * @return generated ingestion run identifier
     * @throws SQLException if the operation fails
     */
    long startRun(String datasetCode, URI sourcePageUri, String applicationVersion)
            throws SQLException;

    /**
     * Registers a source file against an existing ingestion run.
     *
     * @param ingestionRunId identifier of the owning ingestion run
     * @param metadata source file metadata
     * @return generated source file identifier
     * @throws SQLException if the operation fails
     */
    long registerSourceFile(long ingestionRunId, SourceFileMetadata metadata)
            throws SQLException;

    /**
     * Records the final status and metrics of an ingestion run.
     *
     * @param ingestionRunId identifier of the run to complete
     * @param completion completion status and metrics
     * @throws SQLException if the operation fails
     */
    void completeRun(long ingestionRunId, IngestionRunCompletion completion)
            throws SQLException;

    /**
     * Records an ingestion error with its available source context.
     *
     * @param ingestionRunId identifier of the owning ingestion run
     * @param sourceFileId associated source file identifier, if available
     * @param sourceRowNumber associated source row number, if available
     * @param stage processing stage where the error occurred
     * @param errorCode machine-readable error code
     * @param message diagnostic message
     * @param rawPayload original source payload associated with the error
     * @throws SQLException if the operation fails
     */
    void recordError(
            long ingestionRunId,
            Long sourceFileId,
            Long sourceRowNumber,
            String stage,
            String errorCode,
            String message,
            String rawPayload) throws SQLException;
}
