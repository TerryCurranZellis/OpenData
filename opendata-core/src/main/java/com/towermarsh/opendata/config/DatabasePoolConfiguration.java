/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.time.Duration;
import java.util.Objects;

/**
 * SQL Server and Apache DBCP pool settings.
 *
 * @param driverClass JDBC driver class name
 * @param jdbcUrl JDBC connection URL
 * @param user database login name
 * @param password database password or blank when supplied externally later
 * @param poolName Apache DBCP pool registration name
 * @param maxTotal maximum number of pooled connections
 * @param maxIdle maximum number of idle pooled connections
 * @param minIdle minimum number of idle pooled connections
 * @param maxWait maximum time to wait for a pooled connection
 * @param validationQuery SQL query used to validate pooled connections
 *
 * @author Terry Curran
 * @since 2.1.0
 * @version 4.6.0
 */
public record DatabasePoolConfiguration(
        String driverClass,
        String jdbcUrl,
        String user,
        String password,
        String poolName,
        int maxTotal,
        int maxIdle,
        int minIdle,
        Duration maxWait,
        String validationQuery) {

    /**
     * Default SQL Server JDBC driver class name.
     */
    static final String DEFAULT_DRIVER_CLASS = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    /**
     * Default pool name derived from the shared application identity.
     */
    static final String DEFAULT_POOL_NAME = ApplicationIdentity.current().productName();
    /**
     * Default maximum number of pooled connections.
     */
    static final int DEFAULT_MAX_TOTAL = 8;
    /**
     * Default maximum number of idle connections.
     */
    static final int DEFAULT_MAX_IDLE = 8;
    /**
     * Default minimum number of idle connections.
     */
    static final int DEFAULT_MIN_IDLE = 1;
    /**
     * Default connection acquisition wait limit, in seconds.
     */
    static final int DEFAULT_MAX_WAIT_SECONDS = 30;
    /**
     * Lightweight SQL query used to validate pooled connections.
     */
    static final String DEFAULT_VALIDATION_QUERY = "SELECT 1";

    /**
     * Validates and normalises record components.
     */
    public DatabasePoolConfiguration {
        driverClass = ConfigurationValidation.requireText(driverClass, "driverClass");
        jdbcUrl = ConfigurationValidation.requireText(jdbcUrl, "jdbcUrl");
        user = ConfigurationValidation.requireText(user, "user");
        Objects.requireNonNull(password, "password");
        poolName = ConfigurationValidation.requireText(poolName, "poolName");
        Objects.requireNonNull(maxWait, "maxWait");
        validationQuery = ConfigurationValidation.requireText(validationQuery, "validationQuery");
        if (maxTotal < 1 || maxIdle < 0 || minIdle < 0 || maxIdle > maxTotal || minIdle > maxIdle) {
            throw new ConfigurationException("Invalid database pool size configuration.");
        }
        if (maxWait.isNegative() || maxWait.isZero()) {
            throw new ConfigurationException("database.pool.max-wait-seconds must be positive.");
        }
    }

    /**
     * Provides a diagnostic representation without JDBC URLs or credentials.
     *
     * @return redacted pool summary
     */
    @Override
    public String toString() {
        return "DatabasePoolConfiguration[protected]";
    }

}
