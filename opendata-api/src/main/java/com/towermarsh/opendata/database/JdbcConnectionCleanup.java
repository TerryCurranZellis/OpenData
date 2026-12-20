/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Removes connection-scoped state before a pooled JDBC connection is returned.
 *
 * @author Terry Curran
 * @since 2.0.0
 * @version 4.5.1
 */
@FunctionalInterface
public interface JdbcConnectionCleanup {

    /**
     * Performs connection cleanup after successful commit or rollback. Any
     * cleanup SQL transaction must be completed before returning.
     *
     * @param connection open connection
     * @throws SQLException when cleanup fails
     */
    void cleanup(Connection connection) throws SQLException;
}
