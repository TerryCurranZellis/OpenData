/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Shared, dependency-free property text conversion rules.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.5.0
 */
public final class PropertyParsers {

    private PropertyParsers() {
        // Utility class.
    }

    /**
     * Recognises the supported boolean aliases without imposing a missing-value policy.
     *
     * @param value non-null property text
     * @return parsed boolean, or empty for an unsupported token
     */
    public static Optional<Boolean> booleanValue(String value) {
        return switch (Objects.requireNonNull(value, "value").trim().toLowerCase(Locale.ROOT)) {
            case "true", "yes", "1", "on" -> Optional.of(true);
            case "false", "no", "0", "off" -> Optional.of(false);
            default -> Optional.empty();
        };
    }

    /**
     * Parses a supported boolean alias.
     *
     * @param value property text
     * @return parsed boolean
     * @throws IllegalArgumentException for unsupported tokens
     */
    public static boolean parseBoolean(String value) {
        return booleanValue(value).orElseThrow(
                () -> new IllegalArgumentException("Unsupported boolean value"));
    }

    /**
     * Returns trimmed text when it is not empty after trimming.
     * Unlike isBlank, this retains non-ASCII whitespace not removed by trim.
     *
     * @param value nullable property text
     * @return optional trimmed text
     */
    public static Optional<String> trimmedNonEmpty(String value) {
        return Optional.ofNullable(value).map(String::trim).filter(text -> !text.isEmpty());
    }
}
