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
 * @version 4.4.0
 */
public record ImportResult(
        String datasetId,
        long recordsProcessed,
        long recordsFailed,
        boolean successful) {

    /**
     * @return dataset identifier, for legacy JavaBeans callers
     */
    public String getDatasetId() {
        return datasetId;
    }

    /**
     * @return processed count, for legacy JavaBeans callers
     */
    public long getRecordsProcessed() {
        return recordsProcessed;
    }

    /**
     * @return failed count, for legacy JavaBeans callers
     */
    public long getRecordsFailed() {
        return recordsFailed;
    }

    /**
     * @return success flag, for legacy JavaBeans callers
     */
    public boolean isSuccessful() {
        return successful;
    }
}
