/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Properties;
import org.junit.jupiter.api.Test;

/**
 * Tests application identity resolution and HTTP formatting.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class ApplicationIdentityTest {

    /**
     * Checks that the classpath resource contains resolved build metadata.
     *
     * @throws Exception if the metadata cannot be read
     */
    @Test
    void resolvesFilteredMetadata() throws Exception {
        var metadata = new Properties();
        try (var input = ApplicationIdentity.class.getResourceAsStream("/application-metadata.properties")) {
            assertNotNull(input);
            metadata.load(input);
        }
        var identity = ApplicationIdentity.current();
        assertEquals("OpenData", identity.productName());
        assertEquals(metadata.getProperty("application.name"), identity.productName());
        assertEquals(metadata.getProperty("application.version"), identity.version());
        assertFalse(identity.version().contains("@"));
        assertFalse(identity.version().contains("${"));
        assertFalse(identity.version().equals("development"));
        assertEquals(metadata.getProperty("application.url"), identity.projectUrl());
        assertFalse(identity.projectUrl().isBlank());
        assertEquals(identity.productName() + "/" + identity.version()
                + " (+" + identity.projectUrl() + ")", identity.userAgent());
    }

    /**
     * Checks the format without coupling tests to the running release.
     */
    @Test
    void formatsUserAgent() {
        assertEquals("Example/9.1 (+https://example.org)",
                new ApplicationIdentity("Example", "9.1", "https://example.org").userAgent());
        assertEquals("Example/development",
                new ApplicationIdentity("Example", "development", "").userAgent());
    }
}
