/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Safe placeholder for provider-owned transactional persistence.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleRepository {

    /** Resource manager reserved for the future provider-owned transaction. */
    private final DatabaseResourceManager database;

    /**
     * Creates the safe placeholder for a future transactional repository.
     *
     * @param database execution-scoped resource manager
     */
    public ExampleRepository(
            DatabaseResourceManager database) {
        this.database = Objects.requireNonNull(
                database, "database");
    }

    /**
     * Rejects writes until a real transactional repository has been implemented.
     *
     * @param records input records
     * @param runId requested run id
     * @return persistence counts (not returned by this placeholder)
     * @throws UnsupportedOperationException until persistence is implemented
     */
    public SaveResult save(
            List<ExampleRecord> records,
            UUID runId) {
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(runId, "runId");

        // TODO Obtain a connection from database, use one bounded transaction,
        // parameterise data values, roll back on failure and return real counts.
        throw new UnsupportedOperationException(
                "Implement example database persistence");
    }

    /**
     * Counts returned by the future persistence implementation.
     *
     * @param inserted input inserted
     * @param updated input updated
     * @param skipped input skipped
     */
    public record SaveResult(
            long inserted,
            long updated,
            long skipped) {
    }
}
