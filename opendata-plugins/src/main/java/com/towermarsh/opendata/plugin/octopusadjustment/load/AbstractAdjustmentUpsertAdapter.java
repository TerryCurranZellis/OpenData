/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.octopusadjustment.load;

import com.towermarsh.opendata.common.database.jdbc.JdbcUpsertAdapter;
import com.towermarsh.opendata.foundation.ValidationRules;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import java.util.UUID;

/**
 * Common JDBC control flow for adjustment electricity and gas upserts.
 *
 * @param <T> billing record type
 *
 * @author Terry Curran
 * @version 4.4.0
 * @since 3.1.0
 */
abstract class AbstractAdjustmentUpsertAdapter<T>
        implements JdbcUpsertAdapter<T, UUID> {

    private final String existsSql;
    private final String insertSql;
    private final String updateSql;

    /**
     * Creates a abstract adjustment upsert adapter instance.
     *
     * @param existsSql exists sql
     * @param insertSql insert sql
     * @param updateSql update sql
     */
    AbstractAdjustmentUpsertAdapter(
            final String existsSql,
            final String insertSql,
            final String updateSql) {
        this.existsSql = ValidationRules.requireText(existsSql, "existsSql");
        this.insertSql = ValidationRules.requireText(insertSql, "insertSql");
        this.updateSql = ValidationRules.requireText(updateSql, "updateSql");
    }

    /** {@inheritDoc} */
    @Override
    public final boolean exists(
            final Connection connection,
            final T record,
            final UUID runId) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(runId, "runId");
        try (var statement = connection.prepareStatement(existsSql)) {
            bindKey(statement, record, 1);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /** {@inheritDoc} */
    @Override
    public final void insert(
            final Connection connection,
            final T record,
            final UUID runId) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(runId, "runId");
        try (var statement = connection.prepareStatement(insertSql)) {
            bindInsert(statement, record, runId);
            statement.executeUpdate();
        }
    }

    /** {@inheritDoc} */
    @Override
    public final void update(
            final Connection connection,
            final T record,
            final UUID runId) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(runId, "runId");
        try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
            bindUpdate(statement, record, runId);
            statement.executeUpdate();
        }
    }

    /**
     * Bind key.
     *
     * @param statement statement
     * @param record record
     * @param index index
     * @return result of bind key
     * @throws SQLException if bind key fails
     */
    protected abstract int bindKey(
            final PreparedStatement statement,
            final T record,
            final int index) throws SQLException;

    /**
     * Bind insert.
     *
     * @param statement statement
     * @param record record
     * @param runId run id
     * @throws SQLException if bind insert fails
     */
    protected abstract void bindInsert(
            final PreparedStatement statement,
            final T record,
            final UUID runId) throws SQLException;

    /**
     * Bind update.
     *
     * @param statement statement
     * @param record record
     * @param runId run id
     * @throws SQLException if bind update fails
     */
    protected abstract void bindUpdate(
            final PreparedStatement statement,
            final T record,
            final UUID runId) throws SQLException;
}
