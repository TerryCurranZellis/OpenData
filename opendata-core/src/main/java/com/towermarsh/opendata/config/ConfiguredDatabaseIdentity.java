/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.microsoft.sqlserver.jdbc.SQLServerDriver;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.TextEncoding;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Non-secret database identity derived from the writable bootstrap file. This
 * describes the configured target, not a verified server connection.
 *
 * @param vendor database product family
 * @param name configured database name
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public record ConfiguredDatabaseIdentity(
        String vendor, 
        String name) {

    /**
     * Display value when database configuration has not been completed.
     */
    private static final String NOT_CONFIGURED = "Not configured";
    /**
     * Display value when a configured value cannot be determined safely.
     */
    private static final String UNAVAILABLE = "Unavailable";
    /**
     * SQL Server database product family.
     */
    private static final String SQL_SERVER = "Microsoft SQL Server";
    /**
     * SQL Server JDBC URL prefix.
     */
    private static final String SQL_SERVER_PREFIX = "jdbc:sqlserver://";

    /**
     * Reads the database identity from the default deployment bootstrap file.
     *
     * @return the configured database identity, or a safe display fallback
     */
    public static ConfiguredDatabaseIdentity current() {
        return fromBootstrapFile(ApplicationBootstrapPropertiesLoader.DEFAULT_FILE);
    }

    /**
     * Reads the database identity using the shared UTF-8 configuration parser.
     * No password decryption, database access or configuration writes occur.
     * Packaged first-run defaults are deliberately not reported as configured.
     *
     * @param file writable bootstrap file
     * @return database identity or a safe display fallback
     */
    static ConfiguredDatabaseIdentity fromBootstrapFile(Path file) {
        try {
            if (Files.notExists(file)) {
                return new ConfiguredDatabaseIdentity(NOT_CONFIGURED, NOT_CONFIGURED);
            }
            try (var input = Files.newInputStream(file); var reader = TextEncoding.utf8Reader(input)) {
                var values = ConfigurationPropertyReader.read(reader);
                if (Boolean.parseBoolean(values.getOrDefault("init", "false"))) {
                    return new ConfiguredDatabaseIdentity(NOT_CONFIGURED, NOT_CONFIGURED);
                }
                return fromJdbcUrl(values.get("database.url"));
            }
        } catch (IOException | ConfigurationException | IllegalArgumentException | SecurityException exception) {
            return new ConfiguredDatabaseIdentity(UNAVAILABLE, UNAVAILABLE);
        }
    }

    /**
     * Extracts only the product family and database name using the existing SQL
     * Server driver's URL parser, without opening a connection.
     *
     * @param jdbcUrl configured JDBC connection URL
     * @return database identity, excluding URL, host and credentials
     */
    static ConfiguredDatabaseIdentity fromJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return new ConfiguredDatabaseIdentity(NOT_CONFIGURED, NOT_CONFIGURED);
        }
        if (!jdbcUrl.regionMatches(true, 0, SQL_SERVER_PREFIX, 0, SQL_SERVER_PREFIX.length())) {
            return new ConfiguredDatabaseIdentity("Unknown", UNAVAILABLE);
        }
        try {
            var driver = new SQLServerDriver();
            for (var property : driver.getPropertyInfo(jdbcUrl, new Properties())) {
                if ("databaseName".equalsIgnoreCase(property.name)
                        && property.value != null && !property.value.isBlank()) {
                    return new ConfiguredDatabaseIdentity(SQL_SERVER, property.value);
                }
            }
            return new ConfiguredDatabaseIdentity(SQL_SERVER, "Server default (not specified)");
        } catch (SQLException | IllegalArgumentException exception) {
            return new ConfiguredDatabaseIdentity(SQL_SERVER, UNAVAILABLE);
        }
    }
}
