/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.app;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.nio.file.Path;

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
     * Returns the current working directory of the OpenData application.
     *
     * @return the absolute, normalised working directory
     * @since 4.6.0
     */
    public String workingDirectory() {
        return Path.of("").toAbsolutePath().normalize().toString();
    }

}
