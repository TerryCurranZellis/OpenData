/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Shared data conversion, normalisation and validation for configuration and
 * records.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class DataValues {

    /** UK thousands grouping with optional fractional digits and exponent. */
    private static final Pattern GROUPED_DECIMAL = Pattern.compile(
            "[+-]?[0-9]{1,3}(?:,[0-9]{3})++(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");

    /**
     * Prevents instantiation.
     */
    private DataValues() {
        // Utility class.
    }

    /**
     * Requires non-blank text and returns its trimmed form.
     *
     * @param value value to validate
     * @param name field name used in error messages
     * @return trimmed value
     */
    public static String requireText(String value, String name) {
        return requireText(value, name, Integer.MAX_VALUE);
    }

    /**
     * Requires non-blank text no longer than the supplied maximum.
     *
     * @param value value to validate
     * @param name field name used in error messages
     * @param maximumLength maximum permitted length
     * @return trimmed value
     */
    public static String requireText(String value, String name, int maximumLength) {
        Objects.requireNonNull(name, "name");
        if (maximumLength < 1) {
            throw new IllegalArgumentException("maximumLength must be positive");
        }
        var result = requireTrimmedNonBlank(value, name + " must not be blank");
        if (result.length() > maximumLength) {
            throw new IllegalArgumentException(
                    name + " must not exceed " + maximumLength + " characters");
        }
        return result;
    }

    /**
     * Requires a positive duration.
     *
     * @param value duration to validate
     * @param name field name used in error messages
     * @return validated duration
     */
    public static Duration requirePositive(Duration value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(name + " must be positive");
        }
        return value;
    }

    /**
     * Requires a non-negative integer.
     *
     * @param value value to validate
     * @param name field name used in error messages
     * @return validated value
     */
    public static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
        return value;
    }

    /**
     * Requires an integer within an inclusive range.
     *
     * @param value value to validate
     * @param minimum inclusive minimum
     * @param maximum inclusive maximum
     * @param name field name used in error messages
     * @return validated value
     */
    public static int requireRange(
            int value,
            int minimum,
            int maximum,
            String name) {
        requireRange((long) value, minimum, maximum, name);
        return value;
    }

    /**
     * Requires a long integer within an inclusive range.
     *
     * @param value value to validate
     * @param minimum inclusive minimum
     * @param maximum inclusive maximum
     * @param name field name used in error messages
     * @return validated value
     * @throws IllegalArgumentException if the bounds or value are invalid
     * @since 4.6.0
     */
    public static long requireRange(long value, long minimum, long maximum, String name) {
        if (minimum > maximum) {
            throw new IllegalArgumentException("minimum must not exceed maximum");
        }
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                    name + " must be between " + minimum + " and " + maximum);
        }
        return value;
    }

    /**
     * Requires a finite floating-point value, rejecting NaN and infinities.
     *
     * @param value value to validate
     * @param name field name used in error messages
     * @return validated value
     * @throws IllegalArgumentException if the value is not finite
     * @since 4.6.0
     */
    public static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number");
        }
        return value;
    }

    /**
     * Parses exact decimal text with optional UK thousands separators.
     * Unformatted input uses the BigDecimal grammar. Comma-grouped input
     * requires groups of three digits and at least one fractional digit
     * after a decimal point, if present. A sign and exponent are permitted.
     * The caller owns whitespace, currency symbols and missing-value policy.
     *
     * @param value non-null decimal token, without surrounding whitespace
     * @return original decimal value without binary conversion or rounding
     * @throws NumberFormatException if the token or grouping is invalid
     * @throws NullPointerException if the token is null
     * @since 4.6.0
     */
    public static BigDecimal parseGroupedDecimal(String value) {
        Objects.requireNonNull(value, "value");
        if (value.indexOf(',') < 0) {
            return new BigDecimal(value);
        }
        if (!GROUPED_DECIMAL.matcher(value).matches()) {
            throw new NumberFormatException("Invalid digit grouping");
        }
        return new BigDecimal(value.replace(",", ""));
    }

    /**
     * Validates a SQL Server DECIMAL or NUMERIC precision and scale definition.
     *
     * @param precision total permitted digits, from 1 to 38
     * @param scale fractional digits, from zero to precision
     * @throws IllegalArgumentException if the definition is invalid
     * @since 4.6.0
     */
    public static void requireDecimalDefinition(int precision, int scale) {
        requireRange(precision, 1, 38, "precision");
        requireRange(scale, 0, precision, "scale");
    }

    /**
     * Requires an exact fit in a SQL Server DECIMAL or NUMERIC column and
     * returns the value at the specified scale. Trailing zeroes may be removed
     * or appended, but no significant digit is discarded and no rounding
     * occurs. Negative and zero values are permitted; domain restrictions
     * and nullable-value handling belong to the caller.
     *
     * @param value non-null decimal to validate
     * @param precision total permitted digits, from 1 to 38
     * @param scale fractional digits, from zero to precision
     * @param name field name used in error messages
     * @return exact value normalised to the destination scale
     * @throws IllegalArgumentException if the definition or value is invalid
     * @since 4.6.0
     */
    public static BigDecimal requirePrecisionAndScale(BigDecimal value, int precision, int scale, String name) {
        requireDecimalDefinition(precision, scale);
        requireValue(value, name);
        if (value.signum() == 0) {
            return BigDecimal.ZERO.setScale(scale);
        }
        // Check the integral width before scaling, including extreme exponents.
        if ((long) value.precision() - value.scale() > precision - scale) {
            throw new IllegalArgumentException(name + " exceeds DECIMAL(" + precision + "," + scale + ") precision");
        }
        var exact = value.stripTrailingZeros();
        if (exact.scale() > scale) {
            throw new IllegalArgumentException(name + " exceeds DECIMAL(" + precision + "," + scale + ") scale");
        }
        return exact.setScale(scale, RoundingMode.UNNECESSARY);
    }


    /**
     * Requires a finite decimal number within an inclusive range.
     * Infinite bounds are permitted; NaN bounds are invalid.
     *
     * @param value value to validate
     * @param minimum inclusive minimum
     * @param maximum inclusive maximum
     * @param name field name used in error messages
     * @return validated value
     */
    public static double requireRange(
            double value,
            double minimum,
            double maximum,
            String name) {
        requireFinite(value, name);
        if (Double.isNaN(minimum) || Double.isNaN(maximum)) {
            throw new IllegalArgumentException("range bounds must not be NaN");
        }
        if (minimum > maximum) {
            throw new IllegalArgumentException("minimum must not exceed maximum");
        }
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                    name + " must be between " + minimum + " and " + maximum);
        }
        return value;
    }

    /**
     * Requires the start date not to be after the end date.
     *
     * @param startDate inclusive start date
     * @param endDate inclusive end date
     * @param name range name used in error messages
     */
    public static void requireDateOrder(
            LocalDate startDate,
            LocalDate endDate,
            String name) {
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(name + " start date must not be after its end date");
        }
    }

    /**
     * Requires a non-null value, reporting a validation error with its field
     * name.
     *
     * @param <T> value type
     * @param value candidate value
     * @param description field description
     * @return the supplied non-null value
     * @throws IllegalArgumentException when the value is null
     * @since 4.4.0
     */
    public static <T> T requireValue(T value, String description) {
        return require(value, candidate -> true, description + " must not be null");
    }

    /**
     * Requires a non-null value satisfying a predicate without normalising it.
     *
     * @param <T> value type
     * @param value candidate value
     * @param predicate validation condition
     * @param message validation failure message
     * @return original validated value
     * @throws IllegalArgumentException when the value is null or fails the
     * predicate
     * @throws NullPointerException when the predicate is null
     * @since 4.5.0
     */
    public static <T> T require(T value, Predicate<? super T> predicate, String message) {
        Objects.requireNonNull(predicate, "predicate");
        if (value == null || !predicate.test(value)) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    /**
     * Adds a key to the set of seen keys, raising the caller's checked
     * validation error on duplicates.
     *
     * @param <K> key type
     * @param <E> validation exception type
     * @param seen keys already observed
     * @param key candidate key
     * @param duplicateError factory for a duplicate-key exception
     * @throws E if the key was already observed
     * @since 4.4.0
     */
    public static <K, E extends Exception> void requireUnique(Set<K> seen,
            K key, Function<? super K, ? extends E> duplicateError) throws E {
        if (!seen.add(key)) {
            throw duplicateError.apply(key);
        }
    }

    /**
     * Requires non-blank text without altering any of its characters. Use for
     * passwords and other values with significant whitespace.
     *
     * @param value candidate text
     * @param message validation failure message
     * @return unchanged text
     * @throws IllegalArgumentException if the text is null or blank
     * @since 4.5.1
     */
    public static String requireNonBlank(String value, String message) {
        return require(value, text -> !text.isBlank(), message);
    }

    /**
     * Returns text unchanged when present and not Unicode-blank. Unlike
     * {@link #trimmedNonEmpty(String)}, this tests blankness before
     * normalisation.
     *
     * @param value nullable candidate text
     * @return original non-blank text, or empty
     * @since 4.5.1
     */
    public static Optional<String> nonBlankText(String value) {
        return Optional.ofNullable(value).filter(text -> !text.isBlank());
    }

    /**
     * Validates non-blank text before applying legacy trim normalisation.
     *
     * @param value candidate text
     * @param message validation failure message
     * @return trimmed text
     * @since 4.5.0
     */
    public static String requireTrimmedNonBlank(String value, String message) {
        return requireNonBlank(value, message).trim();
    }

    /**
     * Requires non-null text and checks emptiness after legacy trimming.
     *
     * @param value candidate text
     * @param name field name for null diagnostics
     * @param message validation failure message
     * @return trimmed text
     * @since 4.5.0
     */
    public static String requireTrimmedNonEmpty(String value, String name, String message) {
        return require(Objects.requireNonNull(value, name).trim(),
                text -> !text.isEmpty(), message);
    }

    /**
     * Normalises and validates a previously checked SHA-256 digest.
     *
     * @param value non-null digest text
     * @param message validation failure message
     * @return lowercase hexadecimal digest
     * @since 4.5.0
     */
    public static String requireSha256(String value, String message) {
        var normalised = value.toLowerCase(Locale.ROOT);
        return require(normalised, text -> text.matches("[0-9a-f]{64}"), message);
    }

    /**
     * Recognises the supported boolean aliases without imposing a missing-value
     * policy.
     *
     * @param value non-null property text
     * @return parsed boolean, or empty for an unsupported token
     */
    public static Optional<Boolean> booleanValue(String value) {
        return switch (Objects.requireNonNull(value, "value").trim().toLowerCase(Locale.ROOT)) {
            case "true", "yes", "1", "on" ->
                Optional.of(true);
            case "false", "no", "0", "off" ->
                Optional.of(false);
            default ->
                Optional.empty();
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
     * Returns trimmed text when it is not empty after trimming. Unlike isBlank,
     * this retains non-ASCII whitespace not removed by trim.
     *
     * @param value nullable property text
     * @return optional trimmed text
     */
    public static Optional<String> trimmedNonEmpty(String value) {
        return Optional.ofNullable(value).map(String::trim).filter(text -> !text.isEmpty());
    }

    /**
     * Converts supplied text while preserving the caller's error context. Input
     * normalisation and missing-value policy belong to the caller.
     *
     * @param <T> converted type
     * @param <E> translated exception type
     * @param value supplied text
     * @param parser conversion operation
     * @param invalid exception translator
     * @return converted value
     * @throws E if the conversion fails
     * @since 4.5.0
     */
    public static <T, E extends Exception> T parse(String value, Parser<? extends T> parser,
            Function<? super Exception, ? extends E> invalid) throws E {
        Objects.requireNonNull(parser, "parser");
        Objects.requireNonNull(invalid, "invalid");
        try {
            return parser.parse(value);
        } catch (Exception exception) {
            throw invalid.apply(exception);
        }
    }

    /**
     * A conversion that may report a checked failure.
     *
     * @param <T> converted type
     * @since 4.5.0
     * @version 4.5.1
     */
    @FunctionalInterface
    public interface Parser<T> {

        /**
         * Converts supplied text.
         *
         * @param value text to convert
         * @return converted value
         * @throws Exception if conversion fails
         */
        T parse(String value) throws Exception;
    }
}
