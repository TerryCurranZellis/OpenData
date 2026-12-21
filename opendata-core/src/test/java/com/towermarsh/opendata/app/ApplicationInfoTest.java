/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import org.junit.jupiter.api.Test;

/**
 * Tests packaged application identity metadata. @version 4.5.0
 *
 * @author Terry Curran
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
}
