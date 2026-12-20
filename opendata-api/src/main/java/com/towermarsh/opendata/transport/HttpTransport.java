/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.transport;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

/**
 * Framework GET transport for text responses and streaming file downloads. The
 * implementation owns HTTP clients, response streams and staging files.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public interface HttpTransport {

    /**
     * Returns a fully read text response using the supplied JDK text decoder.
     *
     * @param request repeatable GET with headers and request timeout
     * @param options connection and retry policy
     * @param handler text response body handler
     * @return accepted HTTP response
     * @throws IOException if transport or response validation fails
     * @throws InterruptedException if the operation is interrupted
     */
    HttpResponse<String> getText(HttpRequest request, HttpTransportOptions options,
            HttpResponse.BodyHandler<String> handler) throws IOException, InterruptedException;

    /**
     * Returns a fully read byte response for formats that determine their own
     * encoding.
     *
     * @param request repeatable GET with headers and request timeout
     * @param options connection and retry policy
     * @return accepted HTTP response
     * @throws IOException if transport or response validation fails
     * @throws InterruptedException if the operation is interrupted
     */
    HttpResponse<byte[]> getBytes(HttpRequest request, HttpTransportOptions options)
            throws IOException, InterruptedException;

    /**
     * Downloads a response into a staged sibling file before publishing the
     * result.
     *
     * @param request repeatable GET with headers and request timeout
     * @param options connection and retry policy
     * @param destination final local file
     * @param overwrite whether a destination may be replaced
     * @param maximumBytes maximum accepted response size, zero for unlimited
     * @return completed download metadata
     * @throws IOException if the transfer or file operation fails
     * @throws InterruptedException if the operation is interrupted
     */
    ResolvedDownload download(HttpRequest request, HttpTransportOptions options,
            Path destination, boolean overwrite, long maximumBytes) throws IOException, InterruptedException;

    /**
     * Supplies an unavailable transport for contexts that do not download.
     *
     * @return transport that fails explicitly if called
     */
    static HttpTransport unavailable() {
        return new HttpTransport() {
            /**
             * {@inheritDoc}
             */
            @Override
            public HttpResponse<String> getText(HttpRequest request, HttpTransportOptions options,
                    HttpResponse.BodyHandler<String> handler) throws IOException {
                throw new IOException("HTTP transport service is not configured");
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public HttpResponse<byte[]> getBytes(HttpRequest request, HttpTransportOptions options) throws IOException {
                throw new IOException("HTTP transport service is not configured");
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public ResolvedDownload download(HttpRequest request, HttpTransportOptions options,
                    Path destination, boolean overwrite, long maximumBytes) throws IOException {
                throw new IOException("HTTP transport service is not configured");
            }
        };
    }
}
