/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.core.logging;

import com.towermarsh.opendata.foundation.DateTimeParsers;
import com.towermarsh.opendata.plugin.PluginLogContext;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneId;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;

/**
 * Formats JUL records with timestamps and optional plugin run context.
 *
 * @author Terry Curran
 * @since 1.0.0
 * @version 4.6.0
 */
public class ContextualLogFormatter extends Formatter {

    /**
     * Creates a formatter for timestamped log records and plugin execution context.
     */
    public ContextualLogFormatter() {
    }

    /** System default time zone used to present log timestamps. */
    private static final ZoneId DISPLAY_ZONE = ZoneId.systemDefault();

    /**
     * Formats a log record and any attached exception stack trace.
     *
     * @param record the log record to format
     * @return formatted log entry including a platform line separator
     */
    @Override
    public String format(LogRecord record) {

        var builder = new StringBuilder()
                .append("[").append(DateTimeParsers.formatLogTimestamp(Instant.ofEpochMilli(record.getMillis()), DISPLAY_ZONE))
                .append("]:[").append(record.getLevel().getName())
                .append("]:[").append(Thread.currentThread().getName()).append(']');

        PluginLogContext.current().ifPresent((var context) -> builder
                .append("[").append(context.pluginId()).append(']')
                .append(":[").append(context.runId()).append(']'));

        var loggerName = record.getLoggerName();
        var shortLoggerName = loggerName == null ? "" : loggerName.substring(loggerName.lastIndexOf('.') + 1);

        builder.append(shortLoggerName).append(" - ")
                .append(formatMessage(record)).append(System.lineSeparator());

        if (record.getThrown() != null) {
            var text = new StringWriter();
            record.getThrown().printStackTrace(new PrintWriter(text));
            builder.append(text);
        }

        return builder.toString();
    }
}
