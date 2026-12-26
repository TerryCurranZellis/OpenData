/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.towermarsh.opendata.config.ApplicationPropertyValues;
import com.towermarsh.opendata.exception.ConfigurationException;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.util.Map;

import com.towermarsh.opendata.config.LoggingConfiguration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies the Batch 6 invariant that runtime root-handler reconfiguration does
 * not remove a handler scoped to the OpenData application logger.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class LoggingManagerScopedHandlerTest {

    /** Temporary directory for logging configuration and file output. */
    @TempDir
    Path temporaryDirectory;

    /** Handler attached to the application logger and removed during cleanup. */
    private Handler scopedHandler;

    /**
     * Cleanup logging.
     */
    @AfterEach
    void cleanupLogging() {
        if (scopedHandler != null) {
            LoggingManager.getLogger().removeHandler(scopedHandler);
            scopedHandler.close();
        }
        LoggingManager.shutdown();
    }

    /**
     * Verifies that the implementation runtime configure preserves and uses
     * application scoped handler.
     *
     * @throws Exception if runtime configure preserves and uses application
     * scoped handler fails
     */
    @Test
    void runtimeConfigurePreservesAndUsesApplicationScopedHandler() throws Exception {
        var records = new AtomicInteger();
        scopedHandler = new Handler() {
            /** {@inheritDoc} */
            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)
                        && "scoped handler survives root reconfiguration"
                                .equals(record.getMessage())) {
                    records.incrementAndGet();
                }
            }

            /** {@inheritDoc} */
            @Override
            public void flush() {
                // Nothing buffered.
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
                // Nothing to release.
            }
        };
        LoggingManager.getLogger().addHandler(scopedHandler);

        LoggingManager.configure(
                new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true),
                false);

        assertTrue(Arrays.asList(LoggingManager.getLogger().getHandlers())
                .contains(scopedHandler));

        Logger child = Logger.getLogger("com.towermarsh.opendata.plugin.batch6-test");
        child.log(Level.INFO, "scoped handler survives root reconfiguration");
        assertEquals(1, records.get());
    }

    /**
     * Verifies that the implementation configure creates timestamped startup
     * log file.
     *
     * @throws Exception if configure creates timestamped startup log file fails
     */
    @Test
    void configureCreatesTimestampedStartupLogFile() throws Exception {
        LoggingManager.configure(
                new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true),
                false);
        LoggingManager.getLogger().log(Level.INFO, "timestamped startup log file");
        LoggingManager.flush();

        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files
                    .map(path -> path.getFileName().toString())
                    .anyMatch(fileName -> fileName.matches("opendata-\\d{14}-\\d+\\.log")));
        }
    }

    /**
     * Verifies the existing Log4j API bridge and Commons Logging route
     * dependency messages into JUL once, including the originating category.
     *
     * @throws Exception if a required runtime bridge cannot be exercised
     * @since 4.6.0
     */
    @Test
    void thirdPartyLoggingReachesJul() throws Exception {
        LoggingManager.configure(
                new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true),
                false);
        var log4jCategory = "opendata.bridge.test.log4j";
        var commonsCategory = "opendata.bridge.test.commons";
        var log4jCount = new AtomicInteger();
        var commonsCount = new AtomicInteger();
        var root = Logger.getLogger("");
        var capture = new Handler() {
            /** {@inheritDoc} */
            @Override
            public void publish(LogRecord record) {
                if (log4jCategory.equals(record.getLoggerName())
                        && "Log4j bridge probe".equals(record.getMessage())
                        && record.getLevel().intValue() >= Level.WARNING.intValue()) {
                    log4jCount.incrementAndGet();
                }
                if (commonsCategory.equals(record.getLoggerName())
                        && "Commons Logging bridge probe".equals(record.getMessage())
                        && record.getLevel().intValue() >= Level.WARNING.intValue()) {
                    commonsCount.incrementAndGet();
                }
            }

            /** {@inheritDoc} */
            @Override
            public void flush() {
                // Nothing buffered.
            }

            /** {@inheritDoc} */
            @Override
            public void close() {
                // Nothing to release.
            }
        };
        root.addHandler(capture);
        try {
            // Reflection exercises service discovery without adding application
            // module dependencies on third-party logging APIs.
            var logManager = Class.forName("org.apache.logging.log4j.LogManager");
            var log4j = logManager.getMethod("getLogger", String.class)
                    .invoke(null, log4jCategory);
            Class.forName("org.apache.logging.log4j.Logger")
                    .getMethod("warn", String.class)
                    .invoke(log4j, "Log4j bridge probe");

            var logFactory = Class.forName("org.apache.commons.logging.LogFactory");
            var commons = logFactory.getMethod("getLog", String.class)
                    .invoke(null, commonsCategory);
            Class.forName("org.apache.commons.logging.Log")
                    .getMethod("warn", Object.class)
                    .invoke(commons, "Commons Logging bridge probe");

            assertEquals(1, log4jCount.get(), "Log4j must route once to JUL");
            assertEquals(1, commonsCount.get(), "Commons Logging must route once to JUL");
        } finally {
            root.removeHandler(capture);
            capture.close();
        }
    }

    /**
     * Verifies JUL parameters and exception details survive contextual formatting.
     *
     * @since 4.6.0
     */
    @Test
    void contextualFormatterPreservesParametersAndThrowable() {
        var formatter = new ContextualLogFormatter();
        var record = new LogRecord(Level.WARNING, "Plugin {0}: records={1}; it''s a warning");
        record.setLoggerName("com.towermarsh.opendata.test.FormatterProbe");
        record.setParameters(new Object[]{"electric-demand", "298,032"});
        record.setThrown(new IllegalStateException("formatter probe failure"));

        var message = formatter.format(record);
        assertTrue(message.contains("FormatterProbe - Plugin electric-demand: records=298,032; it's a warning"));
        assertTrue(message.contains("java.lang.IllegalStateException: formatter probe failure"));
    }

    /**
     * Confirms that the rotating file handler and its output use UTF-8.
     *
     * @throws Exception if logging or file reading fails
     */
    @Test
    void writesUnicodeLogsAsUtf8() throws Exception {
        LoggingManager.configure(new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, false), false);
        var text = "Llŷn café 中文 \uD83D\uDE80 £€";
        LoggingManager.getLogger().log(Level.INFO, text);
        LoggingManager.flush();
        var handler = Arrays.stream(Logger.getLogger("").getHandlers())
                .filter(java.util.logging.FileHandler.class::isInstance).findFirst().orElseThrow();
        assertEquals("UTF-8", handler.getEncoding());
        try (var files = Files.list(temporaryDirectory)) {
            var log = files.filter(path -> path.getFileName().toString().endsWith(".log")).findFirst().orElseThrow();
            assertTrue(Files.readString(log, java.nio.charset.StandardCharsets.UTF_8).contains(text));
        }
    }

    /**
     * Verifies that toggling affects the application and root handlers, and
     * runtime reconfiguration preserves the selected session level.
     *
     * @throws Exception if logging configuration or file access fails
     */
    @Test
    void retainsSessionVerbosityAcrossRuntimeReconfiguration() throws Exception {
        var configuration = new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true);
        LoggingManager.initialise(temporaryDirectory);
        assertFalse(LoggingManager.isVerbose());
        var root = Logger.getLogger("");
        var original = root.getHandlers();
        var child = Logger.getLogger("com.towermarsh.opendata.test.verbose");
        try {
            LoggingManager.setVerbose(true);
            assertTrue(LoggingManager.isVerbose());
            assertTrue(child.isLoggable(Level.FINE));
            assertEquals(Level.FINE, root.getLevel());
            for (var index = 0; index < original.length; index++) {
                assertSame(original[index], root.getHandlers()[index]);
                assertEquals(Level.FINE, original[index].getLevel());
            }
            LoggingManager.configure(configuration);
            assertTrue(LoggingManager.isVerbose());
            assertTrue(Arrays.stream(root.getHandlers()).allMatch(handler -> Level.FINE.equals(handler.getLevel())));
            child.log(Level.FINE, "verbose-probe-enabled");
            LoggingManager.setVerbose(false);
            assertFalse(LoggingManager.isVerbose());
            assertFalse(child.isLoggable(Level.FINE));
            assertEquals(Level.INFO, root.getLevel());
            child.log(Level.FINE, "verbose-probe-disabled");
            LoggingManager.configure(configuration);
            assertFalse(LoggingManager.isVerbose());
            assertTrue(Arrays.stream(root.getHandlers()).allMatch(handler -> Level.INFO.equals(handler.getLevel())));
            LoggingManager.flush();
            try (var files = Files.list(temporaryDirectory)) {
                var log = files.filter(path -> path.getFileName().toString().endsWith(".log"))
                        .findFirst().orElseThrow();
                var text = Files.readString(log);
                assertTrue(text.contains("verbose-probe-enabled"));
                assertFalse(text.contains("verbose-probe-disabled"));
            }
        } finally {
            LoggingManager.setVerbose(false);
        }
    }

    /**
     * Verifies that explicit verbose startup is also preserved by GUI runs.
     *
     * @throws Exception if logging cannot be configured
     */
    @Test
    void retainsExplicitVerboseStartup() throws Exception {
        var configuration = new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true);
        try {
            LoggingManager.configure(configuration, true);
            assertTrue(LoggingManager.isVerbose());
            LoggingManager.configure(configuration);
            assertTrue(LoggingManager.isVerbose());
        } finally {
            LoggingManager.setVerbose(false);
        }
    }
    /**
     * Verifies that consumers use their own identity and optional explicit stem.
     *
     * @throws Exception if file logging fails
     */
    @Test
    void usesConsumerIdentityAndExplicitFilePrefix() throws Exception {
        var identity = new ApplicationIdentity("ExampleAnalysis", "1.0.0", "");
        var defaults = LoggingConfiguration.fromProperties(
                new ApplicationPropertyValues(Map.of()), identity, temporaryDirectory);
        assertEquals("exampleanalysis", defaults.filePrefix());
        var configured = LoggingConfiguration.fromProperties(
                new ApplicationPropertyValues(Map.of("logging.file-prefix", "analysis-custom")),
                identity, temporaryDirectory);
        LoggingManager.configure(configured, true);
        Logger.getLogger("example.analysis").log(Level.FINE, "consumer log");
        LoggingManager.flush();
        assertEquals("analysis-custom", LoggingManager.activeLogFilePrefix().orElseThrow());
        try (var files = Files.list(temporaryDirectory)) {
            var log = files.filter(path -> path.getFileName().toString()
                    .matches("analysis-custom-\\d{14}-\\d+\\.log")).findFirst().orElseThrow();
            assertTrue(Files.readString(log).contains("consumer log"));
        }
    }

    /**
     * Rejects path traversal and JUL filename pattern injection.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsUnsafeFilePrefixes() {
        for (var prefix : new String[]{"../other", "other/path", "a%h", "a\\b", ".hidden", ""}) {
            assertThrows(ConfigurationException.class,
                    () -> new LoggingConfiguration(temporaryDirectory, 1024, 1, true, prefix));
        }
    }
}
