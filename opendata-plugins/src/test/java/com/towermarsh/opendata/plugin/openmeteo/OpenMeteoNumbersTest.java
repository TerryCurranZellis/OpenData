/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the shared Open-Meteo numeric boundary and conversion policy.
 *
 * @author Terry Curran
 * @since 4.6.0
 * @version 4.6.0
 */
class OpenMeteoNumbersTest {

    /** Checks geographic bounds and exact coordinate scale. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesCoordinates() {
        assertEquals(new BigDecimal("90.000000"), OpenMeteoNumbers.latitude(new BigDecimal("90")));
        assertEquals(new BigDecimal("-180.000000"), OpenMeteoNumbers.longitude(new BigDecimal("-180")));
        assertEquals(new BigDecimal("51.674304"), OpenMeteoNumbers.latitude(new BigDecimal("51.67430400")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.latitude(new BigDecimal("90.000001")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.longitude(new BigDecimal("-180.000001")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.latitude(new BigDecimal("51.6743041")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.latitude(null));
    }

    /** Checks temperature scale and signed values. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesTemperatures() {
        assertEquals(new BigDecimal("-12.34"), OpenMeteoNumbers.temperature(new BigDecimal("-12.3400"), "temperature"));
        assertEquals(new BigDecimal("0.00"), OpenMeteoNumbers.temperature(BigDecimal.ZERO, "temperature"));
        assertThrows(IllegalArgumentException.class,
                () -> OpenMeteoNumbers.temperature(new BigDecimal("10000"), "temperature"));
        assertThrows(IllegalArgumentException.class,
                () -> OpenMeteoNumbers.temperature(new BigDecimal("0.001"), "temperature"));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.temperature(null, "temperature"));
    }

    /** Checks nearest-minute conversion and bounds. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void convertsDaylightSeconds() {
        assertEquals(0, OpenMeteoNumbers.daylightMinutes(BigDecimal.ZERO));
        assertEquals(0, OpenMeteoNumbers.daylightMinutes(new BigDecimal("29.999")));
        assertEquals(1, OpenMeteoNumbers.daylightMinutes(new BigDecimal("30")));
        assertEquals(2, OpenMeteoNumbers.daylightMinutes(new BigDecimal("90")));
        assertEquals(1440, OpenMeteoNumbers.daylightMinutes(new BigDecimal("86400")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.daylightMinutes(new BigDecimal("-0.001")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.daylightMinutes(new BigDecimal("86400.001")));
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.daylightMinutes(null));
    }

    /** Rejects fractional and out-of-range codes while retaining unknown integral codes. */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void validatesWeatherCodes() {
        assertEquals(0, OpenMeteoNumbers.weatherCode(BigDecimal.ZERO));
        assertEquals(95, OpenMeteoNumbers.weatherCode(new BigDecimal("95.00")));
        assertEquals(999, OpenMeteoNumbers.weatherCode(new BigDecimal("999")));
        for (var value : List.of("-1", "1.5", "1000", "2147483648")) {
            assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.weatherCode(new BigDecimal(value)));
        }
        assertThrows(IllegalArgumentException.class, () -> OpenMeteoNumbers.weatherCode(null));
    }
}
