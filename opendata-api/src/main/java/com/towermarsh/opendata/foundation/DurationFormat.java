/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

/**
 * Predefined presentation formats for non-negative elapsed durations. The
 * numeric fields use ASCII digits and fractional units are truncated unless
 * ISO-8601 is selected.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
public enum DurationFormat {

    /**
     * ISO-8601 duration with full nanosecond precision.
     */
    ISO_8601,
    /**
     * Total hours, component minutes and seconds; at least two digits per
     * field.
     */
    HH_MM_SS,
    /**
     * Total hours, component minutes, seconds and truncated milliseconds.
     */
    HH_MM_SS_SSS,
    /**
     * Total days and component hours, minutes and seconds.
     */
    DD_HH_MM_SS,
    /**
     * Compact English units, for example 1d 3h 15m 30s.
     */
    COMPACT,
    /**
     * Abbreviated English units, with singular and plural forms.
     */
    SHORT,
    /**
     * Full English unit names, with singular and plural forms.
     */
    LONG,
    /**
     * Total whole seconds, without grouping separators.
     */
    TOTAL_SECONDS,
    /**
     * Total whole milliseconds, without grouping separators or long overflow.
     */
    TOTAL_MILLISECONDS
}
