/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.download;

import com.towermarsh.opendata.foundation.ApplicationIdentity;
import com.towermarsh.opendata.config.model.HttpTimeoutProperty;
import java.time.Duration;
import java.util.Objects;

/**
 * Immutable HTTP download settings.
 *
 * @param connectTimeout connection timeout
 * @param requestTimeout complete request timeout
 * @param userAgent HTTP user agent
 * @param overwrite whether an existing destination may be replaced
 * @param maximumBytes maximum accepted response size, or zero for unlimited
 *
 * @author Terry Curran
 * @version 4.5.0
 */
public record HttpDownloadOptions(
        Duration connectTimeout,
        Duration requestTimeout,
        String userAgent,
        boolean overwrite,
        long maximumBytes) {

    /**
     * Validates and normalises record components.
     *
     * @param connectTimeout connection timeout
     * @param requestTimeout complete request timeout
     * @param userAgent HTTP user agent
     * @param overwrite whether an existing destination may be replaced
     * @param maximumBytes maximum accepted response size, or zero for unlimited
     */
    public HttpDownloadOptions {
        Objects.requireNonNull(connectTimeout, "connectTimeout");
        Objects.requireNonNull(requestTimeout, "requestTimeout");
        Objects.requireNonNull(userAgent, "userAgent");
        if (connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("connectTimeout must be positive");
        }
        if (requestTimeout.isZero() || requestTimeout.isNegative()) {
            throw new IllegalArgumentException("requestTimeout must be positive");
        }
        if (userAgent.isBlank()) {
            throw new IllegalArgumentException("userAgent must not be blank");
        }
        if (maximumBytes < 0) {
            throw new IllegalArgumentException("maximumBytes must be zero or positive");
        }
    }

    /**
     * Download options
     *
     * @return results
     */
    public static HttpDownloadOptions defaults() {
        return new HttpDownloadOptions(
                Duration.ofSeconds(20),
                HttpTimeoutProperty.REQUEST_TIMEOUT.defaultValue(),
                ApplicationIdentity.current().userAgent(),
                true,
                250L * 1024L * 1024L);
    }
}
