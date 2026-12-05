/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform.model;

import java.time.LocalDate;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class DailyWeatherRecordTest {

    /**
     * Returns the valid.
     *
     * @return result of valid
     */
    private DailyWeatherRecord valid() {
        return new DailyWeatherRecord(LocalDate.of(2026, 7, 24), "Home", 51.6207, -1.1098,
                10.2, 22.5, 16.3, LocalTime.of(5, 12), LocalTime.of(21, 3), 951, 1, "Mainly clear");
    }

    /**
     * Verifies that the implementation accepts valid observation.
     */
    @Test
    void acceptsValidObservation() {
        assertEquals("Home", valid().locationName());
    }

    /**
     * Verifies that the implementation rejects blank location.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsBlankLocation() {
        assertThrows(IllegalArgumentException.class, ()
                -> new DailyWeatherRecord(LocalDate.now(), " ", 0, 0, 0, 0, 0, LocalTime.NOON, LocalTime.NOON, 0, 0, "Clear"));
    }

    /**
     * Verifies that the implementation rejects invalid latitude.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidLatitude() {
        assertThrows(IllegalArgumentException.class, ()
                -> new DailyWeatherRecord(LocalDate.now(), "X", 91, 0, 0, 0, 0, LocalTime.NOON, LocalTime.NOON, 0, 0, "Clear"));
    }

    /**
     * Verifies that the implementation rejects invalid longitude.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsInvalidLongitude() {
        assertThrows(IllegalArgumentException.class, ()
                -> new DailyWeatherRecord(LocalDate.now(), "X", 0, 181, 0, 0, 0, LocalTime.NOON, LocalTime.NOON, 0, 0, "Clear"));
    }

    /**
     * Verifies that the implementation rejects negative daylight.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void rejectsNegativeDaylight() {
        assertThrows(IllegalArgumentException.class, ()
                -> new DailyWeatherRecord(LocalDate.now(), "X", 0, 0, 0, 0, 0, LocalTime.NOON, LocalTime.NOON, -1, 0, "Clear"));
    }
}
