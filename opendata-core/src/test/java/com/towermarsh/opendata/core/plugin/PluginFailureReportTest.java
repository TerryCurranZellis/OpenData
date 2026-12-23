package com.towermarsh.opendata.core.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for PluginFailureReport behaviour.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class PluginFailureReportTest {

    /**
     * Verifies that the implementation includes type cause chain and sql
     * details.
     */
    @Test
    void includesTypeCauseChainAndSqlDetails() {
        var failure = new IllegalStateException("outer", new SQLException("Invalid object name", "42S02", 208));
        var text = PluginFailureReport.describe(failure);
        assertTrue(text.contains("Error: java.lang.IllegalStateException: outer"));
        assertTrue(text.contains("Caused by: java.sql.SQLException: Invalid object name [sqlState=42S02, errorCode=208]"));
    }

    /**
     * Verifies that the implementation is truncated to audit column length.
     */
    @Test
    void isTruncatedToAuditColumnLength() {
        var text = PluginFailureReport.describe(new RuntimeException("x".repeat(10_000)));
        assertEquals(PluginFailureReport.MAX_LENGTH, text.length());
    }

    /**
     * Verifies that the implementation identifies pipeline step.
     */
    @Test
    void identifiesPipelineStep() {
        var failure = new RuntimeException("boom");
        failure.setStackTrace(new StackTraceElement[]{new StackTraceElement(
            "com.towermarsh.opendata.plugin.octopus.load.OctopusLoad", "load", "OctopusLoad.java", 10)});
        assertTrue(PluginFailureReport.describe(failure).startsWith("Step: load"));
    }

    /** The failure path never emits an isolated surrogate even at its SQL capacity boundary. */
    @Test
    void boundsSupplementaryDiagnosticText() {
        var prefix = "Error: java.lang.RuntimeException: ";
        var remaining = PluginFailureReport.MAX_LENGTH - prefix.length() - 1;
        var message = "x".repeat(remaining);
        var failure = new RuntimeException(message + "\uD83D\uDE80");
        failure.setStackTrace(new StackTraceElement[0]);
        var result = PluginFailureReport.describe(failure);
        assertEquals(PluginFailureReport.MAX_LENGTH - 1, result.length());
        assertEquals(prefix + message, result);

        var exactFit = new RuntimeException(message.substring(1) + "\uD83D\uDE80");
        exactFit.setStackTrace(new StackTraceElement[0]);
        assertEquals(prefix + message.substring(1) + "\uD83D\uDE80",
                PluginFailureReport.describe(exactFit));
        assertTrue(PluginFailureReport.describe(new RuntimeException("invalid\uD800")).contains("\uFFFD"));
    }
}
