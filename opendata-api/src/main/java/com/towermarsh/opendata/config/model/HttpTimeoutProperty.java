/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.config.model;

import static com.towermarsh.opendata.foundation.DurationConstants.THIRTY_SECONDS;
import static com.towermarsh.opendata.foundation.DurationConstants.THREE_MINUTES;
import java.time.Duration;
import java.util.List;

/**
 * Canonical HTTP timeout properties, defaults and supported legacy keys.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public enum HttpTimeoutProperty {

    /**
     * Maximum time allowed to establish a connection.
     */
    CONNECT_TIMEOUT(THIRTY_SECONDS, "http.connect-timeout",
            "download.connect-timeout", "http.connect-timeout-seconds", "connect-timeout-seconds"),
    /**
     * Maximum time allowed for a request.
     */
    REQUEST_TIMEOUT(THREE_MINUTES, "http.request-timeout",
            "download.request-timeout", "http.request-timeout-seconds", "request-timeout-seconds");

    /** Framework fallback duration when no configured timeout is supplied. */
    private final Duration defaultValue;
    /** Immutable property keys in descending precedence, with the canonical key first. */
    private final List<String> keys;

    /**
     * Associates a canonical timeout with its default and accepted property
     * keys.
     *
     * @param defaultValue default timeout
     * @param keys canonical and legacy property keys in resolution order
     */
    HttpTimeoutProperty(Duration defaultValue, String... keys) {
        this.defaultValue = defaultValue;
        this.keys = List.of(keys);
    }

    /**
     * Returns the canonical property key.
     *
     * @return canonical key
     */
    public String key() {
        return keys.getFirst();
    }

    /**
     * Returns recognised keys in descending precedence within a configuration
     * layer.
     *
     * @return immutable keys, canonical first
     */
    public List<String> keys() {
        return keys;
    }

    /**
     * Returns the framework default for plugins without an explicit override.
     *
     * @return positive default duration
     */
    public Duration defaultValue() {
        return defaultValue;
    }

    /**
     * Parses a canonical ISO-8601 duration or a legacy seconds value.
     *
     * @param key recognised property key
     * @param value non-blank textual value
     * @return positive duration
     */
    public Duration parse(String key, String value) {
        if (!keys.contains(key)) {
            throw new IllegalArgumentException("Unrecognised HTTP timeout property: " + key);
        }
        var duration = key.endsWith("-seconds")
                ? Duration.ofSeconds(Long.parseLong(value.trim()))
                : Duration.parse(value.trim());
        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("HTTP timeout must be positive: " + key);
        }
        return duration;
    }
}
