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
 * @version 4.4.0
 */
public interface IngestionAuditRepository {

    /**
     *
     * @param datasetCode datasetCode
     * @param sourcePageUri sourcePageUri
     * @param applicationVersion applicationVersion
     * @return the start run result
     * @throws SQLException if the operation fails
     */
    long startRun(String datasetCode, URI sourcePageUri, String applicationVersion)
            throws SQLException;

    /**
     *
     * @param ingestionRunId ingestionRunId
     * @param metadata metadata
     * @return the register source file result
     * @throws SQLException if the operation fails
     */
    long registerSourceFile(long ingestionRunId, SourceFileMetadata metadata)
            throws SQLException;

    /**
     *
     * @param ingestionRunId ingestionRunId
     * @param completion completion
     * @throws SQLException if the operation fails
     */
    void completeRun(long ingestionRunId, IngestionRunCompletion completion)
            throws SQLException;

    /**
     *
     * @param ingestionRunId ingestionRunId
     * @param sourceFileId sourceFileId
     * @param sourceRowNumber sourceRowNumber
     * @param stage stage
     * @param errorCode errorCode
     * @param message message
     * @param rawPayload rawPayload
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
