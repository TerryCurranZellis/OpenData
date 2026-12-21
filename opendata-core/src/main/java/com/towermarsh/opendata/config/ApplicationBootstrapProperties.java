/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Minimal bootstrap properties required before database-backed configuration
 * can be loaded.
 *
 * @param applicationVersion configured application version string
 * @param databaseUrl SQL Server JDBC URL
 * @param databaseUser SQL Server login name
 * @param databasePassword SQL Server password in plain text after decryption
 * @param useDatabaseProperties whether runtime properties are loaded from the
 * database
 *
 * @author Terry Curran
 * @since 2.1.0
 * @version 4.5.0
 */
public record ApplicationBootstrapProperties(
        String applicationVersion,
        String databaseUrl,
        String databaseUser,
        String databasePassword,
        boolean useDatabaseProperties) {

    /**
     * Validates and normalises record components.
     *
     * @param applicationVersion configured application version string
     * @param databaseUrl SQL Server JDBC URL
     * @param databaseUser SQL Server login name
     * @param databasePassword SQL Server password in plain text after
     * decryption
     * @param useDatabaseProperties whether runtime properties are loaded from
     * the database
     */
    public ApplicationBootstrapProperties {
        applicationVersion = ConfigurationValidation.requireText(applicationVersion, "applicationVersion");
        databaseUrl = ConfigurationValidation.requireText(databaseUrl, "databaseUrl");
        databaseUser = ConfigurationValidation.requireText(databaseUser, "databaseUser");
        Objects.requireNonNull(databasePassword, "databasePassword");
    }

    /**
     * Builds the database pool configuration used to reach the configuration
     * store itself.
     *
     * @return bootstrap SQL Server pool configuration
     */
    public DatabasePoolConfiguration toDatabasePoolConfiguration() {
        return new DatabasePoolConfiguration(
                DatabasePoolConfiguration.DEFAULT_DRIVER_CLASS,
                databaseUrl,
                databaseUser,
                databasePassword,
                DatabasePoolConfiguration.DEFAULT_POOL_NAME,
                DatabasePoolConfiguration.DEFAULT_MAX_TOTAL,
                DatabasePoolConfiguration.DEFAULT_MAX_IDLE,
                DatabasePoolConfiguration.DEFAULT_MIN_IDLE,
                java.time.Duration.ofSeconds(DatabasePoolConfiguration.DEFAULT_MAX_WAIT_SECONDS),
                DatabasePoolConfiguration.DEFAULT_VALIDATION_QUERY);
    }

    /**
     * Serialises the bootstrap properties back to file format.
     *
     * @param encryptedPassword encrypted password text to persist
     * @return ordered file values
     */
    public Map<String, String> toFileValues(String encryptedPassword) {
        var values = new LinkedHashMap<String, String>();
        values.put("application.version", applicationVersion);
        values.put("application.use-database-properties", Boolean.toString(useDatabaseProperties));
        values.put("database.url", databaseUrl);
        values.put("database.user", databaseUser);
        values.put("database.password", encryptedPassword);
        return values;
    }

    /**
     * Returns one updated instance with a new password.
     *
     * @param password resolved plain-text password
     * @return updated bootstrap properties
     */
    public ApplicationBootstrapProperties withDatabasePassword(String password) {
        return new ApplicationBootstrapProperties(
                applicationVersion,
                databaseUrl,
                databaseUser,
                Objects.requireNonNull(password, "password"),
                useDatabaseProperties);
    }

    /**
     * Returns one updated instance with a new database-backed flag.
     *
     * @param enabled flag value
     * @return updated bootstrap properties
     */
    public ApplicationBootstrapProperties withUseDatabaseProperties(boolean enabled) {
        return new ApplicationBootstrapProperties(
                applicationVersion,
                databaseUrl,
                databaseUser,
                databasePassword,
                enabled);
    }

    /**
     * Returns one updated instance with merged plain-text values.
     *
     * @param values bootstrap override values
     * @return merged bootstrap properties
     */
    public ApplicationBootstrapProperties merge(Map<String, String> values) {
        var properties = new ApplicationPropertyValues(values);
        return new ApplicationBootstrapProperties(
                properties.text("version", applicationVersion),
                properties.text("database.url", databaseUrl),
                properties.text("database.user", databaseUser),
                properties.text("database.password", databasePassword),
                properties.bool("use-database-properties", useDatabaseProperties));
    }

    /**
     * Provides a diagnostic representation without connection details or
     * credentials.
     *
     * @return redacted bootstrap summary
     */
    @Override
    public String toString() {
        return "ApplicationBootstrapProperties[protected]";
    }

}
