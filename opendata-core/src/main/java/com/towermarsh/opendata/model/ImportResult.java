/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.model;

/**
 * Immutable outcome of an import operation.
 *
 * @param datasetId dataset identifier
 * @param recordsProcessed number imported
 * @param recordsFailed number rejected
 * @param successful whether import completed
 * @author Terry Curran
 * @version 4.6.0
 */
public record ImportResult(
        String datasetId,
        long recordsProcessed,
        long recordsFailed,
        boolean successful) {

    /**
     * Returns the identifier of the imported dataset.
     *
     * @return dataset identifier, for legacy JavaBeans callers
     */
    public String getDatasetId() {
        return datasetId;
    }

    /**
     * Returns the number of records processed.
     *
     * @return processed count, for legacy JavaBeans callers
     */
    public long getRecordsProcessed() {
        return recordsProcessed;
    }

    /**
     * Returns the number of records that failed processing.
     *
     * @return failed count, for legacy JavaBeans callers
     */
    public long getRecordsFailed() {
        return recordsFailed;
    }

    /**
     * Indicates whether the import succeeded.
     *
     * @return success flag, for legacy JavaBeans callers
     */
    public boolean isSuccessful() {
        return successful;
    }
}
