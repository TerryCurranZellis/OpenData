/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import com.towermarsh.opendata.config.model.PluginDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyDefinition;
import com.towermarsh.opendata.config.model.PluginPropertyType;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests shared typed plugin-property parsing.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class PluginPropertyValuesTest {

    /**
     * Verifies that the implementation parses supported common types.
     */
    @Test
    void parsesSupportedCommonTypes() {
        var values = new PluginPropertyValues(definition(Map.of(
                "count", property("count", "42", PluginPropertyType.INTEGER),
                "enabled", property("enabled", "yes", PluginPropertyType.BOOLEAN),
                "timeout", property("timeout", "PT30S", PluginPropertyType.DURATION),
                "date", property("date", "2026-08-04", PluginPropertyType.STRING))));

        assertEquals(42, values.integer("count", 0));
        assertTrue(values.booleanValue("enabled", false));
        assertEquals(Duration.ofSeconds(30), values.duration("timeout", Duration.ZERO));
        assertEquals(LocalDate.of(2026, 8, 4), values.requiredDate("date"));
        assertFalse(values.booleanValue("missing", false));
    }

    /**
     * Verifies that the implementation reports plugin and property without exposing invalid value.
     */
    @Test
    void reportsPluginAndPropertyWithoutExposingInvalidValue() {
        var values = new PluginPropertyValues(definition(Map.of(
                "enabled", property("enabled", "secret-invalid-value", PluginPropertyType.BOOLEAN))));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> values.booleanValue("enabled", false));

        assertTrue(exception.getMessage().contains("Plugin 'example'"));
        assertTrue(exception.getMessage().contains("property 'enabled'"));
        assertFalse(exception.getMessage().contains("secret-invalid-value"));
    }

    /**
     * Definition.
     *
     * @param properties properties
     * @return result of definition
     */
    private static PluginDefinition definition(
            Map<String, PluginPropertyDefinition> properties) {
        return new PluginDefinition(
                "example",
                "Example",
                "",
                "example.Plugin",
                true,
                1,
                "example-data",
                List.of(),
                properties,
                Map.of());
    }

    /**
     * Property.
     *
     * @param name name
     * @param value value
     * @param type type
     * @return result of property
     */
    private static PluginPropertyDefinition property(
            String name,
            String value,
            PluginPropertyType type) {
        return new PluginPropertyDefinition(name, value, type, false, "");
    }

    /** Verifies optional typed conversion and checked parser exceptions. */
    @Test
    void parsesOptionalValuesAndPreservesCheckedCauses() {
        var values = new PluginPropertyValues(definition(Map.of(
                "count", property("count", " 42 ", PluginPropertyType.INTEGER),
                "blank", property("blank", " ", PluginPropertyType.STRING))));
        assertEquals(java.util.Optional.of(42),
                values.parseOptional("count", Integer::parseInt, "an integer"));
        assertTrue(values.parseOptional("missing", Integer::parseInt, "an integer").isEmpty());
        assertTrue(values.parseOptional("blank", Integer::parseInt, "an integer").isEmpty());
        var cause = new java.io.IOException("checked failure");
        var error = assertThrows(IllegalArgumentException.class,
                () -> values.parseRequired("count", value -> { throw cause; }, "a value"));
        org.junit.jupiter.api.Assertions.assertSame(cause, error.getCause());
    }

    /** Verifies textual default conversion retains existing decimal semantics. */
    @Test
    void preservesDecimalDefaultsAndBooleanAliases() {
        var values = new PluginPropertyValues(definition(Map.of(
                "enabled", property("enabled", " OFF ", PluginPropertyType.BOOLEAN))));
        assertFalse(values.booleanValue("enabled", true));
        assertEquals(new java.math.BigDecimal("1.2300"),
                values.decimal("missing", new java.math.BigDecimal("1.2300")));
        assertEquals(new java.math.BigDecimal("1000"),
                values.decimal("missing", new java.math.BigDecimal("1E+3")));
    }
    /** Verifies canonical precedence, legacy conversion and provider fallback. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void resolvesHttpTimeoutAliases() {
        var connect = HttpTimeoutProperty.CONNECT_TIMEOUT;
        var request = HttpTimeoutProperty.REQUEST_TIMEOUT;
        var values = new PluginPropertyValues(definition(Map.of(
                connect.key(), property(connect.key(), "PT45S", PluginPropertyType.DURATION),
                "connect-timeout-seconds", property("connect-timeout-seconds", "99", PluginPropertyType.INTEGER),
                "http.request-timeout-seconds", property("http.request-timeout-seconds", "90", PluginPropertyType.STRING))));
        assertEquals(Duration.ofSeconds(45), values.httpTimeout(connect));
        assertEquals(Duration.ofSeconds(90), values.httpTimeout(request));
        var empty = new PluginPropertyValues(definition(Map.of()));
        assertEquals(Duration.ofSeconds(30), empty.httpTimeout(connect));
        assertEquals(Duration.ofMinutes(2), empty.httpTimeout(request, Duration.ofMinutes(2)));
        var invalid = new PluginPropertyValues(definition(Map.of(
                request.key(), property(request.key(), "PT0S", PluginPropertyType.DURATION))));
        assertThrows(IllegalArgumentException.class, () -> invalid.httpTimeout(request));
    }
    /** Checks retry settings can be overridden without changing existing registered properties. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void resolvesRetryPolicy() {
        var defaults = new PluginPropertyValues(definition(Map.of())).httpRetryPolicy();
        assertEquals(6, defaults.maxAttempts());
        assertEquals(Duration.ofSeconds(1), defaults.initialDelay());
        var configured = new PluginPropertyValues(definition(Map.of(
                "http.retry.max-attempts", property("http.retry.max-attempts", "1", PluginPropertyType.INTEGER),
                "http.retry.initial-delay", property("http.retry.initial-delay", "PT5S", PluginPropertyType.DURATION))));
        assertEquals(1, configured.httpRetryPolicy().maxAttempts());
        assertEquals(Duration.ofSeconds(5), configured.httpRetryPolicy().initialDelay());
        var invalid = new PluginPropertyValues(definition(Map.of(
                "http.retry.max-attempts", property("http.retry.max-attempts", "12", PluginPropertyType.INTEGER))));
        assertThrows(IllegalArgumentException.class, invalid::httpRetryPolicy);
    }
    /** Verifies typed temporal values and defaulted paths. */
    @Test
    void parsesTemporalValuesAndDefaultedPaths() {
        var values = new PluginPropertyValues(definition(Map.of(
                "time", property("time", "12:30:00", PluginPropertyType.TIME),
                "datetime", property("datetime", "2026-12-08T12:30:00", PluginPropertyType.DATETIME),
                "path", property("path", "work/data", PluginPropertyType.PATH))));
        assertEquals(java.time.LocalTime.of(12, 30), values.requiredTime("time"));
        assertEquals(java.time.LocalDateTime.of(2026, 12, 8, 12, 30), values.requiredDateTime("datetime"));
        assertTrue(values.optionalTime("missing").isEmpty());
        assertTrue(values.optionalDateTime("missing").isEmpty());
        assertEquals(java.nio.file.Path.of("work/data"), values.path("path", java.nio.file.Path.of("default")));
        assertEquals(java.nio.file.Path.of("default"), values.path("missing", java.nio.file.Path.of("default")));
    }
}
