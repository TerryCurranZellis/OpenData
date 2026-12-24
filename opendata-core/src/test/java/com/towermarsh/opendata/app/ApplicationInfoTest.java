/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader;
import com.towermarsh.opendata.config.ConfiguredDatabaseIdentity;
import com.towermarsh.opendata.core.logging.LoggingManager;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Tests packaged application identity and runtime metadata.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ApplicationInfoTest {

    /**
     * Verifies that the implementation supplies product name and version
     * outside packaged jar.
     */
    @Test
    void suppliesProductNameAndVersionOutsidePackagedJar() {
        var information = ApplicationInfo.current();
        assertEquals("OpenData", information.productName());
        assertFalse(information.version().isBlank());
        assertEquals(ApplicationIdentity.current().version(), information.version());
        assertEquals(ApplicationIdentity.current().productName(), information.productName());
        assertEquals("Java " + System.getProperty("java.version", "unknown"), information.runtime());
    }

    /**
     * Verifies that the reported working directory is absolute, normalised
     * and matches the JVM working directory.
     */
    @Test
    void suppliesAbsoluteNormalisedWorkingDirectory() {
        var information = ApplicationInfo.current();
        var expected = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        assertEquals(expected.toString(), information.workingDirectory());
    }

    /**
     * Verifies that the About diagnostic fields are ordered, read-only
     * and reflect the running application.
     */
    @Test
    void suppliesOrderedRuntimeDiagnostics() {
        var information = ApplicationInfo.current();
        var details = information.diagnosticDetails();

        assertEquals(List.of("Product version", "Java", "Runtime", "JavaFX",
                "System", "Default encoding", "Locale", "Time zone", "Java home",
                "Working directory", "Database vendor", "Database name",
                "Default bootstrap file", "Log directory"),
                List.copyOf(details.keySet()));
        assertEquals(information.productName() + " " + information.version(),
                details.get("Product version"));
        assertTrue(details.get("Java").startsWith(information.runtime() + "; "));
        assertEquals(System.getProperty("java.runtime.name", "unknown") + " "
                + System.getProperty("java.runtime.version", "unknown"), details.get("Runtime"));
        assertEquals(System.getProperty("javafx.runtime.version",
                System.getProperty("javafx.version", "unknown")), details.get("JavaFX"));
        assertEquals(System.getProperty("os.name", "unknown") + " version "
                + System.getProperty("os.version", "unknown") + " running on "
                + System.getProperty("os.arch", "unknown"), details.get("System"));
        assertEquals(Charset.defaultCharset().name(), details.get("Default encoding"));
        assertEquals(Locale.getDefault().toLanguageTag(), details.get("Locale"));
        assertEquals(ZoneId.systemDefault().getId(), details.get("Time zone"));
        assertEquals(System.getProperty("java.home", "unknown"), details.get("Java home"));
        assertEquals(information.workingDirectory(), details.get("Working directory"));
        var database = ConfiguredDatabaseIdentity.current();
        assertEquals(database.vendor(), details.get("Database vendor"));
        assertEquals(database.name(), details.get("Database name"));
        assertEquals(ApplicationBootstrapPropertiesLoader.DEFAULT_FILE
                .toAbsolutePath().normalize().toString(), details.get("Default bootstrap file"));
        assertEquals(LoggingManager.activeLogDirectory().map(Path::toString)
                .orElse("Not configured"), details.get("Log directory"));
        assertThrows(UnsupportedOperationException.class,
                () -> details.put("Unexpected", "value"));
    }
}
