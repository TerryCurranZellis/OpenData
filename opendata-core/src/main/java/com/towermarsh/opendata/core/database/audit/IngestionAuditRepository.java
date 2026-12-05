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
    long startRun(final String datasetCode, final URI sourcePageUri, final String applicationVersion)
            throws SQLException;

    /**
     *
     * @param ingestionRunId ingestionRunId
     * @param metadata metadata
     * @return the register source file result
     * @throws SQLException if the operation fails
     */
    long registerSourceFile(final long ingestionRunId, final SourceFileMetadata metadata)
            throws SQLException;

    /**
     *
     * @param ingestionRunId ingestionRunId
     * @param completion completion
     * @throws SQLException if the operation fails
     */
    void completeRun(final long ingestionRunId, final IngestionRunCompletion completion)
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
            final long ingestionRunId,
            final Long sourceFileId,
            final Long sourceRowNumber,
            final String stage,
            final String errorCode,
            final String message,
            final String rawPayload) throws SQLException;
}
