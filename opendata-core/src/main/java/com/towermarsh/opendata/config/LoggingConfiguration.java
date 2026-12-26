/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config;

import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.foundation.DataValues;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Shared java.util.logging rotating file settings, independent of the consuming
 * application's database and provider configuration.
 *
 * @param directory directory containing application log files
 * @param fileLimitBytes maximum size of each log file in bytes
 * @param fileCount number of rotating log files per process
 * @param append whether existing log files are appended to
 * @param filePrefix safe filename stem before the timestamp and rotation index
 * @author Terry Curran
 * @since 2.1.0
 * @version 4.6.0
 */
public record LoggingConfiguration(
        Path directory,
        int fileLimitBytes,
        int fileCount,
        boolean append,
        String filePrefix) {

    /** Default rotation limit, ten mebibytes. */
    private static final int DEFAULT_FILE_LIMIT_BYTES = 10_485_760;
    /** Default number of files in a rotation set. */
    private static final int DEFAULT_FILE_COUNT = 10;
    /** Default append policy. */
    private static final boolean DEFAULT_APPEND = true;

    /**
     * Creates settings using the owning OpenData identity as the filename stem.
     * Retains the original four-argument construction contract.
     *
     * @param directory log directory
     * @param fileLimitBytes rotation limit in bytes
     * @param fileCount number of files per rotation set
     * @param append append policy
     */
    public LoggingConfiguration(Path directory, int fileLimitBytes, int fileCount, boolean append) {
        this(directory, fileLimitBytes, fileCount, append, defaultFilePrefix(ApplicationIdentity.current()));
    }

    /**
     * Validates the components, including the portable literal filename stem.
     * Path separators and JUL pattern tokens are not accepted in the stem.
     */
    public LoggingConfiguration {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(filePrefix, "filePrefix");
        try {
            fileLimitBytes = DataValues.requireRange(
                    fileLimitBytes, 1024, Integer.MAX_VALUE, "logging.file-limit-bytes");
            fileCount = DataValues.requireRange(fileCount, 1, 100, "logging.file-count");
            if (!filePrefix.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,63}")) {
                throw new IllegalArgumentException("logging.file-prefix must be a safe filename stem.");
            }
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationException(exception.getMessage(), exception);
        }
    }

    /**
     * Derives the default stem from the supplied application product name.
     * Explicit overrides are validated by the record constructor.
     *
     * @param identity identity of the consuming application
     * @return lowercase product name, with non-filename characters replaced
     */
    public static String defaultFilePrefix(ApplicationIdentity identity) {
        return Objects.requireNonNull(identity, "identity").productName()
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-");
    }

    /**
     * Supplies the shared built-in settings for a consuming application.
     *
     * @param identity consuming application identity
     * @param directory application's default directory
     * @return new ordered map of default logging properties
     */
    public static Map<String, String> defaultPropertyValues(ApplicationIdentity identity, Path directory) {
        var defaults = new LinkedHashMap<String, String>();
        defaults.put("logging.directory", Objects.requireNonNull(directory, "directory").toString());
        defaults.put("logging.file-limit-bytes", Integer.toString(DEFAULT_FILE_LIMIT_BYTES));
        defaults.put("logging.file-count", Integer.toString(DEFAULT_FILE_COUNT));
        defaults.put("logging.append", Boolean.toString(DEFAULT_APPEND));
        defaults.put("logging.file-prefix", defaultFilePrefix(identity));
        return defaults;
    }

    /**
     * Resolves and validates logging properties without loading any database
     * or provider settings. Missing or blank values use the supplied identity
     * and directory and the common rotation defaults.
     *
     * @param properties typed application properties
     * @param identity consuming application identity
     * @param defaultDirectory default log directory
     * @return validated logging configuration
     */
    public static LoggingConfiguration fromProperties(ApplicationPropertyValues properties,
            ApplicationIdentity identity, Path defaultDirectory) {
        Objects.requireNonNull(properties, "properties");
        return new LoggingConfiguration(
                Path.of(properties.text("logging.directory", defaultDirectory.toString())),
                properties.integer("logging.file-limit-bytes", DEFAULT_FILE_LIMIT_BYTES),
                properties.integer("logging.file-count", DEFAULT_FILE_COUNT),
                properties.bool("logging.append", DEFAULT_APPEND),
                properties.text("logging.file-prefix", defaultFilePrefix(identity)));
    }
}
