/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.towermarsh.opendata.foundation.ApplicationIdentity;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * Regression coverage for HttpDownloadOptions.
 *
 * @author Terry Curran
 * @version 4.5.0
 */
class HttpDownloadOptionsTest {

    /**
     * Checks stable default settings and rejection of invalid options.
     */
    @Test
    void validatesOptions() {
        var options = HttpDownloadOptions.defaults();
        assertEquals(Duration.ofSeconds(20), options.connectTimeout());
        assertEquals(Duration.ofMinutes(3), options.requestTimeout());
        assertEquals(ApplicationIdentity.current().userAgent(), options.userAgent());
        assertEquals(250L * 1024 * 1024, options.maximumBytes());
        assertThrows(IllegalArgumentException.class, () -> new HttpDownloadOptions(
                Duration.ZERO, Duration.ofSeconds(1), "agent", true, 0));
        assertThrows(IllegalArgumentException.class, () -> new HttpDownloadOptions(
                Duration.ofSeconds(1), Duration.ZERO, "agent", true, 0));
        assertThrows(IllegalArgumentException.class, () -> new HttpDownloadOptions(
                Duration.ofSeconds(1), Duration.ofSeconds(1), "", true, 0));
        assertThrows(IllegalArgumentException.class, () -> new HttpDownloadOptions(
                Duration.ofSeconds(1), Duration.ofSeconds(1), "agent", true, -1));
    }
}
