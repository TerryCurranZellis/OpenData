/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * Regression coverage for HttpTimeoutProperty.
 * @author Terry Curran
 * @version 4.5.0
 */
class HttpTimeoutPropertyTest {
    /** Checks canonical and legacy units and invalid values. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void preservesTimeoutContracts() {
        var property = HttpTimeoutProperty.CONNECT_TIMEOUT;
        assertEquals(Duration.ofSeconds(30), property.defaultValue());
        assertEquals(Duration.ofSeconds(180), HttpTimeoutProperty.REQUEST_TIMEOUT.defaultValue());
        assertEquals(Duration.ofSeconds(45), property.parse(property.key(), "PT45S"));
        assertEquals(Duration.ofSeconds(45), property.parse("connect-timeout-seconds", "45"));
        assertThrows(IllegalArgumentException.class, () -> property.parse(property.key(), "PT0S"));
        assertThrows(IllegalArgumentException.class, () -> property.parse("unknown", "PT1S"));
    }
}
