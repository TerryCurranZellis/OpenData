/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.example.load;

import com.towermarsh.opendata.database.DatabaseResourceManager;
import com.towermarsh.opendata.database.JdbcBatchExecutor;
import com.towermarsh.opendata.database.JdbcTransactionTemplate;
import com.towermarsh.opendata.plugin.example.transform.ExampleRecord;
import com.towermarsh.opendata.foundation.UnicodeText;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Demonstrates a provider-owned SQL batch inside the shared transaction boundary.
 *
 * @since 2.0.0
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public final class ExampleLoader {

    /** Maximum records per batch. */
    private static final int BATCH_SIZE = 500;

    /** Illustrative provider insert SQL. */
    private static final String INSERT_SQL = """
            INSERT INTO example.ExampleData
                (SourceRow, Value, LastRunId)
            VALUES (?, ?, ?)
            """;

    /** Shared JDBC transaction lifecycle. */
    private final JdbcTransactionTemplate transactions;

    /**
     * Creates the example loader.
     *
     * @param database database resource manager
     * @since 2.0.0
     */
    public ExampleLoader(DatabaseResourceManager database) {
        transactions = new JdbcTransactionTemplate(
                Objects.requireNonNull(database, "database"));
    }

    /**
     * Inserts transformed example records.
     *
     * <p>Replace the example table and choose the provider's real idempotency
     * strategy before using this template in write mode.
     *
     * @param records records to load
     * @param runId plugin run identifier
     * @return load counts
     * @since 2.0.0
     */
    public ExampleLoadResult load(
            List<ExampleRecord> records,
            UUID runId) {
        Objects.requireNonNull(records, "records");
        Objects.requireNonNull(runId, "runId");

        // Illustrative schema: Value is NVARCHAR(200). Match this to the actual DDL.
        records.forEach(record -> UnicodeText.requireUtf16Capacity(record.value(), 200, "Value"));
        return transactions.execute(
                "Unable to persist example records",
                connection -> {
                    int inserted = JdbcBatchExecutor.execute(
                            connection,
                            INSERT_SQL,
                            records,
                            BATCH_SIZE,
                            (statement, record) -> {
                                statement.setLong(1, record.sourceRow());
                                statement.setNString(2, record.value());
                                statement.setObject(3, runId);
                            });
                    return new ExampleLoadResult(inserted, 0, 0);
                });
    }
}
