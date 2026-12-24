/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.nio.file.Path;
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
}
