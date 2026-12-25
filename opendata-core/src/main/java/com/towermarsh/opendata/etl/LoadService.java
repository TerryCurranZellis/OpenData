/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.etl;

import com.towermarsh.opendata.core.database.DatabaseRepository;
import com.towermarsh.opendata.exception.ImportException;
import com.towermarsh.opendata.model.ImportResult;
import java.util.List;
import java.util.Objects;

/**
 * Loads records through a type-safe repository without redundant adapters.
 *
 * @param <T> persisted record type
 * @author Terry Curran
 * @version 4.6.0
 */
public final class LoadService<T> {

    /**
     * Typed repository responsible for persisting records.
     */
    private final DatabaseRepository<T> repository;

    /**
     * Creates a load service.
     *
     * @param repository typed database repository
     */
    public LoadService(DatabaseRepository<T> repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /**
     * Loads records into a database table.
     *
     * @param datasetId dataset identifier
     * @param tableName destination table
     * @param records records to load
     * @return import result
     * @throws ImportException if loading fails
     */
    public ImportResult load(String datasetId, String tableName, List<? extends T> records)
            throws ImportException {
        Objects.requireNonNull(records, "records");
        var inserted = repository.insert(tableName, records);
        return new ImportResult(datasetId, inserted, records.size() - inserted, true);
    }
}
