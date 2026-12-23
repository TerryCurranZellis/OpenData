/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import com.towermarsh.opendata.foundation.DataValues;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Shared JDBC existence-query, insert and update control flow.
 *
 * <p>
 * Subclasses provide only their SQL text and record-specific parameter
 * bindings. Connection, statement, existence-query, insert, and update control
 * flow is implemented once here.
 *
 * @param <T> record type
 * @param <C> operation context type
 *
 * @author Terry Curran
 * @version 4.6.0
 * @since 4.5.0
 */
public abstract class AbstractJdbcUpsertAdapter<T, C>
        implements JdbcUpsertAdapter<T, C> {

    /** Parameterized query used to determine whether the record already exists. */
    private final String existsSql;
    /** Parameterized statement used to insert a new record. */
    private final String insertSql;
    /** Parameterized statement used to update an existing record. */
    private final String updateSql;

    /**
     * Creates an adapter using the supplied SQL statements.
     *
     * @param existsSql row-existence query
     * @param insertSql row insertion statement
     * @param updateSql row update statement
     * @since 2.0.0
     */
    protected AbstractJdbcUpsertAdapter(
            String existsSql,
            String insertSql,
            String updateSql) {
        this.existsSql = DataValues.requireText(existsSql, "existsSql");
        this.insertSql = DataValues.requireText(insertSql, "insertSql");
        this.updateSql = DataValues.requireText(updateSql, "updateSql");
    }

    /**
     * {@inheritDoc}
     *
     * @since 2.0.0
     */
    @Override
    public final boolean exists(
            Connection connection,
            T record,
            C context) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(context, "context");
        return JdbcQueries.query(connection, existsSql,
                statement -> bindKey(statement, record, 1), java.sql.ResultSet::next);
    }

    /**
     * {@inheritDoc}
     *
     * @since 2.0.0
     */
    @Override
    public final void insert(
            Connection connection,
            T record,
            C context) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(context, "context");
        JdbcQueries.update(connection, insertSql, statement -> bindInsert(statement, record, context));
    }

    /**
     * {@inheritDoc}
     *
     * @since 2.0.0
     */
    @Override
    public final void update(
            Connection connection,
            T record,
            C context) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(context, "context");
        JdbcQueries.update(connection, updateSql, statement -> bindUpdate(statement, record, context));
    }

    /**
     * Binds the natural key beginning at the supplied parameter index.
     *
     * @param statement prepared statement
     * @param record record whose key is bound
     * @param index first parameter index
     * @return next unused parameter index
     * @throws SQLException when binding fails
     * @since 2.0.0
     */
    protected abstract int bindKey(
            PreparedStatement statement,
            T record,
            int index) throws SQLException;

    /**
     * Binds one insert operation.
     *
     * @param statement prepared insert statement
     * @param record record to insert
     * @param context operation context
     * @throws SQLException when binding fails
     * @since 2.0.0
     */
    protected abstract void bindInsert(
            PreparedStatement statement,
            T record,
            C context) throws SQLException;

    /**
     * Binds one update operation.
     *
     * @param statement prepared update statement
     * @param record record to update
     * @param context plugin execution identifier
     * @throws SQLException when binding fails
     * @since 2.0.0
     */
    protected abstract void bindUpdate(
            PreparedStatement statement,
            T record,
            C context) throws SQLException;
}
