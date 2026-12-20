/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.parsing;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Parses JSON documents, typed arrays and dynamically structured responses. No
 * JSON-library types are part of the service contract.
 *
 * @author Terry Curran
 * @since 4.5.1
 * @version 4.5.1
 */
public interface JsonParserService {

    /**
     * Binds a JSON file to a caller-selected document type.
     *
     * @param <T> document type
     * @param file source file
     * @param type target class
     * @return parsed document
     * @throws IOException if reading or decoding fails
     */
    <T> T readDocument(Path file, Class<T> type) throws IOException;

    /**
     * Binds an in-memory JSON response to a caller-selected document type.
     *
     * @param <T> document type
     * @param json source JSON
     * @param type target class
     * @return parsed document
     * @throws IOException if decoding fails
     */
    <T> T readDocument(String json, Class<T> type) throws IOException;

    /**
     * Reads a JSON array from a file.
     *
     * @param <T> element type
     * @param file source file
     * @param type target element class
     * @return unmodifiable list in source order
     * @throws IOException if reading or decoding fails
     */
    <T> List<T> readList(Path file, Class<T> type) throws IOException;

    /**
     * Reads a JSON array from an in-memory response.
     *
     * @param <T> element type
     * @param json source JSON
     * @param type target element class
     * @return unmodifiable list in source order
     * @throws IOException if decoding fails
     */
    <T> List<T> readList(String json, Class<T> type) throws IOException;

    /**
     * Reads dynamic JSON without requiring a fixed document model.
     *
     * @param json source JSON
     * @return detached read-only JSON view
     * @throws IOException if decoding fails
     */
    JsonValue readTree(String json) throws IOException;

    /**
     * Supplies an explicit unavailable service for contexts not using JSON.
     *
     * @return service that rejects JSON operations
     */
    static JsonParserService unavailable() {
        return new JsonParserService() {
            /**
             * {@inheritDoc}
             */
            @Override
            public <T> T readDocument(Path file, Class<T> type) throws IOException {
                throw unavailableError();
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public <T> T readDocument(String json, Class<T> type) throws IOException {
                throw unavailableError();
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public <T> List<T> readList(Path file, Class<T> type) throws IOException {
                throw unavailableError();
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public <T> List<T> readList(String json, Class<T> type) throws IOException {
                throw unavailableError();
            }

            /**
             * {@inheritDoc}
             */
            @Override
            public JsonValue readTree(String json) throws IOException {
                throw unavailableError();
            }

            /**
             * Creates the checked diagnostic for an unconfigured JSON service.
             *
             * @return service-unavailable exception
             */
            private IOException unavailableError() {
                return new IOException("JSON parser service is not configured");
            }
        };
    }
}
