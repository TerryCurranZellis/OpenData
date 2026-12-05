/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.database;

import com.towermarsh.opendata.exception.ImportException;

import java.util.List;

/**
 * Defines database persistence operations.
 *
 * @param <T> record type handled by the repository
 * @author Terry Curran
 * @version 4.4.0
 */
public interface DatabaseRepository<T> {

    /**
     * Inserts records into a database table.
     *
     * @param tableName destination table
     * @param records records to insert
     * @return number of rows inserted
     *
     * @throws ImportException if insertion fails
     */
    long insert(
            final String tableName,
            final List<? extends T> records)
            throws ImportException;

    /**
     * Checks whether a table exists.
     *
     * @param tableName table name
     * @return true if table exists
     *
     * @throws ImportException if query fails
     */
    boolean tableExists(
            final String tableName)
            throws ImportException;
}
