/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.common.database.jdbc;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Defines record-specific existence, insert, and update operations.
 *
 * @param <T> record type
 * @param <C> operation context type, such as a plugin run identifier
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.4.0
 */
public interface JdbcUpsertAdapter<T, C> {

    /**
     * Tests whether the record already exists.
     *
     * @param connection open transaction connection
     * @param record record to test
     * @param context operation context
     * @return true when an existing row is present
     * @throws SQLException when the query fails
     */
    boolean exists(final Connection connection, final T record, final C context) throws SQLException;

    /**
     * Inserts one record.
     *
     * @param connection open transaction connection
     * @param record record to insert
     * @param context operation context
     * @throws SQLException when insertion fails
     */
    void insert(final Connection connection, final T record, final C context) throws SQLException;

    /**
     * Updates one record.
     *
     * @param connection open transaction connection
     * @param record record to update
     * @param context operation context
     * @throws SQLException when updating fails
     */
    void update(final Connection connection, final T record, final C context) throws SQLException;
}
