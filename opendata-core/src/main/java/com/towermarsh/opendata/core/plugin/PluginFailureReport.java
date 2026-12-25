/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.plugin;

import com.towermarsh.opendata.foundation.UnicodeText;
import java.net.http.HttpTimeoutException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Builds the detailed failure text stored in
 * {@code core.PluginRun.ErrorMessage} and written to the log when a plugin
 * fails.
 *
 * <p>
 * The report names the pipeline step that failed (initialise, extract,
 * transform, load or finalise) when it can be determined from the stack trace,
 * the full cause chain with exception types, SQL state and error codes, and the
 * first plugin stack frames of the root cause.</p>
 *
 * @author Terry Curran
 * @since 3.1.0
 * @version 4.6.0
 */
public final class PluginFailureReport {

    /**
     * Maximum length written to the audit table.
     */
    public static final int MAX_LENGTH = 4000;

    /** Recognised pipeline method names used to identify the failed step. */
    private static final Set<String> STEPS
            = Set.of("initialise", "extract", "transform", "load", "finalise");
    /** Package prefix used to identify provider stack frames. */
    private static final String PLUGIN_PACKAGE = "com.towermarsh.opendata.plugin.";
    /** Maximum number of selected stack frames in a diagnostic. */
    private static final int MAX_FRAMES = 6;
    /** Maximum number of causes inspected in a failure chain. */
    private static final int MAX_CAUSES = 8;

    /**
     * Creates a plugin failure report instance.
     */
    private PluginFailureReport() {
    }

    /**
     * Determines whether a failure requires detailed stack trace reporting.
     *
     * @param failure the reported failure
     * @return true if detailed stack trace reporting is required
     */
    public static boolean requiresStackTrace(Throwable failure) {
        var cause = failure;
        for (var depth = 0; cause != null && depth < MAX_CAUSES; depth++) {
            if (cause instanceof HttpTimeoutException) {
                return false;
            }
            cause = cause.getCause();
        }
        return true;
    }

    /**
     * Describes a plugin failure.
     *
     * @param failure the failure
     * @return multi-line description, at most {@link #MAX_LENGTH} UTF-16 code units
     */
    @SuppressWarnings("ThrowableResultIgnored")
    public static String describe(Throwable failure) {
        Objects.requireNonNull(failure, "failure");
        var text = new StringBuilder();
        step(failure).ifPresent(step -> text.append("Step: ").append(step).append('\n'));
        var chain = new ArrayList<Throwable>();
        for (Throwable t = failure; t != null && chain.size() < MAX_CAUSES && !chain.contains(t); t = t.getCause()) {
            chain.add(t);
        }
        for (var i = 0; i < chain.size(); i++) {
            text.append(i == 0 ? "Error: " : "Caused by: ").append(summary(chain.get(i))).append('\n');
        }
        if (requiresStackTrace(failure)) {
            var root = chain.get(chain.size() - 1);
            var frames = 0;
            for (var frame : root.getStackTrace()) {
                if (frame.getClassName().startsWith("com.towermarsh.opendata")) {
                    text.append("  at ").append(frame).append('\n');
                    if (++frames >= MAX_FRAMES) {
                        break;
                    }
                }
            }
        }
        var result = text.toString().stripTrailing();
        return UnicodeText.diagnosticPrefix(result, MAX_LENGTH);
    }

    /**
     * Step.
     *
     * @param failure input failure
     * @return result of step
     */
    static Optional<String> step(Throwable failure) {
        var chain = new ArrayList<Throwable>();
        for (Throwable t = failure; t != null && chain.size() < MAX_CAUSES && !chain.contains(t); t = t.getCause()) {
            chain.add(t);
        }
        for (var t : chain) {
            for (var frame : t.getStackTrace()) {
                var name = frame.getClassName();
                if (!name.startsWith(PLUGIN_PACKAGE)) {
                    continue;
                }
                var parts = name.substring(PLUGIN_PACKAGE.length()).split("\\.");
                if (parts.length >= 3 && STEPS.contains(parts[1].toLowerCase(Locale.ROOT))) {
                    return Optional.of(parts[1].toLowerCase(Locale.ROOT)
                            + " (" + frame.getClassName() + "." + frame.getMethodName() + ")");
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Summary.
     *
     * @param t input t
     * @return result of summary
     */
    private static String summary(Throwable t) {
        var message = t.getMessage();
        var text = new StringBuilder(t.getClass().getName());
        if (message != null && !message.isBlank()) {
            text.append(": ").append(message.strip());
        }
        if (t instanceof SQLException sql) {
            text.append(" [sqlState=").append(sql.getSQLState())
                    .append(", errorCode=").append(sql.getErrorCode()).append(']');
        }
        return text.toString();
    }
}
