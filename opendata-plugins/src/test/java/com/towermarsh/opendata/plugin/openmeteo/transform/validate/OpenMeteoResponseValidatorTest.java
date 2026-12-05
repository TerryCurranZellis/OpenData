/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.plugin.openmeteo.transform.validate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.towermarsh.opendata.plugin.openmeteo.transform.OpenMeteoResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * @author Terry Curran
 * @version 4.4.0
 */
class OpenMeteoResponseValidatorTest {
    private final OpenMeteoResponseValidator validator = new OpenMeteoResponseValidator();

    /**
     * Verifies that the implementation returns response when daily arrays have matching lengths.
     */
    @Test
    void returnsResponseWhenDailyArraysHaveMatchingLengths()  {
        var response = response(List.of(1));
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
    private static OpenMeteoResponse response(final List<Integer> weatherCodes) {
        return new OpenMeteoResponse(
                51.5,
                -0.1,
                "Europe/London",
                new OpenMeteoResponse.Daily(
                        List.of("2026-01-01"),
                        List.of(5.0),
                        List.of(1.0),
                        List.of(3.0),
                        List.of("2026-01-01T08:00"),
                        List.of("2026-01-01T16:00"),
                        List.of(28_800.0),
                        weatherCodes));
    }
}
