/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Application-level settings loaded before plugin execution.
 *
 * @param database database connection and pool settings
 * @param execution plugin execution settings
 * @param logging logging settings
 *
 * @author Terry Curran
 * @since 4.0.0
 * @version 4.6.0
 */
public record ApplicationRuntimeConfiguration(
        DatabasePoolConfiguration database,
        ExecutionConfiguration execution,
        LoggingConfiguration logging) {

    /** Fallback maximum number of concurrently executing plugins. */
    private static final int DEFAULT_MAX_PARALLEL_PLUGINS = 4;
    /** Fallback shutdown timeout, in seconds. */
    private static final int DEFAULT_SHUTDOWN_TIMEOUT_SECONDS = 30;
    /** Fallback log directory relative to the working directory. */
    private static final String DEFAULT_LOG_DIRECTORY = "logs";
    /** Fallback log file rotation size, in bytes. */
    private static final int DEFAULT_LOG_FILE_LIMIT_BYTES = 10_485_760;
    /** Fallback number of log files retained by the file handler. */
    private static final int DEFAULT_LOG_FILE_COUNT = 10;
    /** Fallback policy for appending to an existing log file. */
    private static final boolean DEFAULT_LOG_APPEND = true;

    /**
     * Validates and normalises record components.
     */
    public ApplicationRuntimeConfiguration {
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(execution, "execution");
        Objects.requireNonNull(logging, "logging");
    }

    /**
     * Loads packaged runtime configuration and overlays caller-supplied values.
     *
     * @param overrides application-level override values without the
     * `application.` prefix
     * @return resolved runtime configuration
     */
    public static ApplicationRuntimeConfiguration load(Map<String, String> overrides) {
        return load(new ClasspathConfigurationPropertiesSource(), overrides);
    }

    /**
     * Loads runtime configuration from one property source and overlays any
     * caller-supplied application values.
     *
     * @param source configuration property source
     * @param overrides application-level override values without the
     * {@code application.} prefix
     * @return resolved runtime configuration
     */
    public static ApplicationRuntimeConfiguration load(
            ConfigurationPropertiesSource source,
            Map<String, String> overrides) {
        var values = defaultPropertyValues();
        values.putAll(Objects.requireNonNull(source, "source").loadApplicationProperties());
        values.putAll(Objects.requireNonNull(overrides, "overrides"));
        var properties = new ApplicationPropertyValues(values);
        var database = new DatabasePoolConfiguration(
                properties.text("database.driver-class", DatabasePoolConfiguration.DEFAULT_DRIVER_CLASS),
                properties.requiredText("database.url"),
                properties.requiredText("database.user"),
                new AesConfigurationPasswordCipher().decrypt(properties.text("database.password", "")),
                properties.text("database.pool.name", DatabasePoolConfiguration.DEFAULT_POOL_NAME),
                properties.integer("database.pool.max-total", DatabasePoolConfiguration.DEFAULT_MAX_TOTAL),
                properties.integer("database.pool.max-idle", DatabasePoolConfiguration.DEFAULT_MAX_IDLE),
                properties.integer("database.pool.min-idle", DatabasePoolConfiguration.DEFAULT_MIN_IDLE),
                Duration.ofSeconds(properties.integer("database.pool.max-wait-seconds",
                        DatabasePoolConfiguration.DEFAULT_MAX_WAIT_SECONDS)),
                properties.text("database.pool.validation-query", DatabasePoolConfiguration.DEFAULT_VALIDATION_QUERY));
        var execution = new ExecutionConfiguration(
                properties.integer("execution.max-parallel-plugins", DEFAULT_MAX_PARALLEL_PLUGINS),
                Duration.ofSeconds(properties.integer("execution.shutdown-timeout-seconds", DEFAULT_SHUTDOWN_TIMEOUT_SECONDS)));
        var logging = new LoggingConfiguration(
                Path.of(properties.text("logging.directory", DEFAULT_LOG_DIRECTORY)),
                properties.integer("logging.file-limit-bytes", DEFAULT_LOG_FILE_LIMIT_BYTES),
                properties.integer("logging.file-count", DEFAULT_LOG_FILE_COUNT),
                properties.bool("logging.append", DEFAULT_LOG_APPEND));
        return new ApplicationRuntimeConfiguration(database, execution, logging);
    }

    /**
     * Returns built-in runtime defaults used when the bootstrap file only holds
     * database access details.
     *
     * @return default runtime properties
     */
    public static Map<String, String> defaultPropertyValues() {
        var result = new LinkedHashMap<String, String>();
        result.put("database.driver-class", DatabasePoolConfiguration.DEFAULT_DRIVER_CLASS);
        result.put("database.pool.name", DatabasePoolConfiguration.DEFAULT_POOL_NAME);
        result.put("database.pool.max-total", Integer.toString(DatabasePoolConfiguration.DEFAULT_MAX_TOTAL));
        result.put("database.pool.max-idle", Integer.toString(DatabasePoolConfiguration.DEFAULT_MAX_IDLE));
        result.put("database.pool.min-idle", Integer.toString(DatabasePoolConfiguration.DEFAULT_MIN_IDLE));
        result.put("database.pool.max-wait-seconds", Integer.toString(DatabasePoolConfiguration.DEFAULT_MAX_WAIT_SECONDS));
        result.put("database.pool.validation-query", DatabasePoolConfiguration.DEFAULT_VALIDATION_QUERY);
        result.put("execution.max-parallel-plugins", Integer.toString(DEFAULT_MAX_PARALLEL_PLUGINS));
        result.put("execution.shutdown-timeout-seconds", Integer.toString(DEFAULT_SHUTDOWN_TIMEOUT_SECONDS));
        result.put("logging.directory", DEFAULT_LOG_DIRECTORY);
        result.put("logging.file-limit-bytes", Integer.toString(DEFAULT_LOG_FILE_LIMIT_BYTES));
        result.put("logging.file-count", Integer.toString(DEFAULT_LOG_FILE_COUNT));
        result.put("logging.append", Boolean.toString(DEFAULT_LOG_APPEND));
        return result;
    }

}
