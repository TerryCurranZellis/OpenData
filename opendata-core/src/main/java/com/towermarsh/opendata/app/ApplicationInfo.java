/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.app;

import com.towermarsh.opendata.config.ApplicationBootstrapPropertiesLoader;
import com.towermarsh.opendata.config.ConfiguredDatabaseIdentity;
import com.towermarsh.opendata.core.logging.LoggingManager;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Supplies application identity and run-time metadata shared by CLI and GUI
 * code.
 *
 * <p>
 * Application name and version are supplied by the shared API identity.
 *
 * @param productName product name in this case OpenData
 * @param slogan slogan for application
 * @param version which version we are running
 * @param description more descriptive details
 * @param runtime run time version of java
 * @param licence license to the product
 * @param copyright copyright info
 *
 * @author Terry Curran
 * @version 4.6.0
 */
public record ApplicationInfo(
        String productName,
        String slogan,
        String version,
        String description,
        String runtime,
        String licence,
        String copyright) {

    /**
     * Creates information for the currently running OpenData application.
     *
     * @return the current application details
     */
    public static ApplicationInfo current() {
        var identity = ApplicationIdentity.current();
        var javaVersion = System.getProperty("java.version", "unknown");

        return new ApplicationInfo(
                identity.productName(),
                "Transforming data for innovation",
                identity.version(),
                "Downloads and transforms internet and file-based data, then loads it "
                + "into a local database for use by other projects.",
                "Java " + javaVersion,
                "Apache License 2.0",
                "Copyright © 2026 Terry Curran");
    }

    /**
     * Returns a non-null JVM system property for diagnostic display.
     *
     * @param name system property name
     * @return the property value, or unknown when unavailable
     * @since 4.6.0
     */
    private static String property(String name) {
        return System.getProperty(name, "unknown");
    }

    /**
     * Returns the current working directory of the OpenData application.
     *
     * @return the absolute, normalised working directory
     * @since 4.6.0
     */
    public String workingDirectory() {
        return Path.of("").toAbsolutePath().normalize().toString();
    }

    /**
     * Returns ordered, read-only diagnostic details for the About dialog. The
     * values describe the running application, not the build machine. Database
     * identity is taken from the deployment bootstrap file without opening a
     * database connection or decrypting credentials.
     *
     * @return diagnostic labels and their display values
     * @since 4.6.0
     */
    public Map<String, String> diagnosticDetails() {
        var details = new LinkedHashMap<String, String>();
        details.put("Product version", productName() + " " + version());
        details.put("Java", runtime() + "; " + property("java.vm.name")
                + " " + property("java.vm.version"));
        details.put("Runtime", property("java.runtime.name")
                + " " + property("java.runtime.version"));
        details.put("JavaFX", System.getProperty("javafx.runtime.version",
                property("javafx.version")));
        details.put("System", property("os.name") + " version "
                + property("os.version") + " running on " + property("os.arch"));
        details.put("Default encoding", Charset.defaultCharset().name());
        details.put("Locale", Locale.getDefault().toLanguageTag());
        details.put("Time zone", ZoneId.systemDefault().getId());
        details.put("Java home", property("java.home"));
        details.put("Working directory", workingDirectory());
        var database = ConfiguredDatabaseIdentity.current();
        details.put("Database vendor", database.vendor());
        details.put("Database name", database.name());
        details.put("Default bootstrap file", ApplicationBootstrapPropertiesLoader.DEFAULT_FILE
                .toAbsolutePath().normalize().toString());
        details.put("Log directory", LoggingManager.activeLogDirectory()
                .map(Path::toString).orElse("Not configured"));
        return Collections.unmodifiableMap(details);
    }

}
