/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import java.nio.charset.Charset;
import static com.towermarsh.opendata.foundation.NumberFormatter.formatInteger;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javax.net.ssl.SSLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared JDK HTTP GET execution, transient retries and safe network diagnostics.
 * Streaming responses are retried only before a successful body is returned.
 * Local file operations and provider parsing remain outside the retry boundary.
 *
 * @author Terry Curran
 * @since 4.5.0
 * @version 4.6.0
 */
public final class HttpRequests {

    /** Class logger for shared HTTP retry diagnostics. */
    private static final Logger LOGGER = Logger.getLogger(HttpRequests.class.getName());

    /** Prevents instantiation of this utility class. */
    private HttpRequests() {
    }

    /**
     * HTTP parameter grammar, including quoted values containing semicolons.
     * Parse parameters consecutively rather than matching charset text inside
     * an unrelated quoted parameter.
     */
    private static final Pattern CONTENT_PARAMETER = Pattern.compile(
            ";\\s*([!#$%&'*+.^_\u0060|~0-9A-Za-z-]+)\\s*=\\s*(\"(?:[^\"\\\\\\r\\n]|\\\\.)*\"|[^;\\s\"]+)\\s*(?=;|$)");

    /**
     * Decodes an accepted network JSON response under its fixed UTF-8 contract.
     * An optional UTF-8 BOM is accepted for interoperability. Contradictory or
     * invalid HTTP charset declarations fail; no host fallback or replacement
     * decoding is used. Media-type validation and JSON syntax belong to the
     * caller. Failure is outside the HTTP retry boundary.
     *
     * @param response accepted byte response
     * @return strictly decoded JSON text
     * @throws IOException if the charset declaration or body is invalid
     * @since 4.6.0
     */
    public static String decodeJsonUtf8(HttpResponse<byte[]> response) throws IOException {
        Objects.requireNonNull(response, "response");
        var host = destination(response.uri());
        var declared = responseCharset(response);
        if (declared.isPresent() && !StandardCharsets.UTF_8.equals(declared.orElseThrow())) {
            throw new IOException("Non-UTF-8 charset declared for JSON from " + host);
        }
        LOGGER.log(Level.FINE, "JSON from {0}: UTF-8 ({1})",
                new Object[]{host, declared.isPresent() ? "HTTP declaration" : "JSON interchange contract"});
        try {
            return TextEncoding.decodeUtf8(response.body());
        } catch (IOException exception) {
            throw new IOException("Invalid UTF-8 JSON encoding from " + host, exception);
        }
    }

    /**
     * Resolves explicit HTTP charset declarations across all Content-Type
     * fields, rejecting unsupported, malformed or conflicting parameters.
     *
     * @param response accepted response
     * @return declared charset, or empty when absent
     * @throws IOException if declarations are invalid
     * @since 4.6.0
     */
    public static Optional<Charset> responseCharset(HttpResponse<?> response) throws IOException {
        Charset declared = null;
        for (var contentType : response.headers().allValues("Content-Type")) {
            var current = contentTypeCharset(contentType);
            if (current.isPresent()) {
                if (declared != null && !declared.equals(current.orElseThrow())) {
                    throw new IOException("Conflicting HTTP charset declarations");
                }
                declared = current.orElseThrow();
            }
        }
        return Optional.ofNullable(declared);
    }

