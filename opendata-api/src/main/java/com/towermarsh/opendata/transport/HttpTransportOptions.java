/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.transport;

import com.towermarsh.opendata.foundation.DataValues;
import com.towermarsh.opendata.foundation.HttpRetryPolicy;
import java.time.Duration;
import java.util.Objects;

/**
 * Connection, redirect, retry and response acceptance policy for one GET.
 *
 * @param connectTimeout connection timeout
 * @param retryPolicy bounded retry policy
 * @param followRedirects whether normal redirects are followed (never HTTPS to
 * HTTP)
 * @param httpsOnly whether both requested and final URI must be HTTPS
 * @param requireStatus200 whether to reject successful statuses other than 200
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public record HttpTransportOptions(
        Duration connectTimeout,
        HttpRetryPolicy retryPolicy,
        boolean followRedirects,
        boolean httpsOnly,
        boolean requireStatus200) {

    /**
     * Validates transport settings.
     */
    public HttpTransportOptions {
        DataValues.requirePositive(connectTimeout, "connectTimeout");
        Objects.requireNonNull(retryPolicy, "retryPolicy");
    }

    /**
     * Standard downloads accept 2xx responses and normal redirects.
     *
     * @param timeout connection timeout
     * @param retryPolicy bounded retry policy
     * @return standard policy
     */
    public static HttpTransportOptions standard(Duration timeout, HttpRetryPolicy retryPolicy) {
        return new HttpTransportOptions(timeout, retryPolicy, true, false, false);
    }

    /**
     * Requests that do not follow redirects, preserving the existing Open-Meteo
     * policy.
     *
     * @param timeout connection timeout
     * @param retryPolicy bounded retry policy
     * @return no-redirect policy
     */
    public static HttpTransportOptions withoutRedirects(Duration timeout, HttpRetryPolicy retryPolicy) {
        return new HttpTransportOptions(timeout, retryPolicy, false, false, false);
    }

    /**
     * Secure dataset retrieval accepts only HTTPS and HTTP 200.
     *
     * @param timeout connection timeout
     * @param retryPolicy bounded retry policy
     * @return secure policy
     */
    public static HttpTransportOptions secure(Duration timeout, HttpRetryPolicy retryPolicy) {
        return new HttpTransportOptions(timeout, retryPolicy, true, true, true);
    }
}
