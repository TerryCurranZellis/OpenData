/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.config.LoggingConfiguration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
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
 * @version 4.4.0
 */
class LoggingManagerScopedHandlerTest {

    @TempDir
    Path temporaryDirectory;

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
            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)
                        && "scoped handler survives root reconfiguration"
                                .equals(record.getMessage())) {
                    records.incrementAndGet();
                }
            }

            @Override
            public void flush() {
                // Nothing buffered.
            }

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
        child.info("scoped handler survives root reconfiguration");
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
        LoggingManager.getLogger().info("timestamped startup log file");
        LoggingManager.flush();

        try (var files = Files.list(temporaryDirectory)) {
            assertTrue(files
                    .map(path -> path.getFileName().toString())
                    .anyMatch(fileName -> fileName.matches("opendata-\\d{14}-\\d+\\.log")));
        }
    }
}
