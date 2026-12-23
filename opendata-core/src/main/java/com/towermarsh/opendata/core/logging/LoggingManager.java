
/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.logging;

import java.nio.charset.StandardCharsets;
import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.config.LoggingConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central java util logging configuration.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
@SuppressWarnings("ClassWithMultipleLoggers")
public class LoggingManager {

    /** Root category for OpenData application loggers. */
    private static final String LOGGER_NAME = "com.towermarsh.opendata";

    /** Message prefix identifying the JavaFX unsupported-configuration warning. */
    private static final String JAVAFX_CONFIGURATION_WARNING
            = "Unsupported JavaFX configuration:";

    /** Compact startup timestamp used when naming log files. */
    private static final String STARTUP_TIMESTAMP
            = DateTimeParsers.formatStartupTimestamp(LocalDateTime.now());

    /** JUL root logger used to configure global handlers. */
    private static final Logger ROOT = Logger.getLogger("");
    /** Shared OpenData application logger. */
    private static final Logger LOGGER = Logger.getLogger(LOGGER_NAME);

    /** JavaFX logger used for targeted warning filtering. */
    private static final Logger JAVAFX_LOGGER
            = Logger.getLogger("javafx");

    /** FontBox PostScript table logger used to control noisy font diagnostics. */
    private static final Logger PDFBOX_FONT_LOGGER
            = Logger.getLogger("org.apache.fontbox.ttf.PostScriptTable");

    /** Monitor serializing logging configuration and handler lifecycle operations. */
    private static final Object LOCK = new Object();

    /** Currently configured log directory, visible across application threads. */
    private static volatile Path activeLogDirectory;

    /**
     * Prevents instantiation of this utility class.
     */
    private LoggingManager() {
    }

    /**
     * Initialises logging with the default rotating-file configuration.
     *
     * @param logDirectory log output directory
     * @throws IOException if logging cannot be initialised
     */
    public static void initialise(Path logDirectory) throws IOException {
        configure(new LoggingConfiguration(
                logDirectory, 10_485_760, 10, true), false);
    }

    /**
     * Configures console and UTF-8 file logging handlers. Console encoding
     * retains the runtime/terminal policy.
     *
     * @param configuration logging configuration
     * @param verbose whether FINE logging should be enabled
     * @throws IOException if a file handler cannot be created
     */
    public static void configure(
            LoggingConfiguration configuration,
            boolean verbose) throws IOException {
        synchronized (LOCK) {
            Files.createDirectories(configuration.directory());
            activeLogDirectory = configuration.directory()
                    .toAbsolutePath()
                    .normalize();
            for (var handler : ROOT.getHandlers()) {
                ROOT.removeHandler(handler);
                handler.close();
            }
            var level = verbose ? Level.FINE : Level.INFO;
            ROOT.setLevel(level);
            var formatter = new ContextualLogFormatter();
            var console = new ConsoleHandler();
            console.setLevel(level);
            console.setFormatter(formatter);
            ROOT.addHandler(console);
            var pattern = configuration.directory()
                    .resolve("opendata-" + STARTUP_TIMESTAMP + "-%g.log")
                    .toString();
            var file = new FileHandler(
                    pattern,
                    configuration.fileLimitBytes(),
                    configuration.fileCount(),
                    configuration.append());
            file.setEncoding(StandardCharsets.UTF_8.name());
            file.setLevel(level);
            file.setFormatter(formatter);
            ROOT.addHandler(file);
            LOGGER.setLevel(level);
            configureFilters();
        }
    }

    /**
     * Reconfigures logging destinations without resetting the session's
     * current verbosity. The read and reconfiguration share the same lock
     * so a concurrent toggle cannot be lost.
     *
     * @param configuration logging configuration
     * @throws IOException if a file handler cannot be created
     * @since 4.6.0
     */
    public static void configure(LoggingConfiguration configuration) throws IOException {
        synchronized (LOCK) {
            configure(configuration, isVerbose());
        }
    }

    /**
     * Returns whether verbose FINE logging is currently enabled.
     *
     * @return true when the application logger is set to FINE
     * @since 4.6.0
     */
    public static boolean isVerbose() {
        synchronized (LOCK) {
            return Level.FINE.equals(LOGGER.getLevel());
        }
    }

    /**
     * Configures third-party logging filters to suppress known non-critical
     * warnings while retaining other diagnostic messages.
     *
     * @since 4.5.0
     */
    private static void configureFilters() {
        // Suppress non-critical PDFBox font metadata warnings.
        PDFBOX_FONT_LOGGER.setLevel(Level.SEVERE);
        // Suppress the JavaFX unnamed module configuration warning.
        JAVAFX_LOGGER.setFilter(record -> {
            var message = record.getMessage();
            return !(Level.WARNING.equals(record.getLevel())
                    && message != null
                    && message.startsWith(JAVAFX_CONFIGURATION_WARNING));
        });
    }

    /**
     * Changes the level of the currently configured handlers without replacing
     * the active log files.
     *
     * @param verbose whether FINE logging should be enabled
     */
    public static void setVerbose(boolean verbose) {
        synchronized (LOCK) {
            var level = verbose ? Level.FINE : Level.INFO;
            ROOT.setLevel(level);
            for (var handler : ROOT.getHandlers()) {
                handler.setLevel(level);
            }
            LOGGER.setLevel(level);
        }
    }

    /**
     * Returns the directory currently used by the JUL file handler.
     *
     * @return active log directory when logging has been configured
     */
    public static Optional<Path> activeLogDirectory() {
        return Optional.ofNullable(activeLogDirectory);
    }

    /**
     * Flushes all currently configured handlers without closing them.
     */
    public static void flush() {
        synchronized (LOCK) {
            for (var handler : ROOT.getHandlers()) {
                handler.flush();
            }
        }
    }

    /**
     * Returns the shared application logger.
     *
     * @return shared application logger
     */
    public static Logger getLogger() {
        return Logger.getLogger(LOGGER_NAME);
    }

    /**
     * Flushes and closes configured logging handlers.
     */
    public static void shutdown() {
        synchronized (LOCK) {
            for (var handler : ROOT.getHandlers()) {
                handler.flush();
                handler.close();
                ROOT.removeHandler(handler);
            }
        }
    }
}
