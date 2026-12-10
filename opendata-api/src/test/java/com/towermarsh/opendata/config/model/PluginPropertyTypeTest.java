/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

/**
 * Verifies enum-owned conversion of declared plugin property values.
 * @author Terry Curran
 * @version 4.5.0
 */
class PluginPropertyTypeTest {

    /** Checks the value and Java type of each supported conversion. */
    @Test
    void convertsEveryDeclaredType() {
        assertEquals(" raw ", PluginPropertyType.STRING.parse(" raw "));
        assertEquals(42, PluginPropertyType.INTEGER.parse("42"));
        assertEquals(2147483648L, PluginPropertyType.LONG.parse("2147483648"));
        assertEquals(Boolean.TRUE, PluginPropertyType.BOOLEAN.parse(" YES "));
        assertEquals(Boolean.FALSE, PluginPropertyType.BOOLEAN.parse("off"));
        assertEquals(new BigDecimal("12.30"), PluginPropertyType.DECIMAL.parse("12.30"));
        assertEquals(Duration.ofSeconds(30), PluginPropertyType.DURATION.parse("PT30S"));
        assertEquals(Path.of("data"), PluginPropertyType.PATH.parse("data"));
        assertEquals(URI.create("https://example.test"), PluginPropertyType.URI.parse("https://example.test"));
        assertEquals(LocalDate.of(2026, 12, 10), PluginPropertyType.DATE.parse("2026-12-10"));
        assertEquals(LocalTime.of(12, 30), PluginPropertyType.TIME.parse("12:30"));
        assertEquals(LocalDateTime.of(2026, 12, 10, 12, 30),
                PluginPropertyType.DATETIME.parse("2026-12-10T12:30"));
    }

    /** Verifies conversion rejects malformed values without silently using defaults. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> PluginPropertyType.BOOLEAN.parse("unknown"));
        assertThrows(NumberFormatException.class, () -> PluginPropertyType.INTEGER.parse("2147483648"));
        assertThrows(NumberFormatException.class, () -> PluginPropertyType.DECIMAL.parse("1,200"));
        assertThrows(java.time.format.DateTimeParseException.class,
                () -> PluginPropertyType.DATE.parse("10/12/2026"));
        assertThrows(java.time.format.DateTimeParseException.class,
                () -> PluginPropertyType.TIME.parse("12:30Z"));
    }
}