    /**
     * Parses charset parameters without interpreting text inside unrelated
     * quoted parameters. No untrusted header text is included in errors.
     *
     * @param contentType media type and parameters
     * @return declared charset, or empty when absent
     * @throws IOException if declarations are invalid
     * @since 4.6.0
     */
    public static Optional<Charset> contentTypeCharset(String contentType) throws IOException {
        var position = contentType.indexOf(';');
        Charset declared = null;
        while (position >= 0 && position < contentType.length()) {
            var parameter = CONTENT_PARAMETER.matcher(contentType).region(position, contentType.length());
            if (!parameter.lookingAt()) {
                throw new IOException("Malformed Content-Type parameter");
            }
            if ("charset".equalsIgnoreCase(parameter.group(1))) {
                var value = parameter.group(2);
                if (value.startsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                Charset current;
                try {
                    current = Charset.forName(value);
                } catch (IllegalArgumentException exception) {
                    throw new IOException("Invalid charset declaration");
                }
                if (declared != null && !declared.equals(current)) {
                    throw new IOException("Conflicting charset parameters");
                }
                declared = current;
            }
            position = parameter.end();
        }
        return Optional.ofNullable(declared);
    }

    /**
     * Sends a GET using bounded retries and returns a successful response.
     * A returned streaming body is owned by the caller.
     *
     * @param <T> response body type
     * @param client configured HTTP client
     * @param request repeatable GET request
     * @param handler response body handler
     * @param policy retry policy
     * @return successful response
     * @throws IOException on HTTP or transport failure
     * @throws InterruptedException if interrupted, with interrupt flag restored
     */
    public static <T> HttpResponse<T> send(HttpClient client, HttpRequest request,
            HttpResponse.BodyHandler<T> handler, HttpRetryPolicy policy)
            throws IOException, InterruptedException {
        Objects.requireNonNull(client, "client");
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(handler, "handler");
        Objects.requireNonNull(policy, "policy");
        if (!"GET".equals(request.method())) {
            throw new IllegalArgumentException("Shared retry execution requires a GET request");
        }
        var host = destination(request.uri());
        try {
            for (var attempt = 1; ; attempt++) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("HTTP request interrupted for " + host);
                }
                HttpResponse<T> response;
                try {
                    response = client.send(request, handler);
                } catch (IOException exception) {
                    var failure = classify(exception);
                    if (!failure.retryable || attempt >= policy.maxAttempts()) {
                        throw new IOException(describeFailure(request.uri(), exception)
                                + " (attempt " + attempt + ")", exception);
                    }
                    pause(host, failure.description, attempt, policy, policy.delayAfter(attempt));
                    continue;
                }
                var status = response.statusCode();
                if (status >= 200 && status < 300) {
                    return response;
                }
                var error = new IOException("HTTP " + status + " from " + destination(response.uri())
                        + " (attempt " + attempt + ")");
                // Close an unconsumed streaming response before retrying or failing.
                if (response.body() instanceof InputStream stream) {
                    try {
                        stream.close();
                    } catch (IOException exception) {
                        error.addSuppressed(exception);
                    }
                }
                if (!retryableStatus(status) || attempt >= policy.maxAttempts()) {
                    throw error;
                }
                var minimumDelay = retryAfter(response).orElse(Duration.ZERO);
                if (minimumDelay.compareTo(HttpRetryPolicy.MAX_DELAY) > 0) {
                    throw new IOException(error.getMessage() + "; Retry-After exceeds the configured retry bound", error);
                }
                pause(host, "HTTP " + status, attempt, policy, policy.delayAfter(attempt, minimumDelay));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw exception;
        }
    }

    /**
     * Describes the failure without including URI credentials, path or query.
     *
     * @param uri requested URI
     * @param failure transport or I/O failure
     * @return safe host and classified failure message
     */
    public static String describeFailure(URI uri, Throwable failure) {
        return classify(failure).description + " for " + destination(uri);
    }

    /**
     * Returns a destination host and optional explicit port, without credentials.
     *
     * @param uri request URI
     * @return safe destination
     */
    public static String destination(URI uri) {
        var host = Objects.requireNonNull(uri, "uri").getHost();
        if (host == null) {
            return "unknown host";
        }
        return uri.getPort() < 0 ? host : host + ":" + uri.getPort();
    }

    /**
     * Determines whether an HTTP response status permits another attempt.
     * @param status HTTP response status code
     * @return true for a recognised transient failure status
     */
    private static boolean retryableStatus(int status) {
        return switch (status) {
            case 408, 429, 500, 502, 503, 504 -> true;
            default -> false;
        };
    }

    /**
     * Interprets Retry-After as seconds or an HTTP date.
     * @param response response supplying the optional header
     * @return non-negative delay, or empty if absent or invalid
     */
    private static Optional<Duration> retryAfter(HttpResponse<?> response) {
        return response.headers().firstValue("Retry-After").flatMap(value -> {
            try {
                var seconds = Long.parseLong(value.trim());
                return Optional.of(Duration.ofSeconds(Math.max(0, seconds)));
            } catch (NumberFormatException ignored) {
                try {
                    var date = DateTimeParsers.parseHttpDate(value.trim());
                    var delay = Duration.between(java.time.Instant.now(), date.toInstant());
                    return Optional.of(delay.isNegative() ? Duration.ZERO : delay);
                } catch (java.time.DateTimeException invalid) {
                    return Optional.empty();
                }
            }
        });
    }

