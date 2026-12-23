/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.6.0
 */
class OpenMeteoResponseValidatorTest {
    /** Weather API response validator exercised by the tests. */
    private final OpenMeteoResponseValidator validator = new OpenMeteoResponseValidator();

    /**
     * Verifies that the implementation returns response when daily arrays have matching lengths.
     */
    @Test
    void returnsResponseWhenDailyArraysHaveMatchingLengths()  {
        var response = response(List.of(BigDecimal.ONE));
        assertSame(response, validator.validate(response));
    }

    /**
     * Verifies that the implementation rejects mismatched daily array lengths.
     */
    @Test
    void rejectsMismatchedDailyArrayLengths() {
        var response = response(List.of());
        assertThrows(IllegalArgumentException.class, () -> validator.validate(response));
    }

    /**
     * Response.
     *
     * @param weatherCodes weather codes
     * @return result of response
     */
    private static OpenMeteoResponse response( List<BigDecimal> weatherCodes) {
        return new OpenMeteoResponse(
                new BigDecimal("51.5"),
                new BigDecimal("-0.1"),
                "Europe/London",
                new OpenMeteoResponse.Daily(
                        List.of("2026-01-01"),
                        List.of(new BigDecimal("5.0")),
                        List.of(new BigDecimal("1.0")),
                        List.of(new BigDecimal("3.0")),
                        List.of("2026-01-01T08:00"),
                        List.of("2026-01-01T16:00"),
                        List.of(new BigDecimal("28800.0")),
                        weatherCodes));
    }
}
