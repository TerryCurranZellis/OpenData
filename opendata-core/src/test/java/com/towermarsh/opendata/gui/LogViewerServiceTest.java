/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.gui;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.logging.Level;

import com.towermarsh.opendata.config.LoggingConfiguration;
import com.towermarsh.opendata.core.logging.LoggingManager;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests reading the active JUL file without closing the application's handlers.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class LogViewerServiceTest {

    /** Temporary directory for rotating log files used by the viewer tests. */
    @TempDir
    Path temporaryDirectory;

    /**
     * Shutdown logging.
     */
    @AfterEach
    void shutdownLogging() {
        LoggingManager.shutdown();
    }

    /**
     * Verifies that the implementation reads current open data log after
     * flushing handlers.
     *
     * @throws Exception if reads current open data log after flushing handlers
     * fails
     */
    @Test
    void readsCurrentOpenDataLogAfterFlushingHandlers() throws Exception {
        LoggingManager.configure(
                new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true),
                false);
        var unicode = "Llŷn café cafe\u0301 Ελληνικά 中文 \uD83D\uDE80 £€ a\uFEFFb";
        LoggingManager.getLogger().log(Level.INFO, "Batch 5 log viewer test message");
        LoggingManager.getLogger().log(Level.INFO, "Unicode: {0}", unicode);

        var snapshot = new LogViewerService().load();

        assertTrue(snapshot.file().getFileName().toString().startsWith("opendata-"));
        assertTrue(snapshot.content().contains("Batch 5 log viewer test message"));
        assertTrue(snapshot.content().contains("Unicode: " + unicode));
    }
    /**
     * Verifies the viewer follows the configured filename stem.
     *
     * @throws Exception if the log cannot be written or read
     */
    @Test
    void readsCustomFilePrefix() throws Exception {
        LoggingManager.configure(
                new LoggingConfiguration(temporaryDirectory, 1024 * 1024, 3, true, "custom-app"), false);
        LoggingManager.getLogger().log(Level.INFO, "custom prefix probe");
        var snapshot = new LogViewerService().load();
        assertTrue(snapshot.file().getFileName().toString().startsWith("custom-app-"));
        assertTrue(snapshot.content().contains("custom prefix probe"));
    }
}