    /**
     * Logs a retry and waits for the selected delay.
     * @param host diagnostic destination
     * @param reason failure description
     * @param attempt completed attempt number
     * @param policy retry policy
     * @param delay interval before the next attempt
     * @throws InterruptedException if the wait is interrupted
     */
    private static void pause(String host, String reason, int attempt, HttpRetryPolicy policy,
            Duration delay) throws InterruptedException {
        LOGGER.log(Level.WARNING,
                "HTTP request to {0} failed ({1}); retrying after {2} ms (attempt {3} of {4})",
                new Object[]{host, reason, formatInteger(delay.toMillis()), formatInteger(attempt + 1),
                    formatInteger(policy.maxAttempts())});
        Thread.sleep(delay);
    }

    /**
     * Classifies a failure by inspecting its cause chain without following cycles.
     * @param exception failure to classify
     * @return diagnostic category and associated retry eligibility
     */
    private static Failure classify(Throwable exception) {
        var visited = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        var result = Failure.IO;
        for (var cause = Objects.requireNonNull(exception, "failure");
                cause != null && visited.add(cause); cause = cause.getCause()) {
            if (cause instanceof InterruptedException) {
                return Failure.INTERRUPTED;
            }
            if (cause instanceof SSLException) {
                return Failure.TLS;
            }
            if (cause instanceof UnknownHostException || cause instanceof UnresolvedAddressException) {
                result = Failure.DNS;
            } else if (result != Failure.DNS) {
                if (cause instanceof HttpConnectTimeoutException) {
                    result = Failure.CONNECT_TIMEOUT;
                } else if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
                    if (result != Failure.CONNECT_TIMEOUT) {
                        result = Failure.REQUEST_TIMEOUT;
                    }
                } else if (result == Failure.IO || result == Failure.CONNECTION) {
                    if (cause instanceof ConnectException || cause instanceof NoRouteToHostException) {
                        result = Failure.CONNECTION;
                    } else if (cause instanceof SocketException || cause instanceof EOFException) {
                        result = Failure.CONNECTION;
                    }
                }
            }
        }
        return result;
    }

    /** Network failure categories and associated retry eligibility. */
    private enum Failure {
        /** DNS or proxy address resolution failure. */
        DNS("Unable to resolve network address (DNS or proxy resolution failure)", true),
        /** Connection establishment timed out. */
        CONNECT_TIMEOUT("HTTP connection timed out", true),
        /** HTTP request or socket read timed out. */
        REQUEST_TIMEOUT("HTTP request timed out", true),
        /** Network connection failed or was interrupted. */
        CONNECTION("Network connection failed or was interrupted", true),
        /** TLS or certificate validation failure; not retryable. */
        TLS("TLS or certificate validation failed", false),
        /** Interrupted operation; not retryable. */
        INTERRUPTED("HTTP operation interrupted", false),
        /** Other I/O failure; not retryable by default. */
        IO("HTTP I/O failure", false);

        /** Safe diagnostic description of this failure category. */
        private final String description;
        /** Whether this category permits another attempt under the retry policy. */
        private final boolean retryable;

        /**
         * Creates a failure category with its diagnostic and retry policy.
         * @param description diagnostic description
         * @param retryable whether another attempt is permitted
         */
        Failure(String description, boolean retryable) {
            this.description = description;
            this.retryable = retryable;
        }
    }

    /**
     * Preserves endpoint headers except for stale User-Agent values.
     *
     * @param builder request builder
     * @param headers configured endpoint headers
     */
    public static void applyHeaders(HttpRequest.Builder builder, Map<String, String> headers) {
        headers.forEach((name, value) -> {
            if (!"User-Agent".equalsIgnoreCase(name)) {
                builder.header(name, value);
            }
        });
        builder.setHeader("User-Agent", ApplicationIdentity.current().userAgent());
    }
}
